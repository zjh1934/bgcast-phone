package android.net;
import java.io.*;
public class LocalServerSocket { public LocalServerSocket(String n) throws IOException {} public native LocalSocket accept() throws IOException; public native void close() throws IOException; }
