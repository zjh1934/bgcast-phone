package android.content;
public class Intent {
 public static final String ACTION_MAIN = "a"; public static final String CATEGORY_LAUNCHER = "c";
 public static final int FLAG_ACTIVITY_NEW_TASK = 1; public static final int FLAG_ACTIVITY_REORDER_TO_FRONT = 2; public static final int FLAG_ACTIVITY_SINGLE_TOP = 4;
 public Intent(Context c, Class<?> k) {} public Intent(String a) {}
 public native Intent addFlags(int f); public native Intent addCategory(String c); public native Intent putExtra(String k, boolean v); public native Intent putExtra(String k, String v);
 public native boolean getBooleanExtra(String k, boolean d); public native String getStringExtra(String k); public native Intent setAction(String a); public native String getAction(); }
