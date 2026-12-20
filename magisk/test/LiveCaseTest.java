import java.io.*;
class LiveCaseTest{
 static int count,failed;static void ok(String msg,boolean v){count++;if(!v){failed++;System.out.println("FAIL "+msg);}}
 public static void main(String[]args)throws Exception{
  String a="virtual:com.android.shell,0,hypercar-map-amap,21",b="virtual:com.android.shell,0,hypercar-map-amap,26";
  String on="mUniqueId="+a+"\nmCurrentSurface=Surface(name=abc)\nmStopped=false\n",off="mUniqueId="+b+"\nmCurrentSurface=null\nmStopped=false\n";
  ok("visible map 23 + parked 28",Roster.pick(23,2,28,1)==23);ok("reverse",Roster.pick(28,1,23,2)==23);ok("two active",Roster.pick(23,2,28,2)<0);ok("unknown",Roster.pick(23,2,28,0)<0);ok("both off",Roster.pick(23,1,28,1)<0);ok("same id",Roster.pick(23,2,23,1)<0);ok("primary",Roster.pick(0,2,28,1)<0);
  ok("attached+idle",Roster.pair(on+off,a,b));ok("idle first",Roster.pair(off+on,a,b));ok("missing",!Roster.pair(on,a,b));ok("two attached",!Roster.pair(on+off.replace("null","Surface(name=test)"),a,b));ok("duplicate",!Roster.pair(on+off+off,a,b));ok("stopped",!Roster.pair(on.replace("false","true")+off,a,b));ok("incomplete",!Roster.pair(on+off.replace("mStopped=false",""),a,b));ok("wrong key",!Roster.pair(on+off,a,b+"x"));
  ok("aweme",Lease.allowed(false,"douyin"));ok("no other",!Lease.allowed(false,"other"));ok("map cannot host media",!Lease.allowed(true,"douyin"));
  Rejoin r=new Rejoin();String h="home55";r.mark(59310307,h);ok("do not repeat failed resume",!r.ready(59528000,h));r.confirm(h);ok("same home later loss",r.ready(59528001,h));r.mark(59528001,h);r.confirm(h);ok("no immediate repeat",!r.ready(59530000,h));ok("after cooldown",r.ready(59540001,h));r.mark(59540001,h);r.confirm(h);r.mark(59552001,h);r.confirm(h);ok("burst capped",!r.ready(59564001,h));ok("rolling budget",r.ready(59588001,h));
  Roster z=new Roster();ok("hold during handoff",z.bridge(59522144,true));ok("still loading",z.bridge(59527028,true));ok("expiry",!z.bridge(59528500,true));ok("no loop",!z.bridge(59530000,true));z.reset();ok("reject on session invalid",!z.bridge(59531000,false));ok("new valid",z.bridge(59532000,true));ok("clock",!z.bridge(59531999,true));
  if(failed>0)throw new AssertionError(failed+" failed");System.out.println("PASS "+count+" live regression checks");
 }
}