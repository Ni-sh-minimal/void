package app.lehar;
import java.util.*;
import java.util.concurrent.*;
/** Queue, two decks and the mixer. Plain Java, so it can be tested off the phone. */
final class Engine implements Runnable {
  interface Opener { Source open(String id) throws Exception; }
  interface Listener { void changed(); void played(String id, long heardMs, long durMs); void failed(String id, String why); }
  static final int N = 1024;
  private static final float LOUD = 0.004f;       // about -48 dB
  private final class Deck {
    Source s; String id; long pos, end = Long.MAX_VALUE, heard; float ll, lr; float[] pre; int preOff, preLen;
    int read(float[] b, int n) throws Exception {
      n = (int) Math.min(n, Math.max(0, end - pos)); int g = 0;
      if (pre != null) {
        g = Math.min(n, preLen - preOff); System.arraycopy(pre, preOff * 2, b, 0, g * 2);
        preOff += g; if (preOff >= preLen) pre = null;
      }
      if (g < n) g += s.read(b, g * 2, n - g);
      pos += g; return g;
    }
    long len() { return Math.min(end, s.durationMs() * rate / 1000); }
    void close() { try { s.close(); } catch (Throwable t) { } }
  }
  private final Opener opener; private final Output out; private final Listener ls;
  final Spatial spatial = new Spatial();
  private final LinkedBlockingQueue<Runnable> cmds = new LinkedBlockingQueue<Runnable>();
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private volatile boolean alive = true;
  volatile boolean playing; volatile int rate = 44100; volatile float mixSec = 8; volatile boolean smart = true;
  volatile int repeat; volatile boolean shuffle;
  private List<String> queue = new ArrayList<String>(), order = new ArrayList<String>(); private int index;
  private Deck cur, next, old; private boolean preparing, fading, atEnd; private int token, errors; private long fadePos, fadeLen; private float ramp;
  private long startMs;
  private final float[] a = new float[N * 2], b = new float[N * 2];

  Engine(Opener o, Output out, Listener l) { opener = o; this.out = out; ls = l; }
  void post(Runnable r) { cmds.add(r); }

  // ---- queue, safe to read from any thread
  synchronized List<String> queue() { return new ArrayList<String>(queue); }
  synchronized int index() { return index; }
  synchronized String currentId() { return index >= 0 && index < queue.size() ? queue.get(index) : null; }
  private synchronized int nextIndex(boolean user) {
    if (queue.isEmpty()) return -1;
    if (repeat == 2 && !user) return index;
    if (index + 1 < queue.size()) return index + 1;
    return repeat >= 1 ? 0 : -1;
  }
  synchronized void insert(String id, boolean nextUp) {
    order.add(id); if (nextUp && !queue.isEmpty()) queue.add(index + 1, id); else queue.add(id);
  }
  synchronized void remove(int i) {
    if (i == index || i < 0 || i >= queue.size()) return;
    order.remove(queue.remove(i)); if (i < index) index--;
  }
  synchronized void setShuffle(boolean s) {
    shuffle = s; if (queue.isEmpty()) return; String c = queue.get(index);
    if (s) {
      order = new ArrayList<String>(queue); List<String> rest = new ArrayList<String>(queue); rest.remove(index);
      Collections.shuffle(rest); rest.add(0, c); queue = rest; index = 0;
    } else { queue = new ArrayList<String>(order); index = Math.max(0, queue.indexOf(c)); }
  }
  private synchronized void setIndex(int i) { index = i; }

  // ---- commands
  void load(final List<String> ids, final int i, final long ms, final boolean start) { post(new Runnable() { public void run() {
    synchronized (Engine.this) {
      queue = new ArrayList<String>(ids); order = new ArrayList<String>(ids); index = Math.max(0, Math.min(i, ids.size() - 1));
      if (shuffle && start) setShuffle(true);
    }
    dropAll(); errors = 0; startMs = ms; playing = start; if (start) openCurrent(); ls.changed();
  } }); }
  void play() { post(new Runnable() { public void run() {
    if (currentId() == null) return; if (atEnd) { setIndex(0); atEnd = false; }
    errors = 0; playing = true; if (cur == null) openCurrent(); else out.resume(); ls.changed();
  } }); }
  void pause() { post(new Runnable() { public void run() { playing = false; out.pause(); ls.changed(); } }); }
  void jump(final int i) { post(new Runnable() { public void run() { go(i); } }); }
  void next() { post(new Runnable() { public void run() { int i = nextIndex(true); if (i >= 0) go(i); } }); }
  void prev() { post(new Runnable() { public void run() {
    if (positionMs() > 4000 || index() == 0) doSeek(0); else go(index() - 1); } }); }
  void seek(final long ms) { post(new Runnable() { public void run() { doSeek(ms); } }); }
  private void go(int i) {
    if (i < 0 || i >= queue().size()) return; dropAll(); setIndex(i); atEnd = false; errors = 0; startMs = 0; playing = true; openCurrent(); ls.changed();
  }
  private void doSeek(long ms) {
    if (cur == null) { startMs = ms; ls.changed(); return; }
    cancelFade(); dropNext();
    try {
      cur.s.seek(ms); cur.pre = null; cur.pos = ms * rate / 1000; cur.end = Long.MAX_VALUE; out.flush(); ramp = 0;
    } catch (Exception e) { fail(cur.id, e); }
    ls.changed();
  }
  long positionMs() {
    Deck c = cur; if (c == null) return startMs;
    return Math.max(0, (c.pos - out.pending()) * 1000 / rate);
  }
  long durationMs() { Deck c = cur; return c == null ? 0 : c.s.durationMs(); }
  String info() { Deck c = cur; return c == null ? "" : c.s.info(); }
  boolean mixing() { return fading; }

