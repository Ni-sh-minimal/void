package app.lehar;
import android.graphics.*; import java.io.*; import java.net.*; import java.util.*;
/** Album covers from Spotify, shrunk to the size on screen, turned black and white once, and kept on the phone. */
final class Covers {
  static boolean allowed(String u) {
    try { URI x = new URI(u); String h = x.getHost(); return "https".equals(x.getScheme()) && h != null && (h.endsWith(".scdn.co") || h.endsWith(".spotifycdn.com") || h.equals("coverartarchive.org") || h.equals("archive.org") || h.endsWith(".archive.org")); } catch (Exception e) { return false; }
  }
  static byte[] fit(byte[] raw, int px, boolean grey) {
    BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeByteArray(raw, 0, raw.length, o); if (o.outWidth <= 0) return null;
    int s = 1; while (Math.min(o.outWidth, o.outHeight) / (s * 2) >= px) s *= 2; o.inJustDecodeBounds = false; o.inSampleSize = s;
    Bitmap b = BitmapFactory.decodeByteArray(raw, 0, raw.length, o); int side = Math.min(b.getWidth(), b.getHeight()), to = Math.min(side, px), x = (b.getWidth() - side) / 2, y = (b.getHeight() - side) / 2;
    Bitmap out = Bitmap.createBitmap(to, to, Bitmap.Config.ARGB_8888); Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
    if (grey) { ColorMatrix m = new ColorMatrix(); m.setSaturation(0); float c = 1.06f, t = 127.5f * (1 - c); m.postConcat(new ColorMatrix(new float[]{c, 0, 0, 0, t, 0, c, 0, 0, t, 0, 0, c, 0, t, 0, 0, 0, 1, 0})); p.setColorFilter(new ColorMatrixColorFilter(m)); }
    new Canvas(out).drawBitmap(b, new Rect(x, y, x + side, y + side), new Rect(0, 0, to, to), p);
    ByteArrayOutputStream bo = new ByteArrayOutputStream(); out.compress(Bitmap.CompressFormat.JPEG, 86, bo); return bo.toByteArray();
  }
  private static int count;
  private static void trim(File dir) {
    synchronized (Covers.class) { if (++count % 400 != 1) return; }
    File[] f = dir.listFiles(); if (f == null || f.length < 6000) return;
    Arrays.sort(f, new Comparator<File>() { public int compare(File a, File b) { return Long.compare(a.lastModified(), b.lastModified()); } }); for (int i = 0; i < f.length - 4500; i++) f[i].delete();
  }
  /** Keeps a finished cover on the phone. Never lets a storage problem cost us the picture. */
  static void store(File dir, File f, byte[] b) {
    try { dir.mkdirs(); File t = File.createTempFile("cover", ".tmp", dir); FileOutputStream o = new FileOutputStream(t); o.write(b); o.close(); if (!t.renameTo(f)) t.delete(); trim(dir); } catch (Exception e) { android.util.Log.w("Void", "cover store", e); }
  }
  static byte[] fetch(String url) throws IOException {
    String u = url;
    for (int hop = 0; hop < 5; hop++) {
      if (!allowed(u)) throw new IOException("Not an allowed picture address"); HttpURLConnection k = (HttpURLConnection) new URL(u).openConnection();
      try { k.setConnectTimeout(8000); k.setReadTimeout(12000); k.setInstanceFollowRedirects(false); int s = k.getResponseCode();
        if (s >= 300 && s < 400) { u = new URL(new URL(u), k.getHeaderField("Location")).toString().replaceFirst("^http:", "https:"); continue; } if (s != 200) throw new IOException("HTTP " + s); return Library.bytes(k.getInputStream()); } finally { k.disconnect(); }
    }
    throw new IOException("Too many redirects");
  }
  static byte[] get(File cache, String url, int px, boolean grey) {
    if (!allowed(url) || px < 16 || px > 1200) return new byte[0];
    File dir = new File(cache, "covers"), f = new File(dir, url.substring(url.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9]", "") + Integer.toHexString(url.hashCode()) + "_" + px + (grey ? "g" : "c"));
    try { if (f.length() > 0) return Library.bytes(new FileInputStream(f)); } catch (IOException e) { }
    try { byte[] b = fit(fetch(url), px, grey); if (b == null) return new byte[0]; store(dir, f, b); return b; } catch (Throwable e) { android.util.Log.w("Void", "cover " + url, e); return new byte[0]; }
  }
  /** Fetches on first read, so many covers can load side by side. */
  static final class Lazy extends InputStream {
    private final File c; private final String u; private final int px; private final boolean g; private ByteArrayInputStream in;
    Lazy(File c, String u, int px, boolean g) { this.c = c; this.u = u; this.px = px; this.g = g; }
    private synchronized ByteArrayInputStream in() { if (in == null) in = new ByteArrayInputStream(get(c, u, px, g)); return in; }
    @Override public int read() { return in().read(); }
    @Override public int read(byte[] b, int o, int n) { return in().read(b, o, n); }
    @Override public int available() { return in == null ? 0 : in.available(); }
  }
}
