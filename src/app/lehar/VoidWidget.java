package app.lehar;
import android.app.PendingIntent; import android.appwidget.*; import android.content.*; import android.graphics.*; import android.media.AudioManager; import android.os.*; import android.view.KeyEvent; import android.widget.RemoteViews;
import java.io.*; import java.net.*; import java.util.*; import org.json.*;
/** Home screen widget. Talks to Void when it is open, and straight to Spotify when it is not. */
public class VoidWidget extends AppWidgetProvider {
  static volatile String title = "", artist = "", cover = ""; static volatile boolean playing, grey = true; private static String artFor = ""; private static volatile byte[] liveArt; private static Bitmap art;
  private static File file(Context c, String n) { return new File(c.getFilesDir(), n + ".json"); }
  private static String read(Context c, String n) { try { return new String(Library.bytes(new FileInputStream(file(c, n))), "UTF-8"); } catch (IOException e) { return ""; } }
  private static void write(Context c, String n, String v) { try { File t = new File(c.getFilesDir(), n + ".wtmp"); FileOutputStream o = new FileOutputStream(t); o.write(v.getBytes("UTF-8")); o.close(); t.renameTo(file(c, n)); } catch (IOException e) { } }
  static void set(Context c, String t, String a, String u, boolean p, boolean g) { title = t; artist = a; cover = u; playing = p; grey = g; try { write(c, "widget", new JSONObject().put("t", t).put("a", a).put("u", u).put("p", p).put("g", g).toString()); } catch (JSONException e) { } draw(c); }
  /** Called whenever Spotify or YouTube Music changes song, so the widget is right even while Void is closed. */
  static void live(final Context c, final String t, final String a, final byte[] pic, final String key, final boolean p) { new Thread() { public void run() { recall(c); liveArt = pic; set(c, t, a, pic == null ? "" : "live:" + key, p, grey); } }.start(); }
  private static void recall(Context c) { if (title.isEmpty()) try { JSONObject o = new JSONObject(read(c, "widget")); title = o.optString("t"); artist = o.optString("a"); cover = o.optString("u"); playing = o.optBoolean("p"); grey = o.optBoolean("g", true); } catch (JSONException e) { } }
  private static PendingIntent on(Context c, String a) { return PendingIntent.getBroadcast(c, a.hashCode(), new Intent(c, VoidWidget.class).setAction(a), PendingIntent.FLAG_UPDATE_CURRENT | 1 << 26); }
  static synchronized void draw(Context c) {
    AppWidgetManager m = AppWidgetManager.getInstance(c); int[] ids = m.getAppWidgetIds(new ComponentName(c, VoidWidget.class)); if (ids == null || ids.length == 0) return; recall(c);
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget); v.setTextViewText(R.id.w_title, title.isEmpty() ? "Void" : title); v.setTextViewText(R.id.w_artist, title.isEmpty() ? "Tap the dice to start" : artist);
    String key = cover + grey;
    if (!key.equals(artFor)) { art = null; byte[] b = null; boolean bg = Looper.myLooper() != Looper.getMainLooper();
      if (cover.startsWith("live:") && liveArt != null) b = Covers.fit(liveArt, 240, grey); else if (cover.startsWith("https:") && bg) b = Covers.get(c.getCacheDir(), cover, 240, grey);
      if (b != null && b.length > 0) { art = round(BitmapFactory.decodeByteArray(b, 0, b.length)); artFor = key; } }
    if (art != null) v.setImageViewBitmap(R.id.w_art, art); else v.setImageViewResource(R.id.w_art, R.mipmap.ic_launcher);
    v.setImageViewResource(R.id.w_play, playing ? R.drawable.ic_pause_b : R.drawable.ic_play_b); v.setContentDescription(R.id.w_play, playing ? "Pause" : "Play");
    v.setOnClickPendingIntent(R.id.w_prev, on(c, "prev")); v.setOnClickPendingIntent(R.id.w_play, on(c, "toggle")); v.setOnClickPendingIntent(R.id.w_next, on(c, "next")); v.setOnClickPendingIntent(R.id.w_dice, on(c, "dice"));
    PendingIntent open = PendingIntent.getActivity(c, 6, new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), 1 << 26); v.setOnClickPendingIntent(R.id.w_open, open); v.setOnClickPendingIntent(R.id.w_art, open);
    try { m.updateAppWidget(ids, v); } catch (Exception e) { }
  }
  static Bitmap round(Bitmap b) { if (b == null) return null; Bitmap o = Bitmap.createBitmap(b.getWidth(), b.getHeight(), Bitmap.Config.ARGB_8888); Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setShader(new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)); float r = b.getWidth() * .22f; new Canvas(o).drawRoundRect(new RectF(0, 0, b.getWidth(), b.getHeight()), r, r, p); return o; }
  @Override public void onUpdate(final Context c, AppWidgetManager m, int[] ids) { draw(c); final PendingResult r = goAsync(); new Thread() { public void run() { try { if (MediaWatch.me == null) now(c); draw(c); } finally { r.finish(); } } }.start(); }
  @Override public void onReceive(final Context c, Intent i) {
    final String a = String.valueOf(i.getAction()); if (!a.equals("toggle") && !a.equals("next") && !a.equals("prev") && !a.equals("dice")) { super.onReceive(c, i); return; }
    recall(c); if (a.equals("toggle")) { playing = !playing; draw(c); }
    if (MainActivity.shown) { Player.Ui u = PartyService.ui; if (u != null) { u.push("widget", "'" + a + "'"); return; } }   // Void is on screen: let it keep its own queue straight
    /* Otherwise act right here. Android freezes Void's screens in the background, so anything handed to them would never finish. */
    final PendingResult r = goAsync(); new Thread() { public void run() { try {
      boolean live = MediaWatch.me != null; Player p = Player.get(c);
      if (a.equals("dice")) dice(c);
      else if (p.engine.playing || (p.engine.currentId() != null && !live && !((AudioManager) c.getSystemService(Context.AUDIO_SERVICE)).isMusicActive() && read(c, "spotify").length() < 80)) { if (a.equals("next")) p.next(); else if (a.equals("prev")) p.prev(); else p.toggle(); }
      else if (!MediaWatch.press(null, a, 0)) { if (!web(c, a)) key(c, a.equals("next") ? KeyEvent.KEYCODE_MEDIA_NEXT : a.equals("prev") ? KeyEvent.KEYCODE_MEDIA_PREVIOUS : KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); }
      if (!live) { Thread.sleep(1500); now(c); } draw(c); } catch (Exception e) { android.util.Log.w("Void", "widget", e); } finally { r.finish(); } } }.start();
  }
  /** Presses the button through Spotify itself. */
  private static boolean web(Context c, String a) { try { String t = token(c); if (a.equals("toggle")) http("PUT", "https://api.spotify.com/v1/me/player/" + (playing ? "play" : "pause"), t, "application/json", ""); else http("POST", "https://api.spotify.com/v1/me/player/" + (a.equals("next") ? "next" : "previous"), t, "application/json", ""); return true; } catch (Exception e) { return false; } }
  private static void key(Context c, int k) { AudioManager m = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE); m.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, k)); m.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, k)); }
  // ---- Spotify without the app open
  private static String http(String method, String url, String auth, String type, String body) throws IOException {
    HttpURLConnection k = (HttpURLConnection) new URL(url).openConnection(); try { k.setRequestMethod(method); k.setConnectTimeout(3500); k.setReadTimeout(4000); if (auth != null) k.setRequestProperty("Authorization", "Bearer " + auth);
      if (body != null) { k.setDoOutput(true); k.setRequestProperty("Content-Type", type); k.getOutputStream().write(body.getBytes("UTF-8")); } int s = k.getResponseCode(); if (s >= 400) throw new IOException("Spotify " + s); InputStream in = s == 204 ? null : k.getInputStream(); return in == null ? "" : new String(Library.bytes(in), "UTF-8"); } finally { k.disconnect(); }
  }
  private static synchronized String token(Context c) throws Exception {
    JSONObject s = new JSONObject(read(c, "spotify")); if (s.optString("rt").isEmpty()) throw new IOException("Not connected"); if (System.currentTimeMillis() < s.optLong("exp")) return s.getString("at");
    JSONObject j = new JSONObject(http("POST", "https://accounts.spotify.com/api/token", null, "application/x-www-form-urlencoded", "grant_type=refresh_token&client_id=" + URLEncoder.encode(s.getString("cid"), "UTF-8") + "&refresh_token=" + URLEncoder.encode(s.getString("rt"), "UTF-8")));
    s.put("at", j.getString("access_token")).put("exp", System.currentTimeMillis() + (j.getLong("expires_in") - 60) * 1000); if (j.has("refresh_token")) s.put("rt", j.getString("refresh_token")); write(c, "spotify", s.toString()); return s.getString("at");
  }
  private static void now(Context c) { try { String r = http("GET", "https://api.spotify.com/v1/me/player", token(c), null, null); if (r.isEmpty()) { playing = false; return; } JSONObject j = new JSONObject(r), t = j.optJSONObject("item"); playing = j.optBoolean("is_playing"); if (t == null) return; title = t.getString("name");
      JSONArray a = t.optJSONArray("artists"); artist = a == null || a.length() == 0 ? "" : a.getJSONObject(0).getString("name"); JSONArray im = t.has("album") ? t.getJSONObject("album").optJSONArray("images") : null; cover = im == null || im.length() == 0 ? "" : im.getJSONObject(Math.min(1, im.length() - 1)).getString("url"); } catch (Exception e) { } }
  private static void dice(Context c) throws Exception {
    JSONObject all = new JSONObject(read(c, "spmeta")); List<String> ids = new ArrayList<String>(); for (Iterator<String> k = all.keys(); k.hasNext(); ) ids.add(k.next()); if (ids.isEmpty()) throw new IOException("No songs yet"); Collections.shuffle(ids); if (ids.size() > 100) ids = ids.subList(0, 100);
    String at = token(c), dev = null; JSONArray d = new JSONObject(http("GET", "https://api.spotify.com/v1/me/player/devices", at, null, null)).getJSONArray("devices"); for (int i = 0; i < d.length(); i++) if (d.getJSONObject(i).optString("type").equalsIgnoreCase("smartphone")) dev = d.getJSONObject(i).optString("id");
    if (dev == null || dev.isEmpty()) { title = "Open Spotify once"; artist = "Then roll the dice again"; cover = ""; draw(c); throw new IOException("Spotify is asleep"); }
    JSONArray u = new JSONArray(); for (String i : ids) u.put("spotify:track:" + i.substring(3)); http("PUT", "https://api.spotify.com/v1/me/player/play?device_id=" + dev, at, "application/json", new JSONObject().put("uris", u).toString());
    write(c, "spq", new JSONObject().put("q", new JSONArray(ids)).put("i", 0).put("auto", 1).put("w", System.currentTimeMillis()).toString()); JSONObject f = all.getJSONObject(ids.get(0)); title = f.optString("t"); artist = f.optString("a"); cover = f.optString("img"); playing = true; draw(c);
  }
}
