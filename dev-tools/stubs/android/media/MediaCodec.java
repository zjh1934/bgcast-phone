package android.media;
public class MediaCodec { public static final int INFO_TRY_AGAIN_LATER = -1;
 public static class BufferInfo { public BufferInfo() {} }
 public static native MediaCodec createDecoderByType(String t) throws java.io.IOException;
 public native void configure(MediaFormat f, android.view.Surface s, MediaCrypto c, int flags); public native void start(); public native void stop(); public native void release();
 public native int dequeueInputBuffer(long us); public native java.nio.ByteBuffer getInputBuffer(int i); public native java.nio.ByteBuffer[] getInputBuffers(); public native void queueInputBuffer(int i, int off, int size, long pts, int flags);
 public native int dequeueOutputBuffer(BufferInfo info, long us); public native void releaseOutputBuffer(int i, boolean render); }
