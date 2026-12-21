package com.bgcast.phone;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.zip.*;

/** 新功能测试：镜像模式 / 只投所选应用(暂停/继续) / 手势 / 横竖屏。 */
public class RelayHarness2 {
    static final List<String> failures = Collections.synchronizedList(new ArrayList<String>());
    static void check(boolean ok, String what) { System.out.println((ok ? "  PASS " : "  FAIL ") + what); if (!ok) failures.add(what); }

    static final AtomicInteger frames = new AtomicInteger(), pauseOn = new AtomicInteger(), pauseOff = new AtomicInteger(), stops = new AtomicInteger();
    static volatile DataOutputStream tvOut;

    static String readAll(String p) { try { return new String(Files.readAllBytes(Paths.get(p)), "UTF-8"); } catch (Exception e) { return ""; } }
    static void write(String p, String s) throws IOException { Files.write(Paths.get(p), s.getBytes("UTF-8")); }
    static void sendTv(int type, byte[] payload) throws IOException { DataOutputStream o = tvOut; if (o != null) Proto.writeMsg(o, type, payload); }
    static void tvGesture(int kind, float u, float v) throws IOException { byte[] b = new byte[9]; b[0] = (byte) kind; Proto.putF32(b, 1, u); Proto.putF32(b, 5, v); sendTv(Proto.T_GESTURE, b); }

    /** ctl.log 里所有触摸消息：{action, x, y, w, h} */
    static List<int[]> touches() {
        List<int[]> r = new ArrayList<int[]>();
        for (String l : readAll("/tmp/harness/ctl.log").split("\n")) {
            if (!l.startsWith("2 ")) continue;
            String h = l.substring(2).trim(); if (h.length() < 64) continue;
            int action = Integer.parseInt(h.substring(2, 4), 16);
            long x = Long.parseLong(h.substring(20, 28), 16), y = Long.parseLong(h.substring(28, 36), 16);
            int w = Integer.parseInt(h.substring(36, 40), 16), hh = Integer.parseInt(h.substring(40, 44), 16);
            r.add(new int[]{action, (int) x, (int) y, w, hh});
        }
        return r;
    }
    static int ctlLines() { String s = readAll("/tmp/harness/ctl.log"); return s.isEmpty() ? 0 : s.split("\n").length; }

