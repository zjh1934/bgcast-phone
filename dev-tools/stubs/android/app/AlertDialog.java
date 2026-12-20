package android.app;
import android.content.DialogInterface;
public class AlertDialog extends Dialog { public static class Builder { public Builder(android.content.Context c) {}
 public native Builder setTitle(CharSequence t); public native Builder setView(android.view.View v); public native Builder setPositiveButton(CharSequence t, DialogInterface.OnClickListener l); public native Builder setNegativeButton(CharSequence t, DialogInterface.OnClickListener l);
 public native Builder setSingleChoiceItems(CharSequence[] items, int checked, DialogInterface.OnClickListener l); public native AlertDialog create(); public native AlertDialog show(); } }
