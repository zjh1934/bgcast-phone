package android.widget;
import android.view.*;
public class FrameLayout extends ViewGroup { public FrameLayout(android.content.Context c) { super(c); }
 public static class LayoutParams extends ViewGroup.MarginLayoutParams { public LayoutParams(int w, int h) { super(w, h); } public LayoutParams(int w, int h, int g) { super(w, h); } } }
