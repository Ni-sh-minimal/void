package app.lehar;
import java.util.*;
class PQ { static String log=""; static void ck(boolean c,String m){System.out.println((c?"ok   ":"FAIL ")+m);}
 public static void main(String[] z) throws Exception { final Party[] p=new Party[1]; final String[] ppl={""};
  p[0]=new Party("K7Q2MP",new Party.Host(){ public byte[] page(String n){return new byte[0];} public void people(String n){ppl[0]=n;} public void ask(int id,String op,String d,String who,String uid){log+=op+"|"+d+"|"+who+"|"+uid+"\n";p[0].reply(id,"{\"ok\":true}");}});
  String A="aaaaaaaaaaaaaaaaaaaaaaaa",B="bbbbbbbbbbbbbbbbbbbbbbbb"; p[0].state="{\"p\":true}"; p[0].can.put("*","{\"add\":1}"); p[0].can.put(A,"{\"add\":1,\"play\":1}"); String at="127.0.0.1:"+p[0].start();
  ck(Party.call(at,"state","K7Q2MP","Asha",A,"").equals("200 {\"p\":true,\"can\":{\"add\":1,\"play\":1}}"),"each friend is told their own permissions"); ck(Party.call(at,"state","K7Q2MP","Meera",B,"").endsWith("\"can\":{\"add\":1}}"),"others get the default");
  ck(Party.call(at,"play","K7Q2MP","Asha",A,"sp:t1").startsWith("200")&&log.contains("play|sp:t1|Asha|"+A),"a press reaches the host with who sent it"); ck(Party.call(at,"pause","K7Q2MP","Asha",A,"0").startsWith("429"),"no rapid-fire presses"); Thread.sleep(400); ck(Party.call(at,"pause","K7Q2MP","Asha",A,"0").startsWith("200"),"next press fine");
  ck(Party.call(at,"kick","K7Q2MP","x",B,"").startsWith("404")&&Party.call(at,"play","AAAAAA","x",A,"").startsWith("403"),"only known buttons, only with the code");
  Party.call(at,"state","K7Q2MP","NoId","",""); Thread.sleep(1500); ck(ppl[0].contains(A+"\tAsha")&&ppl[0].contains("ip.127.0.0.1\tNoId"),"list of people");
  p[0].kick(A); ck(Party.call(at,"state","K7Q2MP","Asha",A,"").startsWith("410")&&Party.call(at,"state","K7Q2MP","New",B,"").startsWith("410"),"removed friends stay out, even with a new name"); System.exit(0); } }
