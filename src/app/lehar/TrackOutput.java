package app.lehar;
import android.media.*; import android.os.SystemClock;
final class TrackOutput implements Output {
  private AudioTrack t; private int rate; private volatile long written; private boolean run; private long lastHead = -1, lastAt;
  public synchronized boolean open(int r) {
    if (t != null && r == rate) return true;
    if (t != null) { t.release(); t = null; }
    try {
      int min = AudioTrack.getMinBufferSize(r, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT); if (min <= 0) return false;
      t = new AudioTrack(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
        new AudioFormat.Builder().setSampleRate(r).setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build(),
        Math.max(min * 2, (int) (r * .35f) * 8), AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE);
      if (t.getState() != AudioTrack.STATE_INITIALIZED) { t.release(); t = null; return false; }
    } catch (Exception e) { t = null; return false; }
    rate = r; written = 0; lastHead = -1; if (run) t.play(); return true;
  }
  public void write(float[] b, int n) {
    AudioTrack k = t; if (k == null) return; int off = 0, len = n * 2;
    while (off < len) {
      int w = k.write(b, off, len - off, AudioTrack.WRITE_BLOCKING);
      if (w == -6) { int r = rate; synchronized (this) { t.release(); t = null; } open(r); return; }
      if (w <= 0) return; off += w; written += w / 2;
    }
  }
  public synchronized void pause() { run = false; if (t != null) t.pause(); }
  public synchronized void resume() { run = true; lastHead = -1; if (t != null) t.play(); }
  public synchronized void flush() { if (t == null) return; t.pause(); t.flush(); written = 0; lastHead = -1; if (run) t.play(); }
  public synchronized long pending() {
    if (t == null) return 0; long h = t.getPlaybackHeadPosition() & 0xffffffffL, now = SystemClock.elapsedRealtime();
    if (h != lastHead) { lastHead = h; lastAt = now; } else if (run && now - lastAt > 500) return 0;
    return Math.max(0, written - h);
  }
  public synchronized void close() { if (t != null) t.release(); t = null; }
}
