package android.net;
import java.io.*;
public class LocalSocket { public native InputStream getInputStream() throws IOException; public native OutputStream getOutputStream() throws IOException; public native void setSoTimeout(int ms) throws IOException;
 public native void shutdownInput() throws IOException; public native void shutdownOutput() throws IOException; public native void close() throws IOException; }
