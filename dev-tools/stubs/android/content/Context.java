package android.content;
public abstract class Context {
 public static final String WIFI_SERVICE = "wifi"; public static final String POWER_SERVICE = "power"; public static final String NOTIFICATION_SERVICE = "notification"; public static final String CLIPBOARD_SERVICE = "clipboard";
 public static final int MODE_PRIVATE = 0;
 public abstract android.content.res.Resources getResources();
 public abstract Object getSystemService(String n);
 public abstract Context getApplicationContext();
 public abstract String getPackageName();
 public abstract android.content.pm.PackageManager getPackageManager();
 public abstract android.content.pm.ApplicationInfo getApplicationInfo();
 public abstract SharedPreferences getSharedPreferences(String n, int m);
 public abstract void startActivity(Intent i);
 public abstract ComponentName startService(Intent i);
 public abstract ComponentName startForegroundService(Intent i);
 public abstract boolean stopService(Intent i);
}
