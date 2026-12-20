import java.io.*;
final class Policy {
 static final class Target {
  final int id,type,uid,state; final String name,owner,key;
  Target(int id,String name,int type,int uid,String owner,int state,String key){this.id=id;this.type=type;this.uid=uid;this.state=state;this.name=name;this.owner=owner;this.key=key;}
  boolean virtual(){return id>0 && type==5 && (uid==0||uid==2000) && ("com.android.shell".equals(owner)||"android".equals(owner)) && key!=null && key.startsWith("virtual:");}
  boolean media(){return virtual() && "hypercar-media-card".equals(name);}
  boolean home(){return virtual() && "hypercar-d1".equals(name) && state==2;}
  boolean allow(int primary,boolean home,boolean task,boolean surface,boolean session){
   return media() && state==1 && (primary==1||primary==3||primary==4) && home && task && surface && session;
  }
  boolean same(Target b){return b!=null && virtual() && b.virtual() && id==b.id && name.equals(b.name) && uid==b.uid && owner.equals(b.owner) && key.equals(b.key);}
 }
 static final class Budget {
  long start=-1, last; int used;
  boolean take(long now){
   if(start<0 || now-start>=60000){start=now;used=0;}
   if(used>=3 || (used>0 && now-last<1000))return false;
   used++; last=now; return true;
  }
 }
 static boolean attached(BufferedReader in,String key)throws IOException{
  boolean match=false, surface=false;
  for(String s;(s=in.readLine())!=null;){
   s=s.trim();
   if(s.startsWith("mUniqueId=")){match=s.equals("mUniqueId="+key);surface=false;}
   if(match && s.startsWith("mCurrentSurface="))surface=s.startsWith("mCurrentSurface=Surface(");
   if(match && s.startsWith("mStopped="))return surface && s.equals("mStopped=false");
  }
  return false;
 }
 static String input(String s,int id){
  boolean list=false,seen=false;
  for(String line:s.split("\n")){
   String x=line.trim();
   if(x.toLowerCase(java.util.Locale.ROOT).contains("last anr"))break;
   if(!list){
    if(x.equals("NonInteractiveDisplays: <none>"))return "not_listed";
    list=x.equals("NonInteractiveDisplays:");
   }else{
    if(x.equals("Configuration:"))return seen?"blocked":"not_listed";
    if(!x.matches("[0-9]+"))break;
    if(x.equals(Integer.toString(id)))seen=true;
   }
  }
  return "unknown";
 }
 static String draw(String s,int id,String pkg){
  boolean inWindow=false,display=false,ready=false,pending=false;
  for(String line:s.split("\n")){
   String x=line.trim();
   if(x.startsWith("Window #")){
    inWindow=x.contains(" u0 "+pkg+"/");display=false;ready=false;
   }else if(inWindow){
    if(x.startsWith("mDisplayId="))display=x.startsWith("mDisplayId="+id+" ");
    if(!display)continue;
    if(x.startsWith("mHasSurface="))ready=x.contains("mHasSurface=true")&&x.contains("isReadyForDisplay()=true");
    if(x.contains("mDrawState=")){
     if(ready&&x.contains("mDrawState=HAS_DRAWN"))return "drawn";
     pending=true;
    }
   }
  }
  return pending?"pending":"unknown";
 }
 static final class Trace {
  String key; long last; boolean follow;
  boolean sample(String next,long now){
   if(key!=null&&now-last<1000)return false;
   if(!next.equals(key)){key=next;last=now;follow=true;return true;}
   if(!follow||now-last<2000)return false;
   follow=false;last=now;return true;
  }
 }
 // Parse only complete, unambiguous virtual display records. Never accept a physical
 // display's powerMode or a stale record just because the name is the same.
 static String sf(String text, Target t){
  if(t==null||!t.virtual())return "unknown";
  String result="unknown";int hits=0;
  for(String block:text.split("(?m)(?=^[^ \\t\\r\\n])")){
   String[] lines=block.split("\n");
   if(lines.length==0||!lines[0].matches("Virtual Display [0-9]+"))continue;
   int names=0,keys=0,powers=0;boolean name=false,key=false;String power="unknown";
   for(String raw:lines){String x=raw.trim();
    if(x.startsWith("name=")){names++;name=x.equals("name=\""+t.name+"\"");}
    if(x.startsWith("uniqueId=")){keys++;key=x.equals("uniqueId="+t.key);}
    if(x.startsWith("powerMode=")){powers++;power=x.substring(10);}
   }
   if(key){hits++;if(name&&names==1&&keys==1&&powers==1&&("Off".equals(power)||"On".equals(power)))result=power;}
  }
  return hits==1?result:"unknown";
 }
 static boolean rebind(Target t,int primary,String category,boolean visible,boolean attached,boolean home,boolean active,String first,String second){
  return t!=null && t.media() && t.state==2 && primary==1 && ("youtube".equals(category)||"ytmusic".equals(category))
    && visible && attached && home && active && "Off".equals(first) && "Off".equals(second);
 }
 static final class Handoff {
  String last; boolean armed; long first=-1,spent=-1;int count;
  boolean changed(String size){
   if(size==null||!size.matches("[1-9][0-9]*x[1-9][0-9]*")||size.equals(last))return false;
   boolean event=last!=null; last=size;armed=event;first=-1;return event;
  }
  boolean pending(){return armed;}
  void cancel(){armed=false;first=-1;}
  boolean confirm(String sf,long now){
   if(!armed||count>=2||(spent>=0&&now-spent<8000)){cancel();return false;}
   if(!"Off".equals(sf)){first=-1;return false;}
   if(first<0||now-first>5500){first=now;return false;}
   return now-first>=600;
  }
  void spend(long now){cancel();spent=now;count++;}
 }

}
