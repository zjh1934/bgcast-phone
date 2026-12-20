package android.view;
public class View {
 public static final int GONE = 8; public static final int VISIBLE = 0; public static final int INVISIBLE = 4;
 public static final int SYSTEM_UI_FLAG_FULLSCREEN = 4; public static final int SYSTEM_UI_FLAG_HIDE_NAVIGATION = 2; public static final int SYSTEM_UI_FLAG_IMMERSIVE_STICKY = 4096; public static final int SYSTEM_UI_FLAG_LAYOUT_STABLE = 256; public static final int SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION = 512; public static final int SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN = 1024;
 public View(android.content.Context c) {}
 public native void setBackgroundColor(int c); public native void setBackground(android.graphics.drawable.Drawable d); public native void setLayoutParams(ViewGroup.LayoutParams p); public native ViewGroup.LayoutParams getLayoutParams();
 public native void setVisibility(int v); public native int getWidth(); public native int getHeight(); public native void setPadding(int l, int t, int r, int b);
 public native void setOnClickListener(OnClickListener l); public native void setOnTouchListener(OnTouchListener l); public native void addOnLayoutChangeListener(OnLayoutChangeListener l);
 public native void setSystemUiVisibility(int v); public native void invalidate(); public native boolean post(Runnable r); public native void setWillNotDraw(boolean b); public native void postInvalidateDelayed(long ms); public native int getLeft(); public native int getTop(); public android.content.res.Resources getResources() { return null; } protected void onDraw(android.graphics.Canvas c) {} public native void setTag(Object o); public native Object getTag();
 public interface OnClickListener { void onClick(View v); } public interface OnTouchListener { boolean onTouch(View v, MotionEvent e); }
 public interface OnLayoutChangeListener { void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob); } }
