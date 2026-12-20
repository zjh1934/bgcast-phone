package android.widget;
public class TextView extends android.view.View { public TextView(android.content.Context c) { super(c); }
 public native void setText(CharSequence t); public native void setTextSize(float s); public native void setTextColor(int c); public native void setTypeface(android.graphics.Typeface t); public native void setGravity(int g);
 public native void setMaxLines(int n); public native void setEllipsize(android.text.TextUtils.TruncateAt w); public native void setTextIsSelectable(boolean b); public native void setHint(CharSequence h); public native void setHintTextColor(int c);
 public native void setSingleLine(boolean b); public native void addTextChangedListener(android.text.TextWatcher w); public native CharSequence getText(); public native void setAllCaps(boolean b); public native void setInputType(int t); }
