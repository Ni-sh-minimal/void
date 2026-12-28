package app.lehar;
import java.util.*; import java.io.*; import java.nio.*;
class T {
  static class Tone implements Source { int r; double f; long n,p,lead,trail; float amp;
    Tone(int r,double f,double sec,double lead,double trail){this.r=r;this.f=f;n=(long)(sec*r);this.lead=(long)(lead*r);this.trail=(long)(trail*r);}
    float v(long i){ return i<lead||i>=n-trail?0:(float)(.4*Math.sin(2*Math.PI*f*i/r)); }
    public int rate(){return r;} public long durationMs(){return n*1000/r;}
    public int read(float[] o,int off,int k){int g=(int)Math.min(k,n-p);for(int i=0;i<g;i++)o[off+2*i]=o[off+2*i+1]=v(p+i);p+=g;return g;}
    public void seek(long ms){p=ms*r/1000;} public String info(){return "t";} public void close(){} }
  static class Cap implements Output { ByteArrayOutputStream bo; List<Float> x=new ArrayList<>(); int r, opens;
    public boolean open(int q){ if(q!=r){r=q;opens++;} return q<=96000;} public synchronized void write(float[] b,int n){for(int i=0;i<2*n;i++)x.add(b[i]);}
    public void pause(){} public void resume(){} public void flush(){} public long pending(){return 0;} public void close(){} }
  static void ck(boolean c,String m){System.out.println((c?"ok   ":"FAIL ")+m); if(!c) bad++;} static int bad;
  static class Run { Cap c=new Cap(); Engine e; List<String> log=Collections.synchronizedList(new ArrayList<>());
    Run(Map<String,Tone> m){ e=new Engine(id->{Tone t=m.get(id); if(t==null)throw new Exception("missing"); return new Tone(t.r,t.f,t.n/(double)t.r,t.lead/(double)t.r,t.trail/(double)t.r);},c,
      new Engine.Listener(){public void changed(){} public void played(String i,long h,long d){log.add(i+":"+h);} public void failed(String i,String w){log.add("fail "+i);}}); }
    void go(String... ids) throws Exception { Thread t=new Thread(e); t.start(); e.load(Arrays.asList(ids),0,0,true); Thread.sleep(150); long t0=System.currentTimeMillis(); while(e.playing&&System.currentTimeMillis()-t0<40000)Thread.sleep(10); Thread.sleep(50); e.shutdown(); t.join(); } }
  static double maxStep(List<Float> x){double m=0;for(int i=2;i<x.size();i++)m=Math.max(m,Math.abs(x.get(i)-x.get(i-2)));return m;}
  static double pk(List<Float> x){double m=0;for(float f:x)m=Math.max(m,Math.abs(f));return m;}
  public static void main(String[] z) throws Exception {
    Map<String,Tone> m=new HashMap<>(); m.put("a",new Tone(44100,220,60,0,5)); m.put("b",new Tone(44100,330,60,3,0)); m.put("c",new Tone(48000,440,30,0,0));
    m.put("d",new Tone(192000,440,20,0,0));
    Run r=new Run(m); r.e.mixSec=0; r.go("a","b"); ck(r.c.x.size()==2*120*44100,"mix off: every frame, gapless "+r.c.x.size()/88200.);
    boolean same=true; Tone A=m.get("a"),B=m.get("b"); for(long i=2000;i<120L*44100&&same;i++){float w=i<A.n?A.v(i):B.v(i-A.n); same=r.c.x.get((int)(2*i))==w;} ck(same,"mix off: bit-exact output");
    ck(r.log.toString().equals("[a:60000, b:60000]"),"plays logged "+r.log);
    r=new Run(m); r.go("a","b"); double s=r.c.x.size()/88200.; ck(Math.abs(s-(55+57-8))<.5,"smart mix trims silence and overlaps: "+s+" s "+r.log); ck(maxStep(r.c.x)<.06&&pk(r.c.x)<1,"no clicks in mix, step "+maxStep(r.c.x)+" peak "+pk(r.c.x));
    r=new Run(m); r.go("a","c"); s=r.c.x.size()/88200.; ck(r.c.opens==1&&Math.abs(s-77)<.5&&maxStep(r.c.x)<.06,"different sample rates mix: "+s);
    r=new Run(m); r.e.mixSec=0; r.go("a","c"); ck(r.c.opens==2&&r.c.r==48000,"mix off: output follows each song's rate");
    r=new Run(m); r.go("d"); ck(Math.abs(r.c.x.size()/96000.-20)<.1,"192 kHz falls back to 48 kHz");
    r=new Run(m); r.go("a","zz","c"); ck(r.log.contains("fail zz")&&r.log.toString().contains("c:"),"broken file skipped "+r.log);
    r=new Run(m); r.go("zz"); ck(!r.e.playing,"only broken file stops");
    // resampler purity
    Resampled q=new Resampled(new Tone(44100,1000,4,0,0),48000); float[] o=new float[2*192000]; int g=q.read(o,0,192000); double er=0; for(int i=4000;i<180000;i++)er=Math.max(er,Math.abs(o[2*i]-.4*Math.sin(2*Math.PI*1000*i/48000.))); ck(g>191900&&er<1e-3,"resampler error "+er+" frames "+g);
    // 8D
    Random rn=new Random(1); Spatial sp=new Spatial(); sp.setRate(44100); float[] bl=new float[2048]; float[] cp; for(int i=0;i<2048;i++)bl[i]=rn.nextFloat()-.5f; cp=bl.clone(); sp.process(bl,1024); ck(Arrays.equals(cp,bl),"8D off leaves sound untouched");
    sp.on=true; sp.seconds=8; double lo=99,hi=-99,peak=0; long t0=System.nanoTime(); double el=0,erg=0; int cnt=0; DataOutputStream w=null;
    for(int k=0;k<44100*16/1024;k++){for(int i=0;i<1024;i++){float v=(rn.nextFloat()-.5f)*.8f;bl[2*i]=bl[2*i+1]=v;} sp.process(bl,1024); for(int i=0;i<1024;i++){el+=bl[2*i]*bl[2*i];erg+=bl[2*i+1]*bl[2*i+1];peak=Math.max(peak,Math.abs(bl[2*i]));} if(++cnt==20){double db=10*Math.log10(erg/el); if(k>60){lo=Math.min(lo,db);hi=Math.max(hi,db);} el=erg=0;cnt=0;}}
    double sec=(System.nanoTime()-t0)/1e9; ck(hi>5&&lo<-5&&Math.abs(hi+lo)<2,"8D swings left/right "+lo+" to "+hi+" dB, peak "+peak+", CPU "+100*sec/16+"%");
    // seek + skip
    r=new Run(m); Thread t=new Thread(r.e); r.e.load(Arrays.asList("a","b","c"),0,0,false); t.start(); Thread.sleep(50); ck(!r.e.playing&&r.e.index()==0,"restores paused"); r.e.jump(2); r.e.prev(); Thread.sleep(5); r.e.pause(); Thread.sleep(80); ck(r.e.index()>=1,"jump and previous "+r.e.index()); r.e.shutdown(); t.join();
    System.out.println(bad==0?"ALL PASS":"FAILURES "+bad); System.exit(bad);
  } }
