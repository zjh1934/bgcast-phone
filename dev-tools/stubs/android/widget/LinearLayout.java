package android.widget;
import android.view.*;
public class LinearLayout extends ViewGroup { public static final int HORIZONTAL = 0; public static final int VERTICAL = 1; public LinearLayout(android.content.Context c) { super(c); }
 public native void setOrientation(int o); public native void setGravity(int g);
 public static class LayoutParams extends ViewGroup.MarginLayoutParams { public LayoutParams(int w, int h) { super(w, h); } public LayoutParams(int w, int h, float wt) { super(w, h); } } }
