package app.lehar;
import android.content.*; import android.media.AudioManager; import android.os.*; import java.io.*; import java.util.*; import org.json.*;
/** One per process. Owns the engine and everything Android needs around it. */
final class Player implements Engine.Listener, AudioManager.OnAudioFocusChangeListener {
  interface Ui { void push(String fn, String json); }
  private static Player me;
  static synchronized Player get(Context c) { if (me == null) me = new Player(c.getApplicationContext()); return me; }
  final Context c; final Library lib; final Engine engine; volatile Ui ui; volatile Runnable service;
  private final AudioManager am; private final PowerManager.WakeLock wake; private final Handler main = new Handler(Looper.getMainLooper());
  private boolean resumeOnGain, noisyOn; private final File dir;
  private final BroadcastReceiver noisy = new BroadcastReceiver() { public void onReceive(Context x, Intent i) { pause(); } };
  private Player(Context ctx) {
    c = ctx; dir = c.getFilesDir(); lib = new Library(c); am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
    wake = ((PowerManager) c.getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lehar:play"); wake.setReferenceCounted(false);
    engine = new Engine(new Engine.Opener() { public Source open(String id) throws Exception { return new AndroidSource(c, Library.uri(id)); } }, new TrackOutput(), this);
    try { JSONObject s = new JSONObject(load("settings")); apply(s); } catch (Exception e) { }
    Thread t = new Thread(engine, "lehar-audio") { public void run() { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO); super.run(); } }; t.start();
  }
  private boolean restored;
  synchronized String scan() {
    String s = lib.scan();
    if (!restored && s.length() > 2) { restored = true;
      try {
        JSONObject q = new JSONObject(load("queue")); JSONArray a = q.getJSONArray("q"); List<String> ids = new ArrayList<String>(); int idx = q.getInt("i"), at = 0; long ms = q.optLong("ms");
        for (int i = 0; i < a.length(); i++) { if (i == idx) at = ids.size(); if (lib.get(a.getString(i)) != null) ids.add(a.getString(i)); else if (i == idx) ms = 0; }
        if (!ids.isEmpty() && engine.queue().isEmpty()) engine.load(ids, Math.min(at, ids.size() - 1), ms, false);
      } catch (Exception e) { }
    }
    return s;
  }
  void apply(JSONObject s) {
    engine.mixSec = (float) s.optDouble("mix", 8); engine.smart = s.optBoolean("smart", true);
    engine.spatial.on = s.optBoolean("eightD", false); engine.spatial.seconds = (float) Math.max(2, s.optDouble("orbit", 10)); engine.spatial.depth = (float) s.optDouble("depth", .7);
  }
  // ---- transport
  private boolean focus() { return am.requestAudioFocus(this, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED; }
  private void begin() {
    resumeOnGain = false; wake.acquire(6 * 3600 * 1000L);
    if (!noisyOn) { noisyOn = true; c.registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)); }
    if (service == null) try { Context.class.getMethod("startForegroundService", Intent.class).invoke(c, new Intent(c, PlayerService.class)); } catch (Exception e) { android.util.Log.e("Void", "service", e); }
  }
  void playQueue(List<String> ids, int i) { if (ids.isEmpty() || !focus()) return; begin(); engine.load(ids, i, 0, true); }
  void play() { if (engine.currentId() == null || !focus()) return; begin(); engine.play(); }
  void pause() { resumeOnGain = false; engine.pause(); saveQueue(); if (wake.isHeld()) wake.release(); }
  void toggle() { if (engine.playing) pause(); else play(); }
  void next() { if (focus()) { begin(); engine.next(); } }
  void prev() { if (focus()) { begin(); engine.prev(); } }
  void jump(int i) { if (focus()) { begin(); engine.jump(i); } }
  public void onAudioFocusChange(int f) {
    if (f == AudioManager.AUDIOFOCUS_GAIN) { if (resumeOnGain) { resumeOnGain = false; play(); } }
    else if (f == AudioManager.AUDIOFOCUS_LOSS) pause();
    else if (f == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) { boolean p = engine.playing; pause(); resumeOnGain = p; }
  }
  // ---- engine events
  public void changed() {
    main.post(new Runnable() { public void run() { if (service != null) service.run(); if (!engine.playing && wake.isHeld()) wake.release(); } });
    push("state", state()); saveQueue();
  }
  public void played(String id, long ms, long dur) {
    Library.Track t = lib.get(id); if (t == null || ms < 5000) return;
    try {
      String l = new JSONObject().put("i", id).put("t", t.title).put("a", t.artist).put("al", t.album).put("ts", System.currentTimeMillis()).put("ms", ms).put("d", dur).toString();
      log(l);
      push("logged", l);
    } catch (Exception e) { }
  }
  synchronized void log(String l) { try { FileOutputStream o = new FileOutputStream(new File(dir, "plays.jsonl"), true); o.write((l + "\n").getBytes("UTF-8")); o.close(); } catch (Exception e) { } }
  public void failed(String id, String why) { Library.Track t = lib.get(id); push("failed", JSONObject.quote(t == null ? "" : t.title)); }
  private void push(String f, String j) { Ui u = ui; if (u != null) u.push(f, j); }
  String state() {
    try {
      return new JSONObject().put("id", engine.currentId()).put("i", engine.index()).put("q", new JSONArray(engine.queue())).put("p", engine.playing).put("ms", engine.positionMs())
        .put("d", engine.durationMs()).put("sh", engine.shuffle).put("rp", engine.repeat).put("info", engine.info()).put("mx", engine.mixing()).toString();
    } catch (Exception e) { return "{}"; }
  }
  // ---- storage
  synchronized String history() { try { return "[" + new String(Library.bytes(new FileInputStream(new File(dir, "plays.jsonl"))), "UTF-8").trim().replace("\n", ",") + "]"; } catch (Exception e) { return "[]"; } }
  synchronized void setHistory(String lines) { try { File t = new File(dir, "plays.tmp"); FileOutputStream o = new FileOutputStream(t); o.write(lines.getBytes("UTF-8")); o.close(); t.renameTo(new File(dir, "plays.jsonl")); } catch (Exception e) { } }
  private File file(String k) { return new File(dir, k.replaceAll("[^a-z]", "") + ".json"); }
  synchronized String load(String k) { try { return new String(Library.bytes(new FileInputStream(file(k))), "UTF-8"); } catch (Exception e) { return ""; } }
  synchronized void save(String k, String v) {
    try { File t = new File(dir, k.replaceAll("[^a-z]", "") + ".tmp"); FileOutputStream o = new FileOutputStream(t); o.write(v.getBytes("UTF-8")); o.close(); t.renameTo(file(k)); } catch (Exception e) { }
  }
  void saveQueue() {
    List<String> q = engine.queue(); if (q.isEmpty()) return;
    try { save("queue", new JSONObject().put("q", new JSONArray(q)).put("i", engine.index()).put("ms", engine.positionMs()).toString()); } catch (Exception e) { }
  }
}