  // ---- deck handling, engine thread only
  private void report(Deck d) { if (d != null && d.heard > 0) { ls.played(d.id, d.heard * 1000 / rate, d.s.durationMs()); d.heard = 0; } }
  private void cancelFade() { fading = false; if (old != null) { old.close(); old = null; } }
  private void dropNext() { token++; preparing = false; if (next != null) { next.close(); next = null; } }
  private void dropAll() { cancelFade(); dropNext(); if (cur != null) { report(cur); cur.close(); cur = null; } out.flush(); }
  private void openCurrent() {
    while (true) {
      String id = currentId(); if (id == null) { playing = false; return; }
      try {
        Deck d = new Deck(); d.id = id; d.s = opener.open(id); setRate(d);
        if (startMs > 0) { d.s.seek(startMs); d.pos = startMs * rate / 1000; startMs = 0; }
        cur = d; ramp = 0; if (playing) out.resume(); return;
      } catch (Exception e) {
        startMs = 0; if (!fail(id, e)) return;
        int i = nextIndex(true); if (i < 0) { playing = false; return; } setIndex(i);
      }
    }
  }
  /** Follows the song's own sample rate, so nothing is converted unless it has to be. */
  private void setRate(Deck d) throws Exception {
    int r = d.s.rate();
    if (!out.open(r)) { r = 48000; if (!out.open(r)) throw new Exception("No audio output"); d.s = new Resampled(d.s, r); }
    rate = r; spatial.setRate(r);
  }
  private boolean fail(String id, Exception e) {
    ls.failed(id, String.valueOf(e.getMessage()));
    if (++errors >= Math.min(5, queue().size())) { playing = false; return false; }
    return true;
  }
  private void prepare() {
    int i = nextIndex(false); if (i < 0) return;
    preparing = true; final int tk = ++token, r = rate; final String id = queue().get(i), cid = cur.id;
    final boolean mix = mixSec > 0, trim = mix && smart; final long dur = cur.s.durationMs();
    worker.execute(new Runnable() { public void run() {
      Deck d = new Deck(); d.id = id; long end = -1; Exception err = null;
      try {
        if (trim) end = tailEnd(cid, dur);
        d.s = opener.open(id); if (mix && d.s.rate() != r) d.s = new Resampled(d.s, r);
        if (trim) skipLead(d);
      } catch (Exception e) { err = e; }
      final Deck fd = d; final long fe = end; final Exception ex = err;
      post(new Runnable() { public void run() {
        if (tk != token || cur == null) { if (fd.s != null) fd.close(); return; }
        if (ex != null) { if (fd.s != null) fd.close(); return; }   // handled when the song ends
        next = fd; if (fe > 0) cur.end = Math.max(cur.pos, fe * rate / 1000);
      } });
    } });
  }
  private long tailEnd(String id, long dur) {
    if (dur < 40000) return -1; Source s = null;
    try {
      long from = dur - 15000, n = 0, last = -1; s = opener.open(id); s.seek(from); float[] t = new float[N * 2]; int g;
      while ((g = s.read(t, 0, N)) > 0) { for (int i = 0; i < g * 2; i++) if (Math.abs(t[i]) > LOUD) last = n + i / 2; n += g; }
      return last < 0 ? from : from + last * 1000 / s.rate() + 60;
    } catch (Exception e) { return -1; } finally { if (s != null) s.close(); }
  }
  private void skipLead(Deck d) throws Exception {
    float[] t = new float[N * 2]; int g; long max = d.s.rate() * 6L;
    while (d.pos < max && (g = d.s.read(t, 0, N)) > 0) {
      int f = -1; for (int i = 0; i < g * 2 && f < 0; i++) if (Math.abs(t[i]) > LOUD) f = i / 2;
      if (f >= 0) { d.pre = t; d.preOff = f; d.preLen = g; d.pos += f; return; }
      d.pos += g;
    }
  }
  private boolean nextStillRight() { int i = nextIndex(false); return next != null && i >= 0 && queue().get(i).equals(next.id); }
  private static float smooth(float x, float lo, float hi) { x = Math.max(0, Math.min(1, (x - lo) / (hi - lo))); return x * x * (3 - 2 * x); }

