package android.app;
import android.view.*;
public class Activity extends android.content.ContextWrapperStub {
 protected void onCreate(android.os.Bundle b) {} protected void onResume() {} protected void onPause() {} protected void onNewIntent(android.content.Intent i) {} public void onWindowFocusChanged(boolean f) {}
 public void onRequestPermissionsResult(int c, String[] p, int[] r) {} public boolean dispatchKeyEvent(KeyEvent e) { return false; }
 public native void setContentView(View v); public native Window getWindow(); public native void runOnUiThread(Runnable r); public native android.content.Intent getIntent(); public native void setIntent(android.content.Intent i);
 public native void finish(); public native boolean moveTaskToBack(boolean b); public native void requestPermissions(String[] p, int c); }
