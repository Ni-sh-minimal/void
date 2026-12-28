package app.lehar;
interface Output {
  boolean open(int rate);
  void write(float[] b, int frames);
  void pause();
  void resume();
  void flush();
  /** Frames written but not yet heard. */
  long pending();
  void close();
}
