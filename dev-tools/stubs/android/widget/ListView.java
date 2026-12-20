package android.widget;
public class ListView extends android.view.ViewGroup { public ListView(android.content.Context c) { super(c); }
 public native void addHeaderView(android.view.View v, Object d, boolean sel); public native void setAdapter(ListAdapter a); public native void setDivider(android.graphics.drawable.Drawable d); public native void setDividerHeight(int h);
 public native void setSelector(android.graphics.drawable.Drawable d); public native void setVerticalScrollBarEnabled(boolean b); }
