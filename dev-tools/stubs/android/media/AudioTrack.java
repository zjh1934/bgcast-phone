package android.media;
public class AudioTrack { public static final int MODE_STREAM = 1; public AudioTrack(int st, int rate, int ch, int enc, int buf, int mode) {}
 public static native int getMinBufferSize(int rate, int ch, int enc); public native void play(); public native int write(byte[] b, int off, int len); public native void stop(); public native void release(); }
