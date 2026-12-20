package android.graphics;
public class Canvas { public native void drawCircle(float x, float y, float r, Paint p); public native void save(); public native void restore(); public native void translate(float x, float y); public native void drawPath(Path p, Paint paint); }
