package app.lehar;
import java.io.*; import java.net.*; import java.security.MessageDigest; import java.util.*; import java.util.concurrent.*;
/** A tiny web server on the host's phone. Friends on the same Wi-Fi see the queue and add songs; the music stays on the host's phone. */
final class Party {
  interface Host { byte[] page(String name) throws IOException; void ask(int id, String op, String data, String who, String uid); void people(String names); }
  static final int PORT = 43119, CALL = 43120; static final String HELLO = "VOIDPARTY1";
  final String code; volatile String state = "{}"; private final Host host; private ServerSocket srv; private final ExecutorService pool = new ThreadPoolExecutor(2, 24, 20, TimeUnit.SECONDS, new SynchronousQueue<Runnable>());
  private final Map<Integer, BlockingQueue<String>> waiting = new ConcurrentHashMap<Integer, BlockingQueue<String>>(); private int ids;
  private final Map<String, Long> seen = new ConcurrentHashMap<String, Long>(); private volatile String lastPeople = ""; private final Map<String, String> names = new ConcurrentHashMap<String, String>(), where = new ConcurrentHashMap<String, String>();
  /** What each friend may do, as JSON for their screen. "*" is for anyone new. The host's phone checks every request again itself. */
  Map<String, String> can = new ConcurrentHashMap<String, String>(); private final Set<String> gone = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
  static final Set<String> CONTROL = new HashSet<String>(Arrays.asList("/play", "/pause", "/skip", "/seek", "/order", "/remove"));
  /** Shows a friend the door. Their phone's address is refused too, so a new name does not let them back in. */
  void kick(String id) { gone.add(id); String a = where.get(id); if (a != null) gone.add(a); seen.remove(id); }
  private final Map<String, int[]> wrong = new ConcurrentHashMap<String, int[]>(); private final Map<String, Long> lastAdd = new ConcurrentHashMap<String, Long>();
  Party(String code, Host h) { this.code = code; host = h; }
  /** This phone's address on Wi-Fi or its own hotspot, never the mobile network. */
  static String ip() {
    String best = null;
    try { for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
      String k = n.getName(); if (!n.isUp() || n.isLoopback() || k.startsWith("rmnet") || k.startsWith("ccmni") || k.startsWith("tun") || k.startsWith("pdp") || k.startsWith("v4-") || k.startsWith("tailscale")) continue;
      for (InetAddress a : Collections.list(n.getInetAddresses())) if (a instanceof Inet4Address && a.isSiteLocalAddress()) { if (k.startsWith("wlan") || k.startsWith("swlan") || k.startsWith("ap")) return a.getHostAddress(); best = a.getHostAddress(); }
    } } catch (Exception e) { } return best;
  }
  static String tag(String code) {
    try { byte[] d = MessageDigest.getInstance("SHA-256").digest(("void:" + code).getBytes("UTF-8")); StringBuilder b = new StringBuilder(); for (int i = 0; i < 6; i++) b.append(String.format("%02x", d[i])); return b.toString(); } catch (Exception e) { return ""; }
  }
  synchronized int start() throws IOException {
    try { srv = new ServerSocket(PORT); } catch (IOException e) { srv = new ServerSocket(0); }
    final ServerSocket s = srv;
    new Thread() { public void run() { while (!s.isClosed()) try { final Socket k = s.accept(); try { pool.execute(new Runnable() { public void run() { serve(k); } }); } catch (RejectedExecutionException e) { k.close(); } } catch (IOException e) { } } }.start();
    new Thread() { public void run() { shout(s); } }.start(); return s.getLocalPort();
  }
  synchronized void stop() { try { if (srv != null) srv.close(); } catch (IOException e) { } pool.shutdownNow(); }
  private void shout(ServerSocket s) {
    DatagramSocket d = null;
    try { d = new DatagramSocket(); d.setBroadcast(true); byte[] b = (HELLO + "|" + s.getLocalPort() + "|" + tag(code)).getBytes("UTF-8");
      while (!s.isClosed()) {
        List<InetAddress> to = new ArrayList<InetAddress>(); to.add(InetAddress.getByName("255.255.255.255"));
        try { for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) if (n.isUp()) for (InterfaceAddress a : n.getInterfaceAddresses()) if (a.getBroadcast() != null) to.add(a.getBroadcast()); } catch (Exception e) { }
        for (InetAddress a : to) try { d.send(new DatagramPacket(b, b.length, a, CALL)); } catch (Exception e) { }
        gone(); Thread.sleep(1200);
      }
    } catch (Exception e) { } finally { if (d != null) d.close(); }
  }
  private void gone() { long now = System.currentTimeMillis(); for (Map.Entry<String, Long> e : seen.entrySet()) if (now - e.getValue() > 20000) seen.remove(e.getKey());
    StringBuilder b = new StringBuilder(); for (String n : new TreeSet<String>(seen.keySet())) b.append(b.length() > 0 ? "\n" : "").append(n).append('\t').append(names.get(n)); String p = b.toString(); if (!p.equals(lastPeople)) { lastPeople = p; host.people(p); } }
  static String line(InputStream in, int max) throws IOException {
    ByteArrayOutputStream o = new ByteArrayOutputStream(); int b; while ((b = in.read()) >= 0 && b != '\n') { if (o.size() >= max) throw new IOException("too long"); if (b != '\r') o.write(b); } if (b < 0 && o.size() == 0) return null; return o.toString("UTF-8");
  }
  private static void send(OutputStream out, int status, String type, byte[] b) throws IOException {
    out.write(("HTTP/1.1 " + status + " " + (status == 200 ? "OK" : "No") + "\r\nContent-Type: " + type + "\r\nContent-Length: " + b.length + "\r\nCache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\nReferrer-Policy: no-referrer\r\n"
      + "Content-Security-Policy: default-src 'none'; img-src data: https://*.scdn.co https://*.spotifycdn.com; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'self'; font-src 'self'; frame-ancestors 'none'\r\nConnection: close\r\n\r\n").getBytes("UTF-8")); out.write(b); out.flush();
  }
  static String name(String n) { n = n == null ? "" : n.replaceAll("[\\p{Cntrl}<>\"&|]", "").trim(); return n.isEmpty() ? "Guest" : n.length() > 20 ? n.substring(0, 20) : n; }
  private void serve(Socket k) {
    try {
      k.setSoTimeout(8000); InputStream in = new BufferedInputStream(k.getInputStream()); OutputStream out = k.getOutputStream(); String first = line(in, 2048); if (first == null) return;
      String[] q = first.split(" "); if (q.length < 2) return; String key = "", who = "", uid = ""; int len = 0, n = 0; String h;
      while ((h = line(in, 4096)) != null && !h.isEmpty()) { if (++n > 60) return; int c = h.indexOf(':'); if (c < 0) continue; String a = h.substring(0, c).toLowerCase(Locale.US), v = h.substring(c + 1).trim();
        if (a.equals("x-party")) key = v; else if (a.equals("x-name")) try { who = URLDecoder.decode(v, "UTF-8"); } catch (Exception e) { } else if (a.equals("x-id")) uid = v; else if (a.equals("content-length")) try { len = Integer.parseInt(v); } catch (Exception e) { } }
      if (q[0].equals("GET")) { String p = q[1].split("\\?")[0]; if (p.equals("/")) send(out, 200, "text/html; charset=utf-8", host.page("guest.html")); else if (p.equals("/l.woff2")) send(out, 200, "font/woff2", host.page("l.woff2")); else send(out, 404, "text/plain", new byte[0]); return; }
      if (!q[0].equals("POST") || len < 0 || len > 4096) { send(out, 400, "text/plain", new byte[0]); return; }
      byte[] body = new byte[len]; int got = 0, r; while (got < len && (r = in.read(body, got, len - got)) > 0) got += r;
      String from = k.getInetAddress().getHostAddress(); long now = System.currentTimeMillis(); int minute = (int) (now / 60000); int[] w = wrong.get(from); if (w != null && w[0] == minute && w[1] >= 15) { send(out, 429, "application/json", "{}".getBytes("UTF-8")); return; }
      if (!MessageDigest.isEqual(key.getBytes("UTF-8"), code.getBytes("UTF-8"))) { if (w == null || w[0] != minute) wrong.put(from, w = new int[]{minute, 0}); w[1]++; send(out, 403, "application/json", "{}".getBytes("UTF-8")); return; }
      if (!uid.matches("[a-f0-9]{24}")) uid = "ip." + from; if (gone.contains(uid) || gone.contains(from)) { send(out, 410, "application/json", "{}".getBytes("UTF-8")); return; }
      who = name(who); names.put(uid, who); where.put(uid, from); seen.put(uid, now); String data = new String(body, 0, got, "UTF-8"), res;
      if (q[1].equals("/state")) { String c = can.get(uid); if (c == null) c = can.get("*"); String s = state; res = c == null || !s.endsWith("}") ? s : s.substring(0, s.length() - 1) + (s.length() > 2 ? "," : "") + "\"can\":" + c + "}"; }
      else if (q[1].equals("/search") || q[1].equals("/add") || CONTROL.contains(q[1])) {
        if (!q[1].equals("/search")) { boolean add = q[1].equals("/add"); String from1 = add ? from : from + "!"; Long l = lastAdd.get(from1); if (l != null && now - l < (add ? 1200 : 350)) { send(out, 429, "application/json", "{}".getBytes("UTF-8")); return; } lastAdd.put(from1, now); }
        int id; BlockingQueue<String> a = new ArrayBlockingQueue<String>(1); synchronized (this) { id = ++ids; } waiting.put(id, a);
        try { host.ask(id, q[1].substring(1), data.length() > 200 ? data.substring(0, 200) : data, who, uid); res = a.poll(12, TimeUnit.SECONDS); } finally { waiting.remove(id); }
        if (res == null) { send(out, 504, "application/json", "{}".getBytes("UTF-8")); return; }
      } else { send(out, 404, "application/json", "{}".getBytes("UTF-8")); return; }
      send(out, 200, "application/json; charset=utf-8", res.getBytes("UTF-8"));
    } catch (Exception e) { } finally { try { k.close(); } catch (IOException e) { } }
  }
  void reply(int id, String json) { BlockingQueue<String> q = waiting.get(id); if (q != null) q.offer(json); }

  // ---- guest side, used when a friend joins from inside Void
  static String find(String code, int ms) {
    DatagramSocket d = null; String want = tag(code);
    try { d = new DatagramSocket(null); d.setReuseAddress(true); d.bind(new InetSocketAddress(CALL)); long end = System.currentTimeMillis() + ms; byte[] b = new byte[96];
      while (System.currentTimeMillis() < end) { d.setSoTimeout((int) Math.max(1, end - System.currentTimeMillis())); DatagramPacket p = new DatagramPacket(b, b.length); d.receive(p); String[] m = new String(b, 0, p.getLength(), "UTF-8").split("\\|");
        if (m.length == 3 && m[0].equals(HELLO) && m[2].equals(want) && m[1].matches("\\d{2,5}")) return p.getAddress().getHostAddress() + ":" + m[1]; }
    } catch (Exception e) { } finally { if (d != null) d.close(); } return null;
  }
  /** Returns the status code, a space, then the answer. */
  static String call(String addr, String path, String code, String who, String uid, String data) {
    Socket k = new Socket();
    try {
      if (!addr.matches("\\d{1,3}(\\.\\d{1,3}){3}:\\d{2,5}") || !path.matches("[a-z]+") || !code.matches("[A-Z0-9]{6}") || !uid.matches("[a-f0-9]{0,24}")) return "0 "; int i = addr.indexOf(':'); InetAddress a = InetAddress.getByName(addr.substring(0, i)); if (!a.isSiteLocalAddress() && !a.isLoopbackAddress()) return "0 ";
      k.connect(new InetSocketAddress(a, Integer.parseInt(addr.substring(i + 1))), 4000); k.setSoTimeout(14000); byte[] b = data.getBytes("UTF-8");
      k.getOutputStream().write(("POST /" + path + " HTTP/1.1\r\nHost: " + addr + "\r\nX-Party: " + code + "\r\nX-Name: " + URLEncoder.encode(who, "UTF-8") + "\r\nX-Id: " + uid + "\r\nContent-Length: " + b.length + "\r\n\r\n").getBytes("UTF-8")); k.getOutputStream().write(b);
      InputStream in = new BufferedInputStream(k.getInputStream()); String s = line(in, 256), h; if (s == null) return "0 "; while ((h = line(in, 4096)) != null && !h.isEmpty()) { }
      ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] t = new byte[8192]; int n; while ((n = in.read(t)) > 0 && o.size() < 400000) o.write(t, 0, n); return s.split(" ")[1] + " " + o.toString("UTF-8");
    } catch (Exception e) { return "0 "; } finally { try { k.close(); } catch (IOException e) { } }
  }
}
