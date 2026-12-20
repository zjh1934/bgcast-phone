package rikka.shizuku;
public class Shizuku {
 public interface OnBinderReceivedListener { void onBinderReceived(); } public interface OnBinderDeadListener { void onBinderDead(); } public interface OnRequestPermissionResultListener { void onRequestPermissionResult(int requestCode, int grantResult); }
 public static class UserServiceArgs { public UserServiceArgs(android.content.ComponentName c) {} public native UserServiceArgs daemon(boolean b); public native UserServiceArgs processNameSuffix(String s); public native UserServiceArgs debuggable(boolean b); public native UserServiceArgs version(int v); }
 public static native boolean pingBinder(); public static native boolean isPreV11(); public static native int checkSelfPermission(); public static native boolean shouldShowRequestPermissionRationale(); public static native void requestPermission(int c);
 public static native void addBinderReceivedListenerSticky(OnBinderReceivedListener l); public static native void addBinderDeadListener(OnBinderDeadListener l); public static native void addRequestPermissionResultListener(OnRequestPermissionResultListener l);
 public static native void bindUserService(UserServiceArgs a, android.content.ServiceConnection c); }
