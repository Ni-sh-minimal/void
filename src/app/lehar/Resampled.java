package app.lehar;
/** Windowed-sinc sample rate conversion, used only when two songs of different rates overlap. */
final class Resampled implements Source {
  private static final int TAPS = 32, PH = 512;
  private final Source s; private final int out; private final double step;
  private final float[][] k = new float[PH + 1][TAPS];
  private final float[] buf = new float[2 * 8192];
  private int have; private double pos; private boolean eof; private int tail;
  Resampled(Source s, int out) {
    this.s = s; this.out = out; step = (double) s.rate() / out;
    double fc = Math.min(1.0, 1.0 / step) * 0.96;
    for (int p = 0; p <= PH; p++) {
      double sum = 0;
      for (int t = 0; t < TAPS; t++) {
        double x = t - (TAPS / 2 - 1) - (double) p / PH;
        double w = 0.5 + 0.5 * Math.cos(Math.PI * Math.max(-1, Math.min(1, x / (TAPS / 2))));
        double v = Math.abs(x) < 1e-9 ? fc : Math.sin(Math.PI * fc * x) / (Math.PI * x);
        k[p][t] = (float) (v * w); sum += v * w;
      }
      for (int t = 0; t < TAPS; t++) k[p][t] /= sum;
    }
    reset();
  }
  private void reset() { java.util.Arrays.fill(buf, 0); have = TAPS / 2 - 1; pos = 0; eof = false; tail = TAPS / 2; }
  public int rate() { return out; }
  public long durationMs() { return s.durationMs(); }
  public int read(float[] o, int off, int frames) throws Exception {
    int n = 0;
    while (n < frames) {
      int i = (int) pos;
      if (i + TAPS > have) {
        int keep = have - i;
        if (keep > 0) System.arraycopy(buf, i * 2, buf, 0, keep * 2); else keep = 0;
        pos -= i; have = keep;
        if (!eof) {
          int want = buf.length / 2 - have, g = s.read(buf, have * 2, want);
          have += g; if (g < want) eof = true;
        } else if (tail > 0) {
          for (int j = 0; j < tail * 2; j++) buf[have * 2 + j] = 0;
          have += tail; tail = 0;
        } else break;
        continue;
      }
      double f = (pos - i) * PH; int p = (int) f; float a = (float) (f - p);
      float[] k0 = k[p], k1 = k[p + 1]; float l = 0, r = 0;
      for (int t = 0, b = i * 2; t < TAPS; t++, b += 2) {
        float c = k0[t] + (k1[t] - k0[t]) * a; l += c * buf[b]; r += c * buf[b + 1];
      }
      o[off + n * 2] = l; o[off + n * 2 + 1] = r; n++; pos += step;
    }
    return n;
  }
  public void seek(long ms) throws Exception { s.seek(ms); reset(); }
  public String info() { return s.info(); }
  public void close() { s.close(); }
}
