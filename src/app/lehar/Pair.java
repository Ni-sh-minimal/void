package app.lehar;
import android.content.Context; import android.net.wifi.WifiManager; import android.os.Build;
import java.io.*; import java.net.*; import java.util.*; import java.util.concurrent.*;
/** Carries one sealed message from the phone to the TV over the home network. The contents are locked in JavaScript with the code on the TV. */
final class Pair {
  static final int PORT = 43118; private static final String HELLO = "VOIDTV1";
  private final Context c; private final Player.Ui ui; private volatile ServerSocket srv; private volatile BlockingQueue<Boolean> answer;
  Pair(Context c, Player.Ui ui) { this.c = c; this.ui = ui; }
  static String ip() { return Party.ip(); }
  private static String line(InputStream in, int max) throws IOException {
    ByteArrayOutputStream o = new ByteArrayOutputStream(); int b; while ((b = in.read()) >= 0 && b != '\n') { if (o.size() >= max) throw new IOException("too long"); o.write(b); } return o.toString("UTF-8");
  }
  private void info() { ServerSocket s = srv; String a = ip(); if (s != null && a != null) ui.push("pairinfo", "'" + a + ":" + s.getLocalPort() + "'"); }
  /** TV side: listen, and announce where. */
  synchronized void serve() {
    if (srv != null) { info(); return; }
    final ServerSocket s; try { s = new ServerSocket(0); } catch (IOException e) { return; } srv = s; info();
    new Thread() { public void run() {
      while (!s.isClosed()) try {
        Socket k = s.accept();
        try {
          k.setSoTimeout(8000); String m = line(k.getInputStream(), 16384); if (!m.matches("[A-Za-z0-9+/=.]+")) continue;
          answer = new ArrayBlockingQueue<Boolean>(1); ui.push("paired", "'" + m + "'"); Boolean ok = answer.poll(10, TimeUnit.SECONDS);
          k.getOutputStream().write((ok != null && ok ? "ok\n" : "no\n").getBytes("UTF-8")); if (ok != null && ok) Pair.this.stop();
        } finally { k.close(); }
      } catch (Exception e) { }
    } }.start();
    new Thread() { public void run() {
      DatagramSocket d = null;
      try {
        d = new DatagramSocket(); d.setBroadcast(true); byte[] b = (HELLO + "|" + s.getLocalPort()).getBytes("UTF-8");
        while (!s.isClosed()) {
          List<InetAddress> to = new ArrayList<InetAddress>(); to.add(InetAddress.getByName("255.255.255.255"));
          try { for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) if (n.isUp()) for (InterfaceAddress a : n.getInterfaceAddresses()) if (a.getBroadcast() != null) to.add(a.getBroadcast()); } catch (Exception e) { }
          for (InetAddress a : to) try { d.send(new DatagramPacket(b, b.length, a, PORT)); } catch (Exception e) { }
          Thread.sleep(1000);
        }
      } catch (Exception e) { } finally { if (d != null) d.close(); }
    } }.start();
  }
  void reply(boolean ok) { BlockingQueue<Boolean> q = answer; if (q != null) q.offer(ok); }
  void stop() { ServerSocket s = srv; srv = null; if (s != null) try { s.close(); } catch (IOException e) { } }
  /** Phone side: wait for the TV's announcement. */
  void find() { new Thread() { public void run() {
    WifiManager.MulticastLock l = null; DatagramSocket d = null; String got = "null";
    try {
      try { l = ((WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE)).createMulticastLock("void"); l.acquire(); } catch (Exception e) { }
      d = new DatagramSocket(null); d.setReuseAddress(true); d.bind(new InetSocketAddress(PORT)); long end = System.currentTimeMillis() + 10000; byte[] b = new byte[64];
      while (System.currentTimeMillis() < end) {
        d.setSoTimeout((int) Math.max(1, end - System.currentTimeMillis())); DatagramPacket p = new DatagramPacket(b, b.length); d.receive(p); String m = new String(b, 0, p.getLength(), "UTF-8");
        if (m.matches(HELLO + "\\|\\d{2,5}")) { got = "'" + p.getAddress().getHostAddress() + ":" + m.substring(HELLO.length() + 1) + "'"; break; }
      }
    } catch (Exception e) { } finally { if (d != null) d.close(); if (l != null && l.isHeld()) l.release(); }
    ui.push("tvfound", got);
  } }.start(); }
  void send(final String addr, final String msg) { new Thread() { public void run() {
    String r = "none"; Socket k = new Socket();
    try {
      int i = addr.lastIndexOf(':'); k.connect(new InetSocketAddress(InetAddress.getByName(addr.substring(0, i)), Integer.parseInt(addr.substring(i + 1))), 6000); k.setSoTimeout(15000);
      k.getOutputStream().write((msg + "\n").getBytes("UTF-8")); r = line(k.getInputStream(), 16); if (!r.equals("ok") && !r.equals("no")) r = "none";
    } catch (Exception e) { } finally { try { k.close(); } catch (IOException e) { } }
    ui.push("tvsent", "'" + r + "'");
  } }.start(); }
}
