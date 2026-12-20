package com.bgcast.tv;

import android.content.*;
import android.content.pm.*;
import com.bgcast.phone.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.zip.*;

/** 集成测试：真实的手机端中继(RelayService) ↔ 真实的电视端核心(ReceiverCore)，中间是假的 scrcpy 服务端。 */
public class IntegrationHarness {
    static final List<String> failures = Collections.synchronizedList(new ArrayList<String>());
    static void check(boolean ok, String what) { System.out.println((ok ? "  PASS " : "  FAIL ") + what); if (!ok) failures.add(what); }

    static final List<Intent> launched = Collections.synchronizedList(new ArrayList<Intent>());

    static class FakeCtx extends Context {
        final Map<String, Object> store = new HashMap<String, Object>();
        public android.content.res.Resources getResources() { return null; }
        public Object getSystemService(String n) { return null; }
        public Context getApplicationContext() { return this; }
        public String getPackageName() { return "com.bgcast.tv"; }
        public PackageManager getPackageManager() { return null; }
        public ApplicationInfo getApplicationInfo() { return null; }
        public SharedPreferences getSharedPreferences(String n, int m) {
            return new SharedPreferences() {
                public String getString(String k, String d) { Object o = store.get(k); return o == null ? d : (String) o; }
                public int getInt(String k, int d) { return d; } public boolean getBoolean(String k, boolean d) { return d; }
                public Editor edit() { return new Editor() {
                    public Editor putString(String k, String v) { store.put(k, v); return this; } public Editor putInt(String k, int v) { return this; } public Editor putBoolean(String k, boolean v) { return this; } public void apply() { } }; } }; }
        public void startActivity(Intent i) { launched.add(i); }
        public ComponentName startService(Intent i) { return null; } public ComponentName startForegroundService(Intent i) { return null; } public boolean stopService(Intent i) { return false; }
    }

    static class Rec implements ReceiverCore.Sink {
        final AtomicInteger connected = new AtomicInteger(), session = new AtomicInteger(), config = new AtomicInteger(), frames = new AtomicInteger(), keys = new AtomicInteger(), stops = new AtomicInteger(), titles = new AtomicInteger();
        volatile int w, h; volatile String title = ""; volatile boolean firstKey; volatile boolean got; volatile byte[] cfg;
        public void onConnected(String p) { connected.incrementAndGet(); }
        public void onSession(int w, int h) { session.incrementAndGet(); this.w = w; this.h = h; }
        public void onConfig(byte[] c) { config.incrementAndGet(); cfg = c; }
        public void onFrame(boolean key, long pts, byte[] buf, int off, int len) { if (!got) { got = true; firstKey = key; } frames.incrementAndGet(); if (key) keys.incrementAndGet(); }
        public void onTitle(String t) { titles.incrementAndGet(); title = t; }
        public void onStop() { stops.incrementAndGet(); }
        volatile boolean paused; final AtomicInteger pauseEvents = new AtomicInteger();
        public void onPaused(boolean p) { paused = p; pauseEvents.incrementAndGet(); }
    }

    static String readAll(String p) { try { return new String(Files.readAllBytes(Paths.get(p)), "UTF-8"); } catch (Exception e) { return ""; } }

