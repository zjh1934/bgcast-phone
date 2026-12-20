package android.view;
public class ViewGroup extends View { public ViewGroup(android.content.Context c) { super(c); }
 public native void addView(View v); public native void addView(View v, LayoutParams p); public native void removeAllViews(); public native View getChildAt(int i);
 public static class LayoutParams { public static final int MATCH_PARENT = -1; public static final int WRAP_CONTENT = -2; public int width; public int height; public LayoutParams(int w, int h) {} }
 public static class MarginLayoutParams extends LayoutParams { public MarginLayoutParams(int w, int h) { super(w, h); } public native void setMargins(int l, int t, int r, int b); } }
