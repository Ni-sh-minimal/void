package app.lehar;
import android.content.*; import android.database.Cursor; import android.graphics.*; import android.media.MediaMetadataRetriever; import android.net.Uri; import android.provider.MediaStore;
import java.io.*; import java.util.*; import org.json.*;
final class Library {
  static final class Track { String id, title, artist, album, albumId, mime; long dur, added; int no; }
  private final Context c; private volatile Map<String, Track> all = new LinkedHashMap<String, Track>();
  Library(Context c) { this.c = c; }
  static Uri uri(String id) { return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, Long.parseLong(id)); }
  Track get(String id) { return id == null ? null : all.get(id); }
  private static String clean(String s, String d) { return s == null || s.trim().isEmpty() || s.equals("<unknown>") ? d : s; }
  String scan() {
    Map<String, Track> m = new LinkedHashMap<String, Track>(); JSONArray out = new JSONArray(); Cursor q = null;
    try {
      q = c.getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        new String[]{"_id", "title", "artist", "album", "album_id", "duration", "date_added", "track", "mime_type"}, "is_music!=0", null, "title COLLATE NOCASE");
      while (q != null && q.moveToNext()) {
        Track t = new Track(); t.id = q.getString(0); t.title = clean(q.getString(1), "Untitled"); t.artist = clean(q.getString(2), "Unknown artist");
        t.album = clean(q.getString(3), "Unknown album"); t.albumId = q.getString(4); t.dur = q.getLong(5); t.added = q.getLong(6); t.no = q.getInt(7); t.mime = clean(q.getString(8), "");
        if (t.dur > 0 && t.dur < 30000) continue;   // ringtones and voice clips
        m.put(t.id, t);
        out.put(new JSONObject().put("id", t.id).put("t", t.title).put("a", t.artist).put("al", t.album).put("aid", t.albumId).put("d", t.dur).put("add", t.added).put("no", t.no).put("m", t.mime));
      }
    } catch (Exception e) { android.util.Log.e("Void", "scan", e); } finally { if (q != null) q.close(); }
    all = m; return out.toString();
  }
  /** Album art as a small JPEG, cached on disk. Null when the song has none. */
  byte[] art(String id, int px) {
    Track t = get(id); if (t == null) return null;
    File dir = new File(c.getCacheDir(), "art"), f = new File(dir, id + "_" + px); dir.mkdirs();
    try { if (f.exists()) return f.length() == 0 ? null : bytes(new FileInputStream(f)); } catch (Exception e) { }
    byte[] raw = null;
    MediaMetadataRetriever r = new MediaMetadataRetriever();
    try { r.setDataSource(c, uri(id)); raw = r.getEmbeddedPicture(); } catch (Exception e) { } finally { try { r.release(); } catch (Exception e) { } }
    if (raw == null) try { raw = bytes(c.getContentResolver().openInputStream(Uri.parse("content://media/external/audio/albumart/" + t.albumId))); } catch (Exception e) { }
    byte[] out = null;
    if (raw != null) try {
      BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
      int s = 1; while (Math.min(o.outWidth, o.outHeight) / (s * 2) >= px) s *= 2; o.inJustDecodeBounds = false; o.inSampleSize = s;
      Bitmap b = BitmapFactory.decodeByteArray(raw, 0, raw.length, o); int side = Math.min(b.getWidth(), b.getHeight()), to = Math.min(side, px);
      Matrix m = new Matrix(); m.setScale((float) to / side, (float) to / side);
      b = Bitmap.createBitmap(b, (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side, m, true);
      ByteArrayOutputStream bo = new ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 88, bo); out = bo.toByteArray();
    } catch (Throwable e) { }
    try { FileOutputStream w = new FileOutputStream(f); if (out != null) w.write(out); w.close(); } catch (Exception e) { }
    return out;
  }
  static byte[] bytes(InputStream in) throws IOException {
    try { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); return o.toByteArray(); } finally { in.close(); }
  }
}
