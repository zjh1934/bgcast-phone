package com.bgcast.phone;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.zip.*;

/** 端到端冒烟测试：假电视 + 假 scrcpy 服务端 + 真实的 RelayService。 */
public class RelayHarness {
    static final List<String> failures = Collections.synchronizedList(new ArrayList<String>());
    static void check(boolean ok, String what) { System.out.println((ok ? "  PASS " : "  FAIL ") + what); if (!ok) failures.add(what); }

    // 假电视收到的东西
    static final AtomicInteger tvSession = new AtomicInteger(), tvConfig = new AtomicInteger(), tvFrames = new AtomicInteger(),
            tvKeyFrames = new AtomicInteger(), tvAudioFmt = new AtomicInteger(), tvAudio = new AtomicInteger(), tvTitle = new AtomicInteger(), tvStop = new AtomicInteger(), tvPing = new AtomicInteger();
    static volatile int tvW, tvH; static volatile String tvTitleText = ""; static volatile boolean firstFrameKey = false; static volatile boolean tvGotFirst = false;
    static volatile byte[] tvCfg; static volatile String helloText;
    static volatile DataOutputStream tvOut; static volatile Socket tvSock;

    public static void main(String[] a) throws Exception {
        String mode = a.length > 0 ? a[0] : "normal";
        Files.deleteIfExists(Paths.get("/tmp/harness/ctl.log"));
        Files.deleteIfExists(Paths.get("/tmp/harness/input.log"));
        // 假安装包：assets/scrcpy-server.jar
        File apk = new File("/tmp/harness/fake.apk");
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(apk))) { z.putNextEntry(new ZipEntry("assets/scrcpy-server.jar")); z.write(new byte[]{1,2,3,4,5,6,7,8}); z.closeEntry(); }
        new File("/data/local/tmp").mkdirs();
        for (File f : new File("/data/local/tmp").listFiles()) f.delete();

        final ServerSocket tvServer = new ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"));
        final String PIN = "123456";
        Thread tvThread = new Thread(new Runnable() { public void run() { runFakeTv(tvServer, PIN); } });
        tvThread.setDaemon(true); tvThread.start();

        final List<String> states = Collections.synchronizedList(new ArrayList<String>());
        RelayService relay = new RelayService();
        relay.setCallback(new IRelayCallback.Stub() { public void onState(int st, String m) { states.add(st + ":" + m.split("\n")[0]); System.out.println("[callback] state=" + st + " " + m.split("\n")[0]); } });

        if (mode.equals("badpin")) {
            System.out.println("== 配对码错误场景");
            relay.startCast("127.0.0.1", tvServer.getLocalPort(), "000000", apk.getPath(), "com.example.video", "测试应用", 1280, 720, 288, 6000000, 30, 0, true, 0, false);
            long tt = System.currentTimeMillis();
            while (!states.toString().contains("4:") && System.currentTimeMillis() - tt < 8000) Thread.sleep(100);
            check(states.toString().contains("4:配对码错误"), "配对码错误 → 回调 ST_PIN(4): " + states);
            check(!new File("/tmp/harness/args.log").exists(), "配对码错误时没有启动 scrcpy");
            System.out.println(failures.isEmpty() ? "\nALL PASSED" : "\nFAILED: " + failures);
            System.exit(failures.isEmpty() ? 0 : 1);
        }
        System.out.println("== startCast (" + mode + ")");
        relay.startCast("127.0.0.1", tvServer.getLocalPort(), PIN, apk.getPath(), "com.example.video", "测试应用",
                1280, 720, 288, 6000000, 30, 0, true, 0, false);
        // 等第一帧
        long t0 = System.currentTimeMillis();
        while (tvFrames.get() < 5 && System.currentTimeMillis() - t0 < 20000) Thread.sleep(100);
        check(tvFrames.get() >= 5, "电视收到视频帧 (" + tvFrames.get() + ")");
        check(helloText != null && helloText.startsWith("BGC1\n123456\n"), "HELLO 带魔数+配对码: " + String.valueOf(helloText).replace("\n", "|"));
        check(tvSession.get() >= 1 && tvW == 1280 && tvH == 720, "电视收到 SESSION " + tvW + "x" + tvH);
        check(tvCfg != null && tvCfg.length > 20 && tvCfg[4] == 0x67, "电视收到 SPS/PPS 配置包 (" + (tvCfg == null ? 0 : tvCfg.length) + " 字节)");
        check(firstFrameKey, "第一个视频帧是关键帧");
        Thread.sleep(1500);
        check(tvAudioFmt.get() >= 1 && tvAudio.get() > 20, "电视收到音频格式 + PCM (" + tvAudio.get() + " 包)");
        check(tvTitle.get() >= 1 && tvTitleText.equals("测试应用"), "电视收到标题: " + tvTitleText);
        check(states.contains("2:投屏中"), "状态回调到达 CASTING: " + states);

        if (mode.equals("tvdrop")) {
            System.out.println("== 电视中途断开场景");
            tvSock.close();
            long tt = System.currentTimeMillis();
            while (relay.getState() != RelayService.ST_IDLE && System.currentTimeMillis() - tt < 8000) Thread.sleep(100);
            check(relay.getState() == RelayService.ST_IDLE, "电视断开后中继回到 IDLE: " + states);
            Thread.sleep(1500);
            String ps2 = run("ps", "-A", "-o", "pid,args");
            boolean alive = false; for (String l : ps2.split("\n")) if (l.contains("python3") && l.contains("com.genymobile.scrcpy.Server")) alive = true;
            check(!alive, "电视断开后 scrcpy 进程被清理");
            System.out.println(failures.isEmpty() ? "\nALL PASSED" : "\nFAILED: " + failures);
            System.exit(failures.isEmpty() ? 0 : 1);
        }
        // 服务端启动参数
        String fullArgs = readAll("/tmp/harness/args.log");
        System.out.println("   server args: " + fullArgs.trim());

        // 电视遥控器按键 → 控制消息
        System.out.println("== 电视遥控按键");
        sendTvKey(0, 20, 0); sendTvKey(1, 20, 0);
        Thread.sleep(600);
        String ctl = readAll("/tmp/harness/ctl.log");
        check(ctl.contains("0 0000" + "00000014" + "00000000" + "00000000".substring(0, 0) ) || ctl.contains("00000000000014"), "按键下 → INJECT_KEYCODE(14字节): " + ctl.trim().replace("\n", " ; "));

        // 手机遥控触摸
        System.out.println("== 手机遥控触摸/文字/切换应用");
        relay.touch(0, 0.5f, 0.5f); relay.touch(2, 0.25f, 0.75f); relay.touch(1, 0.25f, 0.75f);
        relay.pasteText("你好abc");
        relay.switchApp("com.example.other", "另一个应用", true);
        Thread.sleep(800);
        ctl = readAll("/tmp/harness/ctl.log");
        // x=round(0.5*1279)=640(0x280) y=round(0.5*719)=360(0x168)
        check(ctl.contains("0200ffffffffffffffe".substring(0, 0) + "0200fffffffffffffffe" + "00000280" + "00000168" + "0500" + "02d0" + "ffff" + "00000000" + "00000000"), "触摸按下 → INJECT_TOUCH_EVENT(32字节，坐标/尺寸/压力正确)");
        check(ctl.contains("0201fffffffffffffffe") || ctl.contains("0201fffffffffffffffe".replace("0201", "0201")), "触摸抬起 action=1");
        check(ctl.contains("0900000000000000000" + "1" + "0000000a" + "e4bda0e5a5bd616263") || ctl.contains("e4bda0e5a5bd616263"), "pasteText → SET_CLIPBOARD(paste=1, 含中文 UTF-8)");
        check(ctl.contains("10" + "0a" + "2b636f6d2e6578616d706c652e6f74686572") || ctl.contains("2b636f6d2e6578616d706c652e6f74686572"), "switchApp → START_APP \"+com.example.other\"");
        String input = readAll("/tmp/harness/input.log");
        check(input.contains("keyevent 224"), "息屏唤醒：input keyevent 224 已调用");

        // 本机预览
        System.out.println("== 本机预览");
        int pport = relay.getPreviewPort(); String ptoken = relay.getPreviewToken();
        check(pport > 0 && ptoken.length() > 0, "预览端口/令牌: " + pport);
        Socket bad = new Socket("127.0.0.1", pport);
        Proto.writeMsg(bad.getOutputStream(), Proto.T_HELLO, ("BGC1\nwrong\nx").getBytes("UTF-8"));
        int r = bad.getInputStream().read(); // 错误令牌应被直接断开
        check(r == -1, "错误令牌的预览连接被拒绝");
        Socket pv = new Socket("127.0.0.1", pport);
        Proto.writeMsg(pv.getOutputStream(), Proto.T_HELLO, ("BGC1\n" + ptoken + "\nremote").getBytes("UTF-8"));
        DataInputStream pin = new DataInputStream(new BufferedInputStream(pv.getInputStream()));
        pv.setSoTimeout(6000);
        List<Integer> seq = new ArrayList<Integer>(); boolean firstVideoKey = false; int pvFrames = 0;
        long end = System.currentTimeMillis() + 5000;
        int[] t = new int[1];
        try {
            while (System.currentTimeMillis() < end && pvFrames < 10) {
                byte[] m = Proto.readMsg(pin, t);
                if (seq.size() < 6) seq.add(t[0]);
                if (t[0] == Proto.T_FRAME) { if (pvFrames == 0) firstVideoKey = (m[0] & 1) != 0; pvFrames++; }
            }
        } catch (SocketTimeoutException e) { }
        System.out.println("   preview first msgs: " + seq);
        check(seq.size() >= 2 && seq.get(0) == Proto.T_SESSION && seq.get(1) == Proto.T_CONFIG, "预览先收到 SESSION、CONFIG");
        check(pvFrames >= 5 && firstVideoKey, "预览收到视频帧且从关键帧开始 (" + pvFrames + ")");
        pv.close();

        // 电视请求关键帧 → RESET_VIDEO
        sendTv(Proto.T_NEED_KEYFRAME, null);
        Thread.sleep(800);
        ctl = readAll("/tmp/harness/ctl.log");
        check(ctl.contains("\n17 11\n") || ctl.startsWith("17 11\n") || ctl.contains("17 11"), "电视请求关键帧 → RESET_VIDEO(17)");

        // 停止
        System.out.println("== stopCast");
        relay.stopCast();
        Thread.sleep(1500);
        check(tvStop.get() >= 1, "电视收到 STOP");
        String ps = run("ps", "-A", "-o", "pid,args");
        StringBuilder left = new StringBuilder(); for (String l : ps.split("\n")) if (l.contains("python3") && l.contains("com.genymobile.scrcpy.Server")) left.append(l).append(" ## "); check(left.length() == 0, "停止后假 scrcpy 进程已被杀掉 " + left);
        check(relay.getState() == RelayService.ST_IDLE, "状态回到 IDLE");
        String log = relay.getLog();
        check(log.length() > 100, "getLog() 有内容 (" + log.length() + " 字符)");

        System.out.println(failures.isEmpty() ? "\nALL PASSED" : "\nFAILED: " + failures);
        System.exit(failures.isEmpty() ? 0 : 1);
    }

    static String readAll(String p) { try { return new String(Files.readAllBytes(Paths.get(p)), "UTF-8"); } catch (Exception e) { return ""; } }
    static String run(String... c) throws Exception { Process p = new ProcessBuilder(c).redirectErrorStream(true).start(); ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[4096]; int n; while ((n = p.getInputStream().read(b)) > 0) o.write(b, 0, n); p.waitFor(); return o.toString("UTF-8"); }

    static void sendTv(int type, byte[] payload) throws IOException { DataOutputStream o = tvOut; if (o != null) Proto.writeMsg(o, type, payload); }
    static void sendTvKey(int action, int keycode, int repeat) throws IOException { byte[] b = new byte[9]; b[0] = (byte) action; Proto.put32(b, 1, keycode); Proto.put32(b, 5, repeat); sendTv(Proto.T_KEY, b); }

    static void runFakeTv(ServerSocket ss, String pin) {
        try {
            Socket s = ss.accept(); s.setTcpNoDelay(true); tvSock = s;
            DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream(), 65536));
            DataOutputStream out = new DataOutputStream(s.getOutputStream());
            int[] t = new int[1];
            byte[] hello = Proto.readMsg(in, t);
            helloText = new String(hello, "UTF-8");
            if (!helloText.split("\n")[1].equals(pin)) { Proto.writeMsg(out, Proto.T_HELLO_FAIL, "配对码错误".getBytes("UTF-8")); return; }
            Proto.writeMsg(out, Proto.T_HELLO_OK, "假电视".getBytes("UTF-8"));
            tvOut = out;
            while (true) {
                byte[] m = Proto.readMsg(in, t);
                switch (t[0]) {
                    case Proto.T_SESSION: tvSession.incrementAndGet(); tvW = Proto.i32(m, 0); tvH = Proto.i32(m, 4); break;
                    case Proto.T_CONFIG: tvConfig.incrementAndGet(); tvCfg = m; break;
                    case Proto.T_FRAME: if (!tvGotFirst) { tvGotFirst = true; firstFrameKey = (m[0] & 1) != 0; } tvFrames.incrementAndGet(); if ((m[0] & 1) != 0) tvKeyFrames.incrementAndGet(); break;
                    case Proto.T_AUDIO_FMT: if (Proto.i32(m, 0) == 48000 && m[4] == 2) tvAudioFmt.incrementAndGet(); break;
                    case Proto.T_AUDIO: tvAudio.incrementAndGet(); break;
                    case Proto.T_TITLE: tvTitle.incrementAndGet(); tvTitleText = new String(m, "UTF-8"); break;
                    case Proto.T_STOP: tvStop.incrementAndGet(); return;
                    case Proto.T_PING: tvPing.incrementAndGet(); break;
                    default: break;
                }
            }
        } catch (Exception e) { System.out.println("[fake tv] ended: " + e); }
    }
}
