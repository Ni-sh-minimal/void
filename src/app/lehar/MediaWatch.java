package app.lehar;
import android.content.*; import android.graphics.Bitmap; import android.media.MediaMetadata; import android.media.session.*; import android.os.*; import android.service.notification.NotificationListenerService; import java.io.*; import java.util.*; import org.json.*;
/** With the person's permission, sees what Spotify or YouTube Music is playing and presses their buttons. It never reads notifications. */
public class MediaWatch extends NotificationListenerService implements MediaSessionManager.OnActiveSessionsChangedListener {
  static final String YT = "com.google.android.apps.youtube.music", SP = "com.spotify.music"; static volatile MediaWatch me; static volatile byte[] art; static volatile String artKey = "";
  private final Handler h = new Handler(Looper.getMainLooper()); private MediaSessionManager m; private final Map<String, MediaController> on = new HashMap<String, MediaController>(); private final Map<String, MediaController.Callback> cb = new HashMap<String, MediaController.Callback>();
  private final Runnable end = new Runnable() { public void run() { push("ytend", "null"); } };
  static boolean allowed(Context c) { String s = android.provider.Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners"); return s != null && s.contains(c.getPackageName() + "/"); }
  private static void push(String f, String j) { Player.Ui u = PartyService.ui; if (u != null) u.push(f, j); }
  @Override public void onListenerConnected() {
    me = this; m = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE); ComponentName n = new ComponentName(this, MediaWatch.class);
    try { m.addOnActiveSessionsChangedListener(this, n); onActiveSessionsChanged(m.getActiveSessions(n)); } catch (Exception e) { android.util.Log.w("Void", "watch", e); } push("watching", "true");
  }
  @Override public void onDestroy() { me = null; h.removeCallbacksAndMessages(null); if (m != null) try { m.removeOnActiveSessionsChangedListener(this); } catch (Exception e) { } for (String p : new ArrayList<String>(on.keySet())) drop(p); super.onDestroy(); }
  private void drop(String p) { MediaController c = on.remove(p); MediaController.Callback b = cb.remove(p); if (c != null && b != null) c.unregisterCallback(b); }
  @Override public void onActiveSessionsChanged(List<MediaController> l) {
    Set<String> now = new HashSet<String>(); if (l != null) for (MediaController c : l) { final String p = c.getPackageName(); if (!p.equals(YT) && !p.equals(SP) || !now.add(p)) continue; MediaController old = on.get(p); if (old != null && old.getSessionToken().equals(c.getSessionToken())) continue; drop(p);
      MediaController.Callback b = new MediaController.Callback() { @Override public void onPlaybackStateChanged(PlaybackState s) { say(p); } @Override public void onMetadataChanged(MediaMetadata d) { say(p); } @Override public void onSessionDestroyed() { drop(p); } };
      on.put(p, c); cb.put(p, b); c.registerCallback(b, h); say(p); }
    for (String p : new ArrayList<String>(on.keySet())) if (!now.contains(p)) drop(p);
  }
  private static String str(MediaMetadata d, String a, String b) { CharSequence s = d.getText(a); if (s == null || s.length() == 0) s = d.getText(b); return s == null ? "" : s.toString(); }
  private void say(String p) {
    MediaController c = on.get(p); if (c == null) return; MediaMetadata d = c.getMetadata(); PlaybackState s = c.getPlaybackState(); if (d == null || s == null) return;
    String t = str(d, MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE), a = str(d, MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE); if (t.isEmpty()) return;
    boolean play = s.getState() == PlaybackState.STATE_PLAYING, busy = s.getState() == PlaybackState.STATE_BUFFERING; long dur = d.getLong(MediaMetadata.METADATA_KEY_DURATION), at = s.getPosition(); if (play) at += (long) ((SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime()) * s.getPlaybackSpeed());
    Bitmap b = d.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART); if (b == null) b = d.getBitmap(MediaMetadata.METADATA_KEY_ART); String k = p + t + a; if (b != null && !k.equals(artKey)) { ByteArrayOutputStream o = new ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 90, o); art = o.toByteArray(); artKey = k; } else if (b == null && !k.equals(artKey)) art = null;
    if (play || t.equals(VoidWidget.title)) VoidWidget.live(this, t, a, art, k, play);
    if (p.equals(YT)) { h.removeCallbacks(end); if (play && dur > 0) h.postDelayed(end, Math.max(0, dur - at - 700));
      try { push("ytstate", new JSONObject().put("t", t).put("a", a).put("al", str(d, MediaMetadata.METADATA_KEY_ALBUM, MediaMetadata.METADATA_KEY_ALBUM)).put("d", dur).put("ms", Math.max(0, at)).put("p", play || busy).put("art", art != null && k.equals(artKey) ? Integer.toHexString(k.hashCode()) : "").toString()); } catch (JSONException e) { } }
  }
  static void again() { final MediaWatch w = me; if (w != null) w.h.post(new Runnable() { public void run() { w.say(YT); } }); }
  /** The app that is playing, or the last one used. */
  private MediaController live(String want) { if (want != null) return on.get(want); for (MediaController c : on.values()) { PlaybackState s = c.getPlaybackState(); if (s != null && s.getState() == PlaybackState.STATE_PLAYING) return c; } return on.isEmpty() ? null : on.values().iterator().next(); }
  static boolean press(String app, String a, long ms) {
    MediaWatch w = me; if (w == null) return false; MediaController c = w.live(app); if (c == null) return false; MediaController.TransportControls t = c.getTransportControls(); PlaybackState s = c.getPlaybackState(); boolean play = s != null && s.getState() == PlaybackState.STATE_PLAYING;
    if (a.equals("toggle")) { if (play) t.pause(); else t.play(); } else if (a.equals("play")) t.play(); else if (a.equals("pause")) t.pause(); else if (a.equals("next")) t.skipToNext(); else if (a.equals("prev")) t.skipToPrevious(); else if (a.equals("seek")) t.seekTo(ms); else return false; return true;
  }
  /** Asks YouTube Music to find and play a song, the way a voice assistant does. */
  static boolean find(Context c, String title, String artist) {
    Bundle x = new Bundle(); x.putString("android.intent.extra.focus", "vnd.android.cursor.item/audio"); x.putString("android.intent.extra.title", title); x.putString("android.intent.extra.artist", artist); String q = (title + " " + artist).trim();
    MediaWatch w = me; MediaController k = w == null ? null : w.on.get(YT); if (k != null) { PlaybackState s = k.getPlaybackState(); if (s == null || (s.getActions() & PlaybackState.ACTION_PLAY_FROM_SEARCH) != 0) { k.getTransportControls().playFromSearch(q, x); return true; } }
    try { c.startActivity(new Intent("android.media.action.MEDIA_PLAY_FROM_SEARCH").setPackage(YT).putExtras(x).putExtra("query", q).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return true; } catch (Exception e) { return false; }
  }
}
