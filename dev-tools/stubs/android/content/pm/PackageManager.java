package android.content.pm;
public class PackageManager { public static final int PERMISSION_GRANTED = 0; public native java.util.List<ResolveInfo> queryIntentActivities(android.content.Intent i, int f); public native android.content.Intent getLaunchIntentForPackage(String p); }
