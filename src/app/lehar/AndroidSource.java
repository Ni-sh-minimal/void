package app.lehar;
import android.content.Context; import android.media.*; import android.net.Uri; import java.nio.*;
/** Decodes any audio file the phone supports to stereo float, keeping 24-bit detail where the decoder allows. */
final class AndroidSource implements Source {
  private final MediaExtractor ex = new MediaExtractor(); private MediaCodec dec;
  private int rate, ch, enc = 2; private long durUs; private final String mime; private boolean inEos, outEos;
  private float[] left = new float[0]; private int lo, ln; private long skipToUs = -1;
  private final MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
  AndroidSource(Context c, Uri u) throws Exception {
    String m = null;
    try {
      ex.setDataSource(c, u, null); MediaFormat f = null;
      for (int i = 0; i < ex.getTrackCount(); i++) {
        MediaFormat t = ex.getTrackFormat(i); String s = t.getString(MediaFormat.KEY_MIME);
        if (s != null && s.startsWith("audio/")) { f = t; m = s; ex.selectTrack(i); break; }
      }
      if (f == null) throw new Exception("No audio in this file");
      rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); ch = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
      durUs = f.containsKey(MediaFormat.KEY_DURATION) ? f.getLong(MediaFormat.KEY_DURATION) : 0;
      if (m.equals("audio/flac") || m.equals("audio/alac")) f.setInteger("pcm-encoding", 4);
      dec = MediaCodec.createDecoderByType(m);
      dec.configure(f, null, null, 0); dec.start();
      fill(); // learn the real output format before the mixer asks for it
    } catch (Exception e) { close(); throw e; }
    mime = m;
  }
  public int rate() { return rate; }
  public long durationMs() { return durUs / 1000; }
  public String info() { return mime + "|" + rate; }
  private static int opt(MediaFormat f, String k, int d) { try { return f.containsKey(k) ? f.getInteger(k) : d; } catch (Exception e) { return d; } }
  /** Decodes until some audio is waiting. Returns false at the end. */
  private boolean fill() throws Exception {
    int idle = 0;
    while (ln == 0) {
      if (outEos) return false;
      if (!inEos) {
        int i = dec.dequeueInputBuffer(2000);
        if (i >= 0) {
          int n = ex.readSampleData(dec.getInputBuffer(i), 0);
          if (n < 0) { dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inEos = true; }
          else { dec.queueInputBuffer(i, 0, n, ex.getSampleTime(), 0); ex.advance(); }
        }
      }
      int o = dec.dequeueOutputBuffer(bi, 5000);
      if (o >= 0) {
        idle = 0;
        if (bi.size > 0) { ByteBuffer b = dec.getOutputBuffer(o); b.position(bi.offset); b.limit(bi.offset + bi.size); convert(b.order(ByteOrder.nativeOrder())); }
        dec.releaseOutputBuffer(o, false);
        if ((bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outEos = true;
        if (skipToUs >= 0 && ln > 0) {
          long d = (skipToUs - bi.presentationTimeUs) * rate / 1000000;
          if (d >= ln) ln = 0; else { if (d > 0) { lo += d; ln -= d; } skipToUs = -1; }
        }
      } else if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
        MediaFormat f = dec.getOutputFormat(); rate = opt(f, MediaFormat.KEY_SAMPLE_RATE, rate); ch = opt(f, MediaFormat.KEY_CHANNEL_COUNT, ch); enc = opt(f, "pcm-encoding", 2);
      } else if (++idle > 600) throw new Exception("The decoder stopped responding");
    }
    return true;
  }
  private static float smp(ByteBuffer b, int p, int enc) {
    switch (enc) {
      case 4: return b.getFloat(p);
      case 3: return ((b.get(p) & 255) - 128) / 128f;
      case 21: return ((b.get(p) & 255) | (b.get(p + 1) & 255) << 8 | b.get(p + 2) << 16) / 8388608f;
      case 22: return b.getInt(p) / 2147483648f;
      default: return b.getShort(p) / 32768f;
    }
  }
  private void convert(ByteBuffer b) {
    int bs = enc == 4 || enc == 22 ? 4 : enc == 21 ? 3 : enc == 3 ? 1 : 2, fr = bs * ch, n = b.remaining() / fr, p = b.position();
    if (left.length < n * 2) left = new float[n * 2];
    for (int i = 0; i < n; i++, p += fr) {
      float l = smp(b, p, enc), r = ch > 1 ? smp(b, p + bs, enc) : l;
      if (ch >= 6) { float c = smp(b, p + 2 * bs, enc) * .7f; l = (l + c + smp(b, p + 4 * bs, enc) * .7f) * .45f; r = (r + c + smp(b, p + 5 * bs, enc) * .7f) * .45f; }
      left[2 * i] = l; left[2 * i + 1] = r;
    }
    lo = 0; ln = n;
  }
  public int read(float[] o, int off, int frames) throws Exception {
    int n = 0;
    while (n < frames) {
      if (ln == 0 && !fill()) break;
      int g = Math.min(ln, frames - n); System.arraycopy(left, lo * 2, o, (off / 2 + n) * 2, g * 2); lo += g; ln -= g; n += g;
    }
    return n;
  }
  public void seek(long ms) throws Exception {
    ex.seekTo(ms * 1000, MediaExtractor.SEEK_TO_PREVIOUS_SYNC); dec.flush(); inEos = outEos = false; ln = 0; skipToUs = ms * 1000;
  }
  public void close() { try { if (dec != null) dec.release(); } catch (Exception e) { } try { ex.release(); } catch (Exception e) { } }
}
