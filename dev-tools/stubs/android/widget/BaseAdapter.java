package android.widget;
public abstract class BaseAdapter implements ListAdapter { public abstract int getCount(); public abstract Object getItem(int p); public abstract long getItemId(int p); public abstract android.view.View getView(int p, android.view.View c, android.view.ViewGroup g); public native void notifyDataSetChanged(); }
