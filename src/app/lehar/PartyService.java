package app.lehar;
import android.app.*; import android.content.*; import android.net.wifi.WifiManager; import android.os.*; import java.io.*; import org.json.JSONObject;
/** Keeps the party going while the host's screen is off. */
public class PartyService extends Service implements Party.Host {
  static volatile PartyService me; static volatile Player.Ui ui; static volatile String code = "", state = "{}"; static final java.util.Map<String, String> can = new java.util.concurrent.ConcurrentHashMap<String, String>(); Party party; private PowerManager.WakeLock wake; private WifiManager.WifiLock wifi;
  static void push(String f, String j) { Player.Ui u = ui; if (u != null) u.push(f, j); }
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public void onCreate() {
    note(this, 4, "party", "Party", "Party is on", "Friends can add songs", "End party", PartyService.class);
    wake = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "void:party"); wake.acquire(12 * 3600 * 1000L);
    try { wifi = ((WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE)).createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "void:party"); wifi.acquire(); } catch (Exception e) { }
    party = new Party(code, this); party.state = state; party.can = can; me = this;
    new Thread() { public void run() { String a = "null"; try { int port = party.start(); String ip = Party.ip(); if (ip != null) a = JSONObject.quote(ip + ":" + port); else a = "'nowifi'"; } catch (IOException e) { } push("partyon", a); } }.start();
  }
  /** Shared by the small helper services: a quiet notification with one button that ends them. */
  static void note(Service s, int id, String ch, String chName, String title, String text, String off, Class<?> self) {
    try { Class<?> k = Class.forName("android.app.NotificationChannel"); Object c = k.getConstructor(String.class, CharSequence.class, int.class).newInstance(ch, chName, 2); NotificationManager.class.getMethod("createNotificationChannel", k).invoke(s.getSystemService(NOTIFICATION_SERVICE), c); } catch (Exception e) { }
    Notification.Builder b; try { b = Notification.Builder.class.getConstructor(Context.class, String.class).newInstance(s, ch); } catch (Exception e) { b = new Notification.Builder(s); }
    b.setSmallIcon(R.drawable.ic_wave).setContentTitle(title).setContentText(text).setOngoing(true).setShowWhen(false).setContentIntent(PendingIntent.getActivity(s, id, new Intent(s, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), 1 << 26));
    if (off != null) b.addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(s, R.drawable.ic_close), off, PendingIntent.getService(s, id + 20, new Intent(s, self).setAction("off"), 1 << 26)).build());
    try { s.startForeground(id, b.build()); } catch (Exception e) { android.util.Log.e("Void", "note", e); }
  }
  @Override public int onStartCommand(Intent i, int f, int id) { if (i != null && "off".equals(i.getAction())) stopSelf(); return START_NOT_STICKY; }
  @Override public void onDestroy() { me = null; if (party != null) party.stop(); if (wake.isHeld()) wake.release(); if (wifi != null && wifi.isHeld()) wifi.release(); push("partyoff", ""); stopForeground(true); }
  public byte[] page(String n) throws IOException { return Library.bytes(getAssets().open(n)); }
  public void ask(int id, String op, String data, String who, String uid) { push("partyask", id + "," + JSONObject.quote(op) + "," + JSONObject.quote(data) + "," + JSONObject.quote(who) + "," + JSONObject.quote(uid)); }
  public void people(String names) { push("partypeople", JSONObject.quote(names)); }
}
