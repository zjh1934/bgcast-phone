package android.os;
public class Process {
  public static int myPid() { return (int) ProcessHandle.current().pid(); }
  public static int myUid() { return 2000; }
  public static void killProcess(int pid) { try { Runtime.getRuntime().exec(new String[]{"kill", "-9", String.valueOf(pid)}).waitFor(); } catch (Exception e) {} }
}
