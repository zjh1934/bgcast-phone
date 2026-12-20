package android.net;
import java.io.*; import java.net.Socket;
public class LocalSocket {
  final Socket s; public LocalSocket(Socket s) { this.s = s; }
  public InputStream getInputStream() throws IOException { return s.getInputStream(); }
  public OutputStream getOutputStream() throws IOException { return s.getOutputStream(); }
  public void setSoTimeout(int ms) throws IOException { s.setSoTimeout(ms); }
  public void shutdownInput() throws IOException { s.shutdownInput(); }
  public void shutdownOutput() throws IOException { s.shutdownOutput(); }
  public void close() throws IOException { s.close(); }
}
