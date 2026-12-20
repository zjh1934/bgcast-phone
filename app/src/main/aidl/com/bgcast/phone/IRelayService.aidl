package com.bgcast.phone;

import com.bgcast.phone.IRelayCallback;

// 运行在 Shizuku 用户服务进程(shell 权限)里的中继服务
interface IRelayService {
    // Shizuku 约定：销毁方法的事务号固定为 16777114
    void destroy() = 16777114;

    void setCallback(IRelayCallback cb) = 1;

    void startCast(String tvHost, int tvPort, String pin, String apkPath, String pkg, String label,
            int width, int height, int dpi, int bitrate, int fps, int audioMode, boolean forceStop,
            int castMode, boolean gate) = 2;   // castMode：0 后台虚拟屏 1 镜像本机屏幕；gate：镜像时离开所选应用就暂停

    void switchApp(String pkg, String label, boolean forceStop) = 3;

    void stopCast() = 4;

    // u、v 为 0~1 的相对坐标；action 同 MotionEvent：0 按下 1 抬起 2 移动 3 取消
    oneway void touch(int action, float u, float v) = 5;

    // action：0 按下 1 抬起
    oneway void key(int action, int keycode, int repeat) = 6;

    oneway void pasteText(String text) = 7;

    oneway void requestKeyframe() = 8;

    int getPreviewPort() = 9;

    String getPreviewToken() = 10;

    String getLog() = 11;

    int getState() = 12;

    // 手势：kind 见 Proto.G_*；u、v 为 0~1 相对坐标
    oneway void gesture(int kind, float u, float v) = 13;

    // 切换横/竖屏
    oneway void rotateScreen() = 14;
}
