package app.lehar;
import android.app.*; import android.content.*; import android.os.*;
/** Wakes Void at the end of the current song, so queue changes can be applied with the screen off. */
public class HoldService extends Service implements Runnable {
  static volatile long at; static volatile HoldService me; private final Handler h = new Handler(Looper.getMainLooper()); private PowerManager.WakeLock wake;
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public void onCreate() { me = this; PartyService.note(this, 5, "hold", "Queue changes", "Queue changed", "Your changes start after this song", null, HoldService.class);
    wake = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "void:hold"); wake.acquire(40 * 60 * 1000L); aim(); }
  void aim() { h.removeCallbacks(this); h.postDelayed(this, Math.max(0, at - System.currentTimeMillis())); }
  @Override public int onStartCommand(Intent i, int f, int id) { aim(); return START_NOT_STICKY; }
  @Override public void run() { Player.Ui u = PartyService.ui; if (u == null) { stopSelf(); return; } u.push("edge", ""); final long was = at; h.postDelayed(new Runnable() { public void run() { if (at == was) stopSelf(); } }, 25000); }
  @Override public void onDestroy() { me = null; h.removeCallbacksAndMessages(null); if (wake.isHeld()) wake.release(); stopForeground(true); }
}
