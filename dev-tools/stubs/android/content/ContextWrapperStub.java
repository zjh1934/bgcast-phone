package android.content;
public abstract class ContextWrapperStub extends Context {
 public native android.content.res.Resources getResources();
 public native Object getSystemService(String n);
 public native Context getApplicationContext();
 public native String getPackageName();
 public native android.content.pm.PackageManager getPackageManager();
 public native android.content.pm.ApplicationInfo getApplicationInfo();
 public native SharedPreferences getSharedPreferences(String n, int m);
 public native void startActivity(Intent i);
 public native ComponentName startService(Intent i);
 public native ComponentName startForegroundService(Intent i);
 public native boolean stopService(Intent i);
}
