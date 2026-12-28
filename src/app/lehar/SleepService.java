package app.lehar;
import android.app.*; import android.content.*; import android.media.AudioManager; import android.os.*; import android.view.KeyEvent;
/** Sleep timer. Stays awake with the screen off, then fades the music out and pauses it. */
public class SleepService extends Service implements Runnable, AudioManager.OnAudioFocusChangeListener {
  static volatile long end; static volatile boolean fade; static volatile String label = ""; static volatile SleepService me; static volatile Player.Ui ui;
  private final Handler h = new Handler(Looper.getMainLooper()); private PowerManager.WakeLock wake; private AudioManager am; private String shown; private boolean firing; private long beat; private int vol = -1;
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public void onCreate() {
    me = this; am = (AudioManager) getSystemService(AUDIO_SERVICE);
    wake = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "void:sleep"); wake.acquire(12 * 3600 * 1000L);
    try { Class<?> k = Class.forName("android.app.NotificationChannel"); Object ch = k.getConstructor(String.class, CharSequence.class, int.class).newInstance("sleep", "Sleep timer", 2);
      NotificationManager.class.getMethod("createNotificationChannel", k).invoke(getSystemService(NOTIFICATION_SERVICE), ch); } catch (Exception e) { }
    note(true); h.post(this);
  }
  @Override public int onStartCommand(Intent i, int f, int id) {
    if (i != null && "off".equals(i.getAction())) { push("sleepoff", ""); stopSelf(); return START_NOT_STICKY; }
    note(true); return START_NOT_STICKY;
  }
  private static void push(String f, String j) { Player.Ui u = ui; if (u != null) u.push(f, j); }
  private void note(boolean force) {
    if (!force && label.equals(shown)) return; shown = label; Notification.Builder b;
    try { b = Notification.Builder.class.getConstructor(Context.class, String.class).newInstance(this, "sleep"); } catch (Exception e) { b = new Notification.Builder(this); }
    b.setSmallIcon(R.drawable.ic_wave).setContentTitle("Sleep timer").setContentText(label).setOngoing(true).setShowWhen(false)
      .setContentIntent(PendingIntent.getActivity(this, 2, new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), 1 << 26))
      .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_close), "Turn off", PendingIntent.getService(this, 3, new Intent(this, SleepService.class).setAction("off"), 1 << 26)).build());
    try { startForeground(2, b.build()); } catch (Exception e) { android.util.Log.e("Void", "sleep", e); }
  }
  @Override public void run() {
    if (firing) return; long now = System.currentTimeMillis(), left = end - now, lead = fade ? 15000 : 0;
    if (left <= lead) { firing = true; if (fade) down(0); else stopMusic(); return; }
    if (now - beat >= 15000) { beat = now; push("beat", ""); } note(false);
    h.postDelayed(this, Math.max(40, Math.min(1000, left - lead)));
  }
  private void down(final int step) {
    try { if (step == 0) vol = am.getStreamVolume(AudioManager.STREAM_MUSIC); int v = Math.round(vol * (1 - (step + 1) / 15f)); if (vol > 0) am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.max(0, v), 0); } catch (Exception e) { }
    h.postDelayed(new Runnable() { public void run() { if (step >= 13) stopMusic(); else down(step + 1); } }, 1000);
  }
  private void stopMusic() {
    Player p = Player.get(this); if (p.engine.playing) p.pause();
    else if (am.isMusicActive()) { am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE)); am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE)); }
    push("slept", "");
    h.postDelayed(new Runnable() { public void run() { if (am.isMusicActive()) am.requestAudioFocus(SleepService.this, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN); } }, 2500);   // last resort: take the speaker
    h.postDelayed(new Runnable() { public void run() { am.abandonAudioFocus(SleepService.this); restore(); stopSelf(); } }, 5000);
  }
  private void restore() { try { if (vol >= 0) am.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0); } catch (Exception e) { } vol = -1; }
  static void now() { end = 0; fade = false; }
  @Override public void onAudioFocusChange(int f) { }
  @Override public void onDestroy() { me = null; h.removeCallbacksAndMessages(null); restore(); if (wake.isHeld()) wake.release(); stopForeground(true); }
}
