package android.media;
public class MediaFormat { public static final String KEY_MAX_INPUT_SIZE = "max-input-size";
 public static native MediaFormat createVideoFormat(String m, int w, int h); public native void setByteBuffer(String k, java.nio.ByteBuffer b); public native void setInteger(String k, int v); }
