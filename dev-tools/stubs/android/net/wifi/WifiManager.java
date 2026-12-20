package android.net.wifi;
public class WifiManager { public static final int WIFI_MODE_FULL_HIGH_PERF = 3; public static final int WIFI_MODE_FULL_LOW_LATENCY = 4;
 public native MulticastLock createMulticastLock(String t); public native WifiLock createWifiLock(int m, String t); public native android.net.DhcpInfo getDhcpInfo();
 public class MulticastLock { public native void setReferenceCounted(boolean b); public native void acquire(); }
 public class WifiLock { public native void setReferenceCounted(boolean b); public native void acquire(); public native boolean isHeld(); public native void release(); } }
