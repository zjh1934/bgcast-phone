package android.app;
public abstract class Service extends android.content.ContextWrapperStub {
 public static final int START_STICKY = 1; public static final int START_NOT_STICKY = 2;
 public void onCreate() {} public int onStartCommand(android.content.Intent i, int f, int id) { return 0; } public abstract android.os.IBinder onBind(android.content.Intent i); public void onDestroy() {}
 public native void startForeground(int id, Notification n); public native void stopSelf(); }
