package android.app;
public class PendingIntent { public static final int FLAG_IMMUTABLE = 1; public static final int FLAG_UPDATE_CURRENT = 2;
 public static native PendingIntent getActivity(android.content.Context c, int r, android.content.Intent i, int f); public static native PendingIntent getService(android.content.Context c, int r, android.content.Intent i, int f); }
