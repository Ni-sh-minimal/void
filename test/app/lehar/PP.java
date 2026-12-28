package app.lehar;
import java.io.*; import java.nio.file.*;
class PP { public static void main(String[] z) throws Exception { final Party[] p=new Party[1];
  p[0]=new Party("K7Q2MP",new Party.Host(){ public byte[] page(String n) throws IOException { return Files.readAllBytes(Paths.get("assets/"+n)); }
    public void people(String n){ System.out.println("people "+n.replace("\n",",")); }
    public void ask(int id,String op,String d,String who,String uid){ System.out.println("ask "+op+" "+d+" "+who+" "+uid); if(op.equals("search")) p[0].reply(id,"[{\"id\":\"sp:t1\",\"t\":\"Raat <b>Song</b>\",\"a\":\"Asha\",\"img\":\"\"}]"); else p[0].reply(id,"{\"ok\":true}"); } });
  p[0].state="{\"now\":{\"t\":\"Now Song\",\"a\":\"Asha\",\"img\":\"\"},\"p\":true,\"ms\":60000,\"d\":200000,\"up\":[{\"t\":\"Next one\",\"a\":\"Band\",\"img\":\"\",\"by\":\"Meera\"}]}";
  p[0].can.put("*","{\"add\":1}"); int port=p[0].start(); System.out.println("port "+port); System.out.println("find "+Party.find("K7Q2MP",4000)+" wrong "+Party.find("AAAAAA",2500)); System.out.println("call "+Party.call("127.0.0.1:"+port,"state","K7Q2MP","Me","","").substring(0,30)); System.out.println("callbad "+Party.call("127.0.0.1:"+port,"state","AAAAAA","Me","","")+"| outside "+Party.call("8.8.8.8:80","state","K7Q2MP","Me","","")); System.out.println("ready"); System.out.flush(); Thread.sleep(40000); System.exit(0); } }
