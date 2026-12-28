package app.lehar;
import android.app.*; import android.content.*; import android.graphics.*; import android.media.MediaMetadata; import android.media.session.*; import android.os.*;
/** Keeps music going with the screen off and draws the notification and lock-screen controls. */
public class PlayerService extends Service implements Runnable {
  private Player p; private MediaSession ses; private String artId; private Bitmap art; private boolean fg;
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public void onCreate() {
    p = Player.get(this);
    try {
      Class<?> k = Class.forName("android.app.NotificationChannel");
      Object ch = k.getConstructor(String.class, CharSequence.class, int.class).newInstance("play", "Now playing", 2);
      NotificationManager.class.getMethod("createNotificationChannel", k).invoke(getSystemService(NOTIFICATION_SERVICE), ch);
    } catch (Exception e) { }
    ses = new MediaSession(this, "Void"); ses.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
    ses.setCallback(new MediaSession.Callback() {
      @Override public void onPlay() { p.play(); } @Override public void onPause() { p.pause(); }
      @Override public void onSkipToNext() { p.next(); } @Override public void onSkipToPrevious() { p.prev(); }
      @Override public void onSeekTo(long ms) { p.engine.seek(ms); } @Override public void onStop() { p.pause(); }
    });
    ses.setActive(true); p.service = this; run();
  }
  @Override public int onStartCommand(Intent i, int f, int id) {
    String a = i == null ? null : i.getAction();
    if ("toggle".equals(a)) p.toggle(); else if ("next".equals(a)) p.next(); else if ("prev".equals(a)) p.prev();
    else if ("close".equals(a)) { p.pause(); stopSelf(); return START_NOT_STICKY; }
    run(); return START_NOT_STICKY;
  }
  @Override public void onTaskRemoved(Intent i) { if (!p.engine.playing) stopSelf(); }
  @Override public void onDestroy() { p.service = null; ses.release(); stopForeground(true); }
  private Notification.Action act(int icon, String label, String a) {
    PendingIntent pi = PendingIntent.getService(this, a.hashCode(), new Intent(this, PlayerService.class).setAction(a), PendingIntent.FLAG_UPDATE_CURRENT | 1 << 26);
    return new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, icon), label, pi).build();
  }
  /** Refreshes the session and the notification. Runs on the main thread. */
  @Override public void run() {
    final String id = p.engine.currentId(); Library.Track t = p.lib.get(id); boolean on = p.engine.playing;
    String title = t == null ? "Void" : t.title, artist = t == null ? "" : t.artist;
    if (id != null && !id.equals(artId)) {
      artId = id; art = null;
      new Thread() { public void run() {
        byte[] b = p.lib.art(id, 600); final Bitmap m = b == null ? null : BitmapFactory.decodeByteArray(b, 0, b.length);
        if (m != null) new Handler(Looper.getMainLooper()).post(new Runnable() { public void run() { if (id.equals(artId) && p.service != null) { art = m; PlayerService.this.run(); } } });
      } }.start();
    }
    long dur = p.engine.durationMs(); if (dur == 0 && t != null) dur = t.dur;
    MediaMetadata.Builder md = new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, title).putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
      .putString(MediaMetadata.METADATA_KEY_ALBUM, t == null ? "" : t.album).putLong(MediaMetadata.METADATA_KEY_DURATION, dur);
    if (art != null) md.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art); ses.setMetadata(md.build());
    ses.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SKIP_TO_NEXT
      | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_SEEK_TO | PlaybackState.ACTION_STOP)
      .setState(on ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, p.engine.positionMs(), on ? 1f : 0f).build());
    Notification.Builder b;
    try { b = Notification.Builder.class.getConstructor(Context.class, String.class).newInstance(this, "play"); } catch (Exception e) { b = new Notification.Builder(this); }
    b.setSmallIcon(R.drawable.ic_wave).setContentTitle(title).setContentText(artist).setLargeIcon(art).setOngoing(on).setShowWhen(false).setVisibility(Notification.VISIBILITY_PUBLIC)
      .setContentIntent(PendingIntent.getActivity(this, 1, new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), 1 << 26))
      .setDeleteIntent(PendingIntent.getService(this, 9, new Intent(this, PlayerService.class).setAction("close"), 1 << 26))
      .addAction(act(R.drawable.ic_prev, "Previous", "prev")).addAction(act(on ? R.drawable.ic_pause : R.drawable.ic_play, on ? "Pause" : "Play", "toggle"))
      .addAction(act(R.drawable.ic_next, "Next", "next")).addAction(act(R.drawable.ic_close, "Close", "close"))
      .setStyle(new Notification.MediaStyle().setMediaSession(ses.getSessionToken()).setShowActionsInCompactView(0, 1, 2));
    try { if (!fg) { startForeground(1, b.build()); fg = true; } else ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(1, b.build()); } catch (Exception e) { android.util.Log.e("Void", "notify", e); }
  }
}
