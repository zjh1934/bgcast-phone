package android.os;
public class PowerManager { public static final int PARTIAL_WAKE_LOCK = 1; public native WakeLock newWakeLock(int f, String tag);
 public class WakeLock { public native void setReferenceCounted(boolean b); public native void acquire(long ms); public native boolean isHeld(); public native void release(); } }
