package android.app;
public class Notification { public static class Builder { public Builder(android.content.Context c) {} public Builder(android.content.Context c, String ch) {}
 public native Builder setContentTitle(CharSequence t); public native Builder setContentText(CharSequence t); public native Builder setSmallIcon(int i); public native Builder setContentIntent(PendingIntent p); public native Builder setOngoing(boolean b); public native Builder addAction(int i, CharSequence t, PendingIntent p); public native Notification build(); } }