    public static void main(String[] a) throws Exception {
        Files.deleteIfExists(Paths.get("/tmp/harness/ctl.log"));
        File apk = new File("/tmp/harness/fake.apk");
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(apk))) { z.putNextEntry(new ZipEntry("assets/scrcpy-server.jar")); z.write(new byte[]{1,2,3,4,5,6,7,8}); z.closeEntry(); }
        for (File f : new File("/data/local/tmp").listFiles()) f.delete();

        FakeCtx ctx = new FakeCtx();
        ReceiverCore core = ReceiverCore.get(ctx);
        core.start();
        String pin = core.getPin();
        check(pin.length() == 6 && pin.matches("\\d{6}"), "电视端生成 6 位配对码: " + pin);
        Thread.sleep(500);

        // ---- UDP 发现
        DatagramSocket ds = new DatagramSocket(); ds.setSoTimeout(2000);
        byte[] req = "BGCAST_DISCOVER_1".getBytes("UTF-8");
        ds.send(new DatagramPacket(req, req.length, InetAddress.getByName("127.0.0.1"), 45889));
        DatagramPacket resp = new DatagramPacket(new byte[256], 256);
        String disc = ""; try { ds.receive(resp); disc = new String(resp.getData(), 0, resp.getLength(), "UTF-8"); } catch (Exception e) { }
        check(disc.startsWith("BGCAST_HERE_1|") && disc.endsWith("|45888"), "UDP 发现应答: " + disc);

        final List<String> states = Collections.synchronizedList(new ArrayList<String>());
        RelayService relay = new RelayService();
        relay.setCallback(new IRelayCallback.Stub() { public void onState(int st, String m) { states.add(st + ":" + m.split("\n")[0]); } });

        // ---- 配对码错误
        relay.startCast("127.0.0.1", 45888, "999999", apk.getPath(), "com.example.video", "测试应用", 1280, 720, 288, 6000000, 30, 0, true, 0, false);
        long t0 = System.currentTimeMillis();
        while (!states.toString().contains("4:") && System.currentTimeMillis() - t0 < 8000) Thread.sleep(100);
        check(states.toString().contains("4:配对码错误"), "真实电视端拒绝错误配对码 → ST_PIN: " + states);
        states.clear();

        // ---- 正常投屏，界面（Sink）当时不在前台 → 应该自动拉起 Activity
        Rec rec = new Rec();
        relay.startCast("127.0.0.1", 45888, pin, apk.getPath(), "com.example.video", "测试应用", 1280, 720, 288, 6000000, 30, 0, true, 0, false);
        t0 = System.currentTimeMillis();
        while (!states.toString().contains("2:") && System.currentTimeMillis() - t0 < 20000) Thread.sleep(100);
        check(states.toString().contains("2:投屏中"), "投屏建立: " + states);
        check(launched.size() >= 1 && launched.get(0).cls == MainActivity.class && (launched.get(0).flags & Intent.FLAG_ACTIVITY_NEW_TASK) != 0 && launched.get(0).getBooleanExtra("cast", false), "Sink 不在前台时，电视端自动拉起界面");

        // 界面此时才出现：setSink 要回放 连接/会话/配置，并请求关键帧
        core.setSink(rec);
        Thread.sleep(300);
        check(rec.connected.get() == 1 && rec.session.get() >= 1 && rec.w == 1280 && rec.h == 720, "setSink 回放 connected+session(1280x720)");
        check(rec.config.get() >= 1 && rec.cfg != null && rec.cfg[4] == 0x67, "setSink 回放 SPS/PPS 配置");
        long t1 = System.currentTimeMillis();
        while (rec.frames.get() < 20 && System.currentTimeMillis() - t1 < 8000) Thread.sleep(100);
        check(rec.frames.get() >= 20, "界面收到视频帧 (" + rec.frames.get() + ")，其中关键帧 " + rec.keys.get());
        check(rec.title.equals("测试应用"), "电视端收到标题（回放/实时）: " + rec.title);

        // ---- 遥控器按键 → 手机 → scrcpy 控制消息
        core.sendKey(0, 21, 0); core.sendKey(1, 21, 0);
        Thread.sleep(700);
        String ctl = readAll("/tmp/harness/ctl.log");
        check(ctl.contains("0000" + "00000015") || ctl.contains("00000000150000000000000000") || ctl.contains("0 000000000015"), "电视遥控 ← 键(21) 到达 scrcpy: " + ctl.trim().replace("\n", " ; "));

        // ---- 电视请求关键帧
        Thread.sleep(3000); // 越过限流窗口(电视端 1.2s / 手机端 2.5s)
        int before = rec.session.get();
        core.requestKeyframe();
        Thread.sleep(1200);
        check(readAll("/tmp/harness/ctl.log").contains("17 11"), "电视请求关键帧 → RESET_VIDEO");
        check(rec.session.get() > before, "重置后电视端又收到新的 SESSION/CONFIG（解码器会重建）");

        // ---- 电视端手势 / 横竖屏 → 手机 → scrcpy
        int tl0 = readAll("/tmp/harness/ctl.log").split("\n").length;
        core.sendGesture(com.bgcast.tv.Proto.G_SWIPE_UP, 0.5f, 0.5f);
        Thread.sleep(900);
        String ctlG = readAll("/tmp/harness/ctl.log");
        int touchLines = 0; for (String l : ctlG.split("\n")) if (l.startsWith("2 ")) touchLines++;
        check(touchLines >= 13, "电视端 sendGesture(上滑) → 手机注入一串触摸 (" + touchLines + " 条)");
        core.sendRotate();
        Thread.sleep(700);
        check(readAll("/tmp/harness/ctl.log").contains("11 0b"), "电视端 sendRotate → ROTATE_DEVICE");

        // ---- 手机停止投屏 → 电视端 onStop
        relay.stopCast();
        t1 = System.currentTimeMillis();
        while (rec.stops.get() < 1 && System.currentTimeMillis() - t1 < 6000) Thread.sleep(100);
        check(rec.stops.get() == 1, "手机停止后电视端 onStop 恰好触发一次 (" + rec.stops.get() + ")");
        check(!core.isConnected(), "电视端连接状态已清空");

        // ---- 电视长按返回 → 主动断开 → 手机侧结束投屏
        states.clear();
        relay.startCast("127.0.0.1", 45888, pin, apk.getPath(), "com.example.video", "测试应用", 1280, 720, 288, 6000000, 30, 0, true, 0, false);
        t0 = System.currentTimeMillis();
        while (!states.toString().contains("2:") && System.currentTimeMillis() - t0 < 20000) Thread.sleep(100);
        check(states.toString().contains("2:投屏中") && core.isConnected(), "第二次投屏可以重新建立");
        core.disconnectCurrent();
        t0 = System.currentTimeMillis();
        while (relay.getState() != 0 && System.currentTimeMillis() - t0 < 8000) Thread.sleep(100);
        check(relay.getState() == 0, "电视端主动断开 → 手机侧回到 IDLE: " + states);

        // ---- 镜像模式 + 只投所选应用：电视端核心收到暂停/继续
        System.out.println("== 镜像：暂停 / 继续");
        Thread.sleep(1500);
        new FileWriter("/tmp/harness/fg").append("com.example.video").close();
        states.clear();
        Rec rec2 = new Rec();
        core.setSink(rec2);
        relay.startCast("127.0.0.1", 45888, pin, apk.getPath(), "com.example.video", "测试应用", 1280, 0, 0, 6000000, 30, 0, false, 1, true);
        t0 = System.currentTimeMillis();
        while (!states.toString().contains("2:") && System.currentTimeMillis() - t0 < 20000) Thread.sleep(100);
        check(states.toString().contains("2:投屏中"), "镜像投屏建立");
        Thread.sleep(1500);
        check(!rec2.paused && rec2.pauseEvents.get() == 0, "应用在前台：电视端未暂停");
        new FileWriter("/tmp/harness/fg").append("com.example.other").close();
        t0 = System.currentTimeMillis();
        while (!rec2.paused && System.currentTimeMillis() - t0 < 6000) Thread.sleep(100);
        check(rec2.paused, "切走应用：电视端 onPaused(true)");
        int framesAtPause = rec2.frames.get(); Thread.sleep(1500);
        check(rec2.frames.get() - framesAtPause <= 2, "暂停期间电视端收不到画面 (+" + (rec2.frames.get() - framesAtPause) + ")");
        core.setSink(null); core.setSink(rec2);   // 界面重建：应回放暂停状态
        Thread.sleep(400);
        check(rec2.paused, "界面重建后 setSink 回放了暂停状态");
        new FileWriter("/tmp/harness/fg").append("com.example.video").close();
        t0 = System.currentTimeMillis();
        while (rec2.paused && System.currentTimeMillis() - t0 < 6000) Thread.sleep(100);
        check(!rec2.paused, "切回应用：电视端 onPaused(false)");
        int f3 = rec2.frames.get(); Thread.sleep(2500);
        check(rec2.frames.get() - f3 >= 10, "继续后电视端重新收到画面 (+" + (rec2.frames.get() - f3) + ")");
        relay.stopCast();
        Thread.sleep(800);

        System.out.println(failures.isEmpty() ? "\nALL PASSED" : "\nFAILED: " + failures);
        System.exit(failures.isEmpty() ? 0 : 1);
    }
}
