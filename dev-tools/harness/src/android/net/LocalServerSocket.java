package android.net;
import java.io.*; import java.net.*;
public class LocalServerSocket {
  final ServerSocket ss;
  public LocalServerSocket(String name) throws IOException {
    ss = new ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"));
    new File("/tmp/fakelocal").mkdirs();
    try (FileWriter w = new FileWriter("/tmp/fakelocal/" + name)) { w.write(String.valueOf(ss.getLocalPort())); }
    System.out.println("[stub] LocalServerSocket " + name + " -> tcp " + ss.getLocalPort());
  }
  public LocalSocket accept() throws IOException { return new LocalSocket(ss.accept()); }
  public void close() throws IOException { ss.close(); }
}