    public static void main(String[] a) throws Exception {
        String mode = a.length > 0 ? a[0] : "mirror";
        for (String f : new String[]{"ctl.log", "args.log", "input.log", "wm.log"}) Files.deleteIfExists(Paths.get("/tmp/harness/" + f));
        write("/tmp/harness/fg", "com.example.video");
        File apk = new File("/tmp/harness/fake.apk");
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(apk))) { z.putNextEntry(new ZipEntry("assets/scrcpy-server.jar")); z.write(new byte[]{1,2,3,4,5,6,7,8}); z.closeEntry(); }
        new File("/data/local/tmp").mkdirs();
        for (File f : new File("/data/local/tmp").listFiles()) f.delete();

        final ServerSocket tvServer = new ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"));
        final String PIN = "123456";
        Thread tvThread = new Thread(new Runnable() { public void run() {
            try {
                Socket s = tvServer.accept(); s.setTcpNoDelay(true);
                DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream(), 65536));
                DataOutputStream out = new DataOutputStream(s.getOutputStream());
                int[] t = new int[1];
                byte[] hello = Proto.readMsg(in, t);
                if (!new String(hello, "UTF-8").split("\n")[1].equals(PIN)) return;
                Proto.writeMsg(out, Proto.T_HELLO_OK, "假电视".getBytes("UTF-8")); tvOut = out;
                while (true) {
                    byte[] m = Proto.readMsg(in, t);
                    if (t[0] == Proto.T_FRAME) frames.incrementAndGet();
                    else if (t[0] == Proto.T_PAUSE) { if (m[0] != 0) pauseOn.incrementAndGet(); else pauseOff.incrementAndGet(); }
                    else if (t[0] == Proto.T_STOP) { stops.incrementAndGet(); return; }
                }
            } catch (Exception e) { }
        } });
        tvThread.setDaemon(true); tvThread.start();

        final List<String> states = Collections.synchronizedList(new ArrayList<String>());
        RelayService relay = new RelayService();
        relay.setCallback(new IRelayCallback.Stub() { public void onState(int st, String m) { states.add(st + ":" + m.split("\n")[0]); } });

        boolean mirror = mode.equals("mirror") || mode.equals("unreliable") || mode.equals("mirrorB");
        if (mode.equals("mirrorB")) write("/tmp/harness/fg-broken", "1"); else Files.deleteIfExists(Paths.get("/tmp/harness/fg-broken"));
        if (mode.equals("unreliable")) write("/tmp/harness/fg", "com.never.target");
        System.out.println("== startCast (" + (mirror ? "镜像+只投所选应用" : "后台虚拟屏") + ")");
        if (mirror) relay.startCast("127.0.0.1", tvServer.getLocalPort(), PIN, apk.getPath(), "com.example.video", "测试应用", 1280, 0, 0, 6000000, 30, 0, false, 1, true);
        else relay.startCast("127.0.0.1", tvServer.getLocalPort(), PIN, apk.getPath(), "com.example.video", "测试应用", 1280, 720, 288, 6000000, 30, 0, true, 0, false);
        long t0 = System.currentTimeMillis();
        while (frames.get() < 5 && System.currentTimeMillis() - t0 < 20000) Thread.sleep(100);
        check(frames.get() >= 5 && states.toString().contains("2:投屏中"), "投屏建立并收到画面 (" + frames.get() + ")");

        String args = readAll("/tmp/harness/args.log").trim();
        System.out.println("   server args: " + args);
        if (mirror) {
            check(!args.contains("new_display") && args.contains("max_size=1280"), "镜像：不建虚拟屏，用 max_size=1280");
            check(args.contains("start_app=com.example.video") && !args.contains("start_app=+"), "镜像：start_app 不带 + （不重启应用）");
            check(args.contains("keep_active=true") && !args.contains("vd_system_decorations"), "镜像：保持唤醒，且没有虚拟屏专属参数");
        } else {
            check(args.contains("new_display=1280x720/288") && args.contains("start_app=+com.example.video"), "后台：虚拟屏 + 先停再启");
        }

        if (mode.equals("unreliable")) {
            System.out.println("== 前台检测不可靠：始终检测不到所选应用");
            Thread.sleep(13000);
            check(pauseOn.get() == 0, "检测不到所选应用时不会误暂停电视");
            check(relay.getLog().contains("前台检测不可靠"), "日志里说明已放弃「只投所选应用」");
            relay.stopCast(); Thread.sleep(800);
            System.out.println(failures.isEmpty() ? "\nALL PASSED" : "\nFAILED: " + failures);
            System.exit(failures.isEmpty() ? 0 : 1);
        }

        // ---- 手势：手机侧 swipe up
        System.out.println("== 手势");
        int before = touches().size();
        relay.gesture(Proto.G_SWIPE_UP, 0.5f, 0.5f);
        Thread.sleep(900);
        List<int[]> tl = touches(); List<int[]> g = tl.subList(before, tl.size());
        boolean okSeq = g.size() >= 12 && g.get(0)[0] == 0 && g.get(g.size() - 1)[0] == 1;
        for (int i = 1; i < g.size() - 1; i++) if (g.get(i)[0] != 2) okSeq = false;
        boolean mono = true; for (int i = 1; i < g.size(); i++) if (g.get(i)[2] > g.get(i - 1)[2]) mono = false;
        check(okSeq && mono && g.get(0)[2] > g.get(g.size() - 1)[2], "上滑 = 按下 + " + (g.size() - 2) + " 次移动(y 递减) + 抬起: y " + (g.isEmpty() ? "-" : g.get(0)[2] + "→" + g.get(g.size() - 1)[2]));
        int cw = g.isEmpty() ? 0 : g.get(0)[3], ch = g.isEmpty() ? 0 : g.get(0)[4];
        System.out.println("   video size seen by touch msgs: " + cw + "x" + ch);

        // ---- 手势：电视发来的点击
        before = touches().size();
        tvGesture(Proto.G_TAP, 0.25f, 0.5f);
        Thread.sleep(500);
        tl = touches(); g = tl.subList(before, tl.size());
        int ex = Math.round(0.25f * (cw - 1)), ey = Math.round(0.5f * (ch - 1));
        check(g.size() == 2 && g.get(0)[0] == 0 && g.get(1)[0] == 1 && Math.abs(g.get(0)[1] - ex) <= 1 && Math.abs(g.get(0)[2] - ey) <= 1, "电视点击 → 手机 按下+抬起，坐标 (" + (g.isEmpty() ? "-" : g.get(0)[1] + "," + g.get(0)[2]) + ") 期望 (" + ex + "," + ey + ")");

        // ---- 横竖屏
        System.out.println("== 横竖屏");
        sendTv(Proto.T_ROTATE, null);
        Thread.sleep(1200);
        if (mirror) {
            String wm = readAll("/tmp/harness/wm.log");
            check(wm.contains("get system accelerometer_rotation") && wm.contains("wm user-rotation lock 1"), "镜像：竖屏时一键 → 锁定横屏(lock 1)，并先记录原设置: " + wm.trim().replace("\n", " ; "));
        } else {
            check(readAll("/tmp/harness/ctl.log").contains("\n11 0b") || readAll("/tmp/harness/ctl.log").startsWith("11 0b"), "后台：一键 → ROTATE_DEVICE(11)");
        }

        if (mirror) {
            // ---- 只投所选应用
            System.out.println("== 只投所选应用：切走 → 暂停 → 切回 → 继续");
            check(pauseOn.get() == 0, "应用在前台时没有暂停");
            write("/tmp/harness/fg", "com.example.other");
            t0 = System.currentTimeMillis();
            while (pauseOn.get() == 0 && System.currentTimeMillis() - t0 < 5000) Thread.sleep(100);
            check(pauseOn.get() == 1, "切到别的应用 → 电视收到暂停");
            Thread.sleep(500); int f1 = frames.get(); int c1 = ctlLines(); int tc1 = touches().size();
            tvGesture(Proto.G_TAP, 0.5f, 0.5f); relay.gesture(Proto.G_SWIPE_UP, 0.5f, 0.5f); relay.key(0, 20, 0); relay.touch(0, 0.5f, 0.5f);
            Thread.sleep(1500);
            check(frames.get() - f1 <= 2, "暂停期间不再给电视发画面 (+" + (frames.get() - f1) + " 帧)");
            check(ctlLines() == c1 && touches().size() == tc1, "暂停期间忽略所有注入（电视/手机的触摸、按键、手势）");
            write("/tmp/harness/fg", "com.example.video");
            t0 = System.currentTimeMillis();
            while (pauseOff.get() == 0 && System.currentTimeMillis() - t0 < 5000) Thread.sleep(100);
            check(pauseOff.get() == 1, "切回应用 → 电视收到继续");
            int f2 = frames.get(); Thread.sleep(2000);
            check(frames.get() - f2 >= 15, "继续后画面恢复 (+" + (frames.get() - f2) + " 帧)");
            check(readAll("/tmp/harness/ctl.log").contains("17 11"), "继续时请求了新的关键帧(RESET_VIDEO)");

            // ---- 镜像里换应用：不重启；新目标不会被误判暂停
            relay.switchApp("com.example.other", "另一个应用", true);
            Thread.sleep(300);
            String ctl = readAll("/tmp/harness/ctl.log");
            check(ctl.contains("636f6d2e6578616d706c652e6f74686572") && !ctl.contains("2b636f6d2e6578616d706c652e6f74686572"), "镜像：切换应用的 START_APP 不带 +（不重启）");
            int po = pauseOn.get(); write("/tmp/harness/fg", "com.example.other"); Thread.sleep(2500);
            check(pauseOn.get() == po, "切换目标应用后，新应用在前台不会被判为「离开」");
        }

        System.out.println("== stopCast");
        relay.stopCast();
        Thread.sleep(2000);
        check(stops.get() >= 1, "电视收到 STOP");
        if (mirror) check(readAll("/tmp/harness/wm.log").contains("wm user-rotation free"), "结束后还原手机的屏幕方向设置(free)");
        System.out.println(failures.isEmpty() ? "\nALL PASSED" : "\nFAILED: " + failures);
        System.exit(failures.isEmpty() ? 0 : 1);
    }
}
