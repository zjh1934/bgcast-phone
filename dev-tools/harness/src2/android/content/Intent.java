package android.content;
import java.util.*;
public class Intent {
 public static final String ACTION_MAIN = "a"; public static final String CATEGORY_LAUNCHER = "c";
 public static final int FLAG_ACTIVITY_NEW_TASK = 1; public static final int FLAG_ACTIVITY_REORDER_TO_FRONT = 2; public static final int FLAG_ACTIVITY_SINGLE_TOP = 4;
 public Class<?> cls; public int flags; public Map<String,Object> extras = new HashMap<String,Object>(); public String action;
 public Intent(Context c, Class<?> k) { cls = k; } public Intent(String a) { action = a; }
 public Intent addFlags(int f) { flags |= f; return this; } public Intent addCategory(String c) { return this; }
 public Intent putExtra(String k, boolean v) { extras.put(k, v); return this; } public Intent putExtra(String k, String v) { extras.put(k, v); return this; }
 public boolean getBooleanExtra(String k, boolean d) { Object o = extras.get(k); return o == null ? d : (Boolean) o; } public String getStringExtra(String k) { return (String) extras.get(k); }
 public Intent setAction(String a) { action = a; return this; } public String getAction() { return action; } }
