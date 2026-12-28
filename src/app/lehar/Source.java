package app.lehar;
/** A stream of stereo float audio. */
interface Source {
  int rate();
  long durationMs();
  /** Fills up to frames stereo frames. Returns fewer than asked only at the end. */
  int read(float[] out, int off, int frames) throws Exception;
  void seek(long ms) throws Exception;
  String info();
  void close();
}
