package app.lehar;
/** Live 8D: the left and right channels orbit the head with time, level and tone cues, plus a small room. */
final class Spatial {
  volatile boolean on; volatile float seconds = 10f, depth = 0.7f; volatile float angle;
  private float wet; private double th; private int rate;
  private static final int M = 1023;
  private final float[] dl = new float[M + 1], dr = new float[M + 1]; private int w;
  private final float[] lp = new float[4], cg = new float[4], cd = new float[4], cc = new float[4];
  private float[][] comb = new float[8][]; private final int[] ci = new int[8]; private final float[] cf = new float[8];
  private float[][] ap = new float[4][]; private final int[] ai = new int[4];
  void setRate(int r) {
    if (r == rate) return; rate = r; float q = r / 44100f;
    int[] c = {1116, 1277, 1422, 1557, 1139, 1300, 1445, 1580}, a = {556, 341, 579, 364};
    for (int i = 0; i < 8; i++) { comb[i] = new float[(int) (c[i] * q)]; ci[i] = 0; cf[i] = 0; }
    for (int i = 0; i < 4; i++) { ap[i] = new float[(int) (a[i] * q)]; ai[i] = 0; }
  }
  boolean active() { return on || wet > 0; }
  private static float tap(float[] d, int w, float del) {
    int i = (int) del; float f = del - i; return d[(w - i) & M] * (1 - f) + d[(w - i - 1) & M] * f;
  }
  void process(float[] b, int n) {
    if (!active()) return;                       // untouched when off
    float target = on ? 1 : 0, ws = 1f / (rate * 0.35f), dep = depth;
    float[] g = new float[4], d = new float[4], c = new float[4];
    for (int i0 = 0; i0 < n; i0 += 32) {
      int m = Math.min(32, n - i0);
      th += 2 * Math.PI * m / (rate * (double) seconds); if (th > 2 * Math.PI) th -= 2 * Math.PI;
      for (int s = 0; s < 2; s++) {
        double a = th + (s == 0 ? -0.45 : 0.45); float x = (float) Math.sin(a), z = (float) Math.cos(a);
        for (int e = 0; e < 2; e++) {
          float side = e == 0 ? -x : x;          // +1 when the source faces this ear
          int k = s * 2 + e;
          g[k] = (0.62f + 0.42f * dep * side) * (1 - 0.14f * dep * (1 - z) / 2);
          d[k] = 1 + (1 - side) * 0.5f * 0.00066f * rate;
          float cut = 18000 * (float) Math.pow(0.12, dep * Math.max(0, -side)) * (z < 0 ? 1 + 0.5f * dep * z : 1);
          c[k] = 1 - (float) Math.exp(-2 * Math.PI * cut / rate);
        }
      }
      for (int j = 0; j < m; j++) {
        int i = (i0 + j) * 2; float l = b[i], r = b[i + 1];
        w = (w + 1) & M; dl[w] = l; dr[w] = r; float ol = 0, or = 0;
        for (int k = 0; k < 4; k++) {
          cg[k] += (g[k] - cg[k]) * 0.004f; cd[k] += (d[k] - cd[k]) * 0.004f; cc[k] += (c[k] - cc[k]) * 0.004f;
          float v = tap(k < 2 ? dl : dr, w, cd[k]); lp[k] += (v - lp[k]) * cc[k];
          if ((k & 1) == 0) ol += lp[k] * cg[k]; else or += lp[k] * cg[k];
        }
        float in = (l + r) * 0.012f, rl = 0, rr = 0;
        for (int q = 0; q < 8; q++) {
          float[] cb = comb[q]; float y = cb[ci[q]]; cf[q] = y * 0.7f + cf[q] * 0.3f; cb[ci[q]] = in + cf[q] * 0.8f;
          if (++ci[q] >= cb.length) ci[q] = 0; if (q < 4) rl += y; else rr += y;
        }
        for (int q = 0; q < 4; q++) {
          float[] x = ap[q]; float y = x[ai[q]], v = q < 2 ? rl : rr; x[ai[q]] = v + y * 0.5f; v = y - v;
          if (++ai[q] >= x.length) ai[q] = 0; if (q < 2) rl = v; else rr = v;
        }
        ol += rl * (0.5f + dep); or += rr * (0.5f + dep);
        if (wet < target) wet = Math.min(1, wet + ws); else if (wet > target) wet = Math.max(0, wet - ws);
        b[i] = l + (ol - l) * wet; b[i + 1] = r + (or - r) * wet;
      }
    }
    angle = (float) th;
  }
}
