package android.graphics;
public class Paint { public static final int ANTI_ALIAS_FLAG = 1; public enum Style { FILL, STROKE, FILL_AND_STROKE } public enum Join { MITER, ROUND, BEVEL }
 public Paint(int f) {} public native void setColor(int c); public native void setStyle(Style s); public native void setStrokeWidth(float w); public native void setStrokeJoin(Join j); public native void setAlpha(int a); }