  int block() throws Exception {
    long left = cur.len() - cur.pos, fade = (long) (Math.min(mixSec, cur.s.durationMs() / 3000f) * rate);
    if (!fading) {
      if (next != null && !nextStillRight()) dropNext();
      if (next == null && !preparing && left < fade + 20L * rate) prepare();
      if (next != null && fade > 0 && left <= fade) { fading = true; fadePos = 0; fadeLen = Math.max(left, rate / 5); ls.changed(); }
    }
    int n = N;
    if (fading) {
      Deck from = old != null ? old : cur, to = old != null ? cur : next;
      int g = from.read(a, n), h = to.read(b, n);
      Arrays.fill(a, g * 2, n * 2, 0); Arrays.fill(b, h * 2, n * 2, 0);
      float k = 1 - (float) Math.exp(-2 * Math.PI * 180 / rate);
      for (int i = 0; i < n; i++) {
        float t = Math.min(1, (float) (fadePos + i) / fadeLen);
        float go = (float) Math.cos(t * Math.PI / 2), gi = (float) Math.sin(t * Math.PI / 2);
        float bo = smart ? 1 - smooth(t, .25f, .6f) : go, bi = smart ? smooth(t, .4f, .75f) : gi;   // swap the bass, like a DJ
        float al = a[2 * i], ar = a[2 * i + 1], bl = b[2 * i], br = b[2 * i + 1];
        from.ll += (al - from.ll) * k; from.lr += (ar - from.lr) * k; to.ll += (bl - to.ll) * k; to.lr += (br - to.lr) * k;
        a[2 * i] = (al - from.ll) * go + from.ll * bo + (bl - to.ll) * gi + to.ll * bi;
        a[2 * i + 1] = (ar - from.lr) * go + from.lr * bo + (br - to.lr) * gi + to.lr * bi;
      }
      fadePos += n; cur.heard += n;
      if (old == null && fadePos * 2 >= fadeLen) {     // halfway: the new song takes over the screen
        int i = nextIndex(false); report(cur); old = cur; cur = next; next = null; preparing = false; setIndex(i < 0 ? index() : i); ls.changed();
      }
      if (fadePos >= fadeLen) { cancelFade(); ls.changed(); }
    } else {
      n = cur.read(a, N); cur.heard += n;
      if (n < N) {
        if (next != null && next.s.rate() == rate && nextStillRight()) {   // gapless
          int i = nextIndex(false); report(cur); cur.close(); cur = next; next = null; preparing = false; setIndex(i);
          int g = cur.read(b, N - n); System.arraycopy(b, 0, a, n * 2, g * 2); n += g; cur.heard += g; ls.changed();
        } else {
          post2(n); while (out.pending() > 0 && cmds.isEmpty() && alive) Thread.sleep(5);
          int i = nextIndex(false); report(cur); cur.close(); cur = null; dropNext();
          if (i < 0) { playing = false; atEnd = true; out.flush(); out.pause(); } else { setIndex(i); openCurrent(); }
          ls.changed(); return n;
        }
      }
    }
    post2(n); return n;
  }
  private void post2(int n) {
    if (n <= 0) return; boolean dsp = fading || spatial.active();
    if (ramp < 1) { float st = 1f / (rate * .012f); for (int i = 0; i < n; i++) { ramp = Math.min(1, ramp + st); a[2 * i] *= ramp; a[2 * i + 1] *= ramp; } }
    spatial.process(a, n);
    if (dsp) for (int i = 0; i < n * 2; i++) { float x = a[i], m = Math.abs(x); if (m > .9f) a[i] = Math.signum(x) * (.9f + .1f * (float) Math.tanh((m - .9f) * 10)); }
    out.write(a, n);
  }
  public void run() {
    while (alive) {
      try {
        Runnable c = playing && cur != null ? cmds.poll() : cmds.poll(1, TimeUnit.SECONDS);
        if (c != null) { c.run(); continue; }
        if (playing && cur != null) { block(); if (cur != null && cur.heard > rate * 2L) errors = 0; }
      } catch (InterruptedException e) { return; }
      catch (Exception e) {
        String id = cur != null ? cur.id : "?"; dropAll();
        if (fail(id, e)) { int i = nextIndex(true); if (i < 0) playing = false; else { setIndex(i); openCurrent(); } }
        ls.changed();
      }
    }
    dropAll(); out.close(); worker.shutdown();
  }
  void shutdown() { alive = false; }
}
