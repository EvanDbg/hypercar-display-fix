import java.io.*;
class PolicyTest {
 static int n;
 static void ok(boolean b,String what){n++;if(!b)throw new AssertionError(what);}
 static Policy.Target target(int id,String name,int type,int uid,String owner,int state,String key){return new Policy.Target(id,name,type,uid,owner,state,key);}
 public static void main(String[] a)throws Exception{
  String name="hypercar-media-card", owner="com.android.shell", key="virtual:com.android.shell,0,hypercar-media-card,1";
  Policy.Target t=target(179,name,5,0,owner,1,key);
  ok(t.media(),"matching root virtual media display");
  for(Policy.Target bad:new Policy.Target[]{target(0,name,5,0,owner,1,key),target(-1,name,5,0,owner,1,key),target(179,name,1,0,owner,1,key),target(179,name,2,0,owner,1,key),target(179,name,5,10123,owner,1,key),target(179,name,5,0,"fake",1,key),target(179,"hypercar-map-amap",5,0,owner,1,key),target(179,"hypercar-d1",5,0,owner,1,key),target(179,name+"2",5,0,owner,1,key),target(179,name,5,0,owner,1,"local:abc")}) ok(!bad.media(),"wrong display: "+bad.name);
  ok(t.allow(1,true,true,true,true),"screen off");ok(t.allow(3,true,true,true,true),"doze");
  for(int state:new int[]{0,2,5})ok(!t.allow(state,true,true,true,true),"physical not off");
  for(int state:new int[]{0,2,3,4})ok(!target(179,name,5,0,owner,state,key).allow(1,true,true,true,true),"target not off");
  ok(!t.allow(1,false,true,true,true),"no home");ok(!t.allow(1,true,false,true,true),"no media task");ok(!t.allow(1,true,true,false,true),"no surface");ok(!t.allow(1,true,true,true,false),"session gone");
  ok(t.same(t)&&!t.same(null)&&!t.same(target(179,name,5,0,owner,1,key+"x"))&&!t.same(target(180,name,5,0,owner,1,key)),"identity");
  Policy.Budget b=new Policy.Budget();ok(b.take(1000)&&!b.take(1100)&&b.take(2500)&&b.take(6000)&&!b.take(14000),"bounded");ok(b.take(75000),"cooldown");
  String surface="    mUniqueId="+key+"\n    mCurrentSurface=Surface(name=unknown mNativeObject=12)/@0x123\n    mStopped=false\n";
  ok(Policy.attached(new BufferedReader(new StringReader(surface)),key),"attached");
  for(String s:new String[]{"",surface.replace("=Surface(name=unknown mNativeObject=12)/@0x123","=null"),surface.replace("false","true"),surface.replace(key,key+"x"),surface.replace("mCurrentSurface=","mUniqueId=local:other\nmCurrentSurface="),surface.replace("mStopped=false","")})ok(!Policy.attached(new BufferedReader(new StringReader(s)),key),"deny detached or uncertain");
  String live="NonInteractiveDisplays:\n    0\n    198\n  Configuration:\nNonInteractiveDisplays: <none>\n";
  ok(Policy.input(live,198).equals("blocked"),"live input block wins over old ANR");
  ok(Policy.input(live,19).equals("not_listed"),"exact nonmatching display");
  ok(Policy.input("NonInteractiveDisplays: <none>\n",197).equals("not_listed"),"empty");
  for(String s:new String[]{"","NonInteractiveDisplays:\n  197\n","NonInteractiveDisplays:\n stuff\nConfiguration:","Last ANR State:\n"+live})ok(Policy.input(s,197).equals("unknown"),"uncertain input");
  String win="  Window #1 Window{a u0 com.google.android.youtube/.Main}:\n    mDisplayId=198 taskId=29\n    mHasSurface=true isReadyForDisplay()=true\n    Surface: shown=true mDrawState=HAS_DRAWN\n";
  ok(Policy.draw(win,198,"com.google.android.youtube").equals("drawn"),"drawn");
  ok(Policy.draw(win.replace("HAS_DRAWN","DRAW_PENDING"),198,"com.google.android.youtube").equals("pending"),"pending");
  for(String s:new String[]{"",win.replace("198","1981"),win.replace("youtube/","youtube.fake/"),win.replace("taskId=29","taskId=29\n  Window #2 Window{b u0 com.other/.Main}:")})ok(Policy.draw(s,198,"com.google.android.youtube").equals("unknown"),"other window");
  Policy.Trace t1=new Policy.Trace();ok(t1.sample("same",1000),"first");ok(!t1.sample("same",1800),"throttle");ok(t1.sample("same",3200),"settle");ok(!t1.sample("same",10000),"no constant dumps");ok(t1.sample("resize",10500),"resize");ok(!t1.sample("power",10600),"rate limit");ok(t1.sample("power",11700),"power change");
  String sf="Display 123\n    name=\"Common Panel\"\n    powerMode=Off\n\nVirtual Display 113\n    name=\"hypercar-media-card\"\n    powerMode=Off\n    isGpu=true\n    uniqueId="+key+"\n\n";
  Policy.Target on=target(179,name,5,0,owner,2,key);
  ok(Policy.sf(sf,on).equals("Off"),"independent compositor OFF");
  ok(Policy.sf(sf.replace("Mode=Off","Mode=On"),on).equals("On"),"compositor on");
  for(String bad:new String[]{sf+sf,sf.replace("Virtual Display 113","Display 113"),sf.replace("powerMode=Off","powerMode=Doze"),sf.replace(key,key+"2"),sf.replace("hypercar-media-card\"","hypercar-d1\""),sf.replace("isGpu=true","\nVirtual Display 200"),sf.replace("    powerMode=Off\n    isGpu=true",""),sf.replace("isGpu=true","powerMode=On"),""})ok(Policy.sf(bad,on).equals("unknown"),"ambiguous/foreign SF record");
  ok(Policy.rebind(on,1,"youtube",true,true,true,true,"Off","Off"),"confirmed split");
  for(int k=0;k<10;k++)ok(!Policy.rebind(k==0?t:k==1?target(0,name,5,0,owner,2,key):on,k==2?2:1,k==3?"other":"youtube",k!=4,k!=5,k!=6,k!=7,k==8?"On":"Off",k==9?"unknown":"Off"),"recheck "+k);
  Policy.Handoff h=new Policy.Handoff();
  ok(!h.changed("1731x990"),"only establish baseline");ok(!h.changed("unknown"),"unavailable size");
  ok(h.changed("480x835")&&h.pending(),"card change");
  ok(!h.confirm("On",1000)&&!h.confirm("Off",1800)&&!h.confirm("Off",2000),"not stable yet");
  ok(h.confirm("Off",4000),"confirmed dark");h.spend(4000);ok(!h.pending()&&!h.confirm("Off",7000),"once per change");
  ok(h.changed("1731x990")&&!h.confirm("Off",7500)&&!h.confirm("Off",8200),"cooldown");
  ok(!h.changed("1731x990")&&!h.pending(),"never delayed replay");
  ok(h.changed("480x835")&&!h.confirm("Off",20000)&&!h.confirm("unknown",22500)&&!h.confirm("Off",24000)&&h.confirm("Off",26500),"recheck after unknown");
  h.spend(26500);ok(h.changed("1731x990")&&!h.confirm("Off",40000)&&!h.confirm("Off",43000),"lifetime cap");
  System.out.println("PASS "+n+" checks");
 }
}