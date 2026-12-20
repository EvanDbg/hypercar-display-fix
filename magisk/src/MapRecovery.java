import android.os.SystemClock;
import java.io.*;
/** Only reconcile an already dark, attached HyperCar AMap car surface. */
final class MapRecovery {
 final MapRule rule=new MapRule();
 static boolean map(Policy.Target t){return t!=null&&t.virtual()&&"hypercar-map-amap".equals(t.name);}
 static boolean unambiguous(Receiver r,Policy.Target t)throws Exception{
  Platform p=r.p;Policy.Target other=null;int group=p.group(t.id);
  if(!map(t)||!p.exact(t)||group<=0||t.state!=2||!t.same(p.get(t.id)))return false;
  for(int id:p.ids())if(id>0&&id!=t.id){Policy.Target d=p.get(id);if(d==null)return false;
   if(map(d)){if(other!=null)return false;other=d;}
  }
  if(other==null)return true;
  if(!p.exact(other)||p.group(other.id)!=group||Roster.pick(t.id,t.state,other.id,other.state)!=t.id||!p.tasks(other.id).isEmpty())return false;
  java.lang.Process dump=new ProcessBuilder("/system/bin/dumpsys","-t","2","display").redirectErrorStream(true).start();
  StringBuilder records=new StringBuilder();
  try(BufferedReader in=new BufferedReader(new InputStreamReader(dump.getInputStream()))){
   for(String line;(line=in.readLine())!=null;){String s=line.trim();
    if(s.startsWith("mUniqueId=")||s.startsWith("mCurrentSurface=")||s.startsWith("mStopped="))records.append(s).append('\n');
    if(records.length()>32768)return false;
   }
   if(dump.waitFor()!=0||!Roster.pair(records.toString(),t.key,other.key))return false;
  }finally{dump.destroy();}
  Policy.Target idle=p.get(other.id),target=p.get(t.id);
  return other.same(idle)&&idle.state==1&&p.tasks(other.id).isEmpty()&&p.group(other.id)==group&&t.same(target)&&target.state==2&&p.group(t.id)==group;
 }
 static String surface(Policy.Target t)throws Exception{
  java.lang.Process dump=new ProcessBuilder("/system/bin/dumpsys","-t","1","display").redirectErrorStream(true).start();
  try(BufferedReader r=new BufferedReader(new InputStreamReader(dump.getInputStream()))){
   boolean match=false;String token=null;
   for(String line;(line=r.readLine())!=null;){String s=line.trim();
    if(s.startsWith("mUniqueId=")){match=s.equals("mUniqueId="+t.key);token=null;}
    if(match&&s.startsWith("mCurrentSurface=Surface("))token=s;
    if(match&&s.startsWith("mStopped="))return s.equals("mStopped=false")?token:null;
   }
   return null;
  }finally{dump.destroy();}
 }
 static boolean stable(Receiver r,Policy.Target h,Policy.Target t,int group,int task,String size)throws Exception{
  Platform p=r.p;Policy.Target home=p.get(h.id),current=p.get(t.id);Guard.Task now=r.guard.top(t.id);
  return r.active()&&!Guard.path("no_map").exists()&&SystemClock.elapsedRealtime()-r.since<7200000L&&h.same(home)&&home.home()&&p.group(h.id)==0&&r.guard.top(h.id).home&&t.same(current)&&map(current)&&current.state==2&&now.taskId==task&&task>=0&&"amap".equals(now.category)&&group>0&&p.group(t.id)==group&&p.group(0)==0&&size.equals(p.size(t))&&"true".equals(p.interactive(t.id))&&p.get(0).state==1&&"false".equals(p.interactive(0))&&p.phone().contains("keyguard=true");
 }
 void scan(Receiver r,Policy.Target h,Policy.Target t)throws Exception{
  if(h==null||!map(t)||!r.active()||Guard.path("no_map").exists())return;
  Platform p=r.p;int group=p.group(t.id);String size=p.size(t);long now=SystemClock.elapsedRealtime();
  if(size.matches("[1-9][0-9]*x[1-9][0-9]*"))rule.destination(h.key+":"+t.key+":"+size);
  if(!rule.due(h.key+":"+t.key+":"+size+":"+t.state+":"+p.interactive(t.id),now)||group<=0||t.state!=2||!size.matches("[1-9][0-9]*x[1-9][0-9]*")||!p.exact(h)||!p.exact(t))return;
  Guard.Task a=r.guard.top(t.id);int task=a.taskId;
  if(!stable(r,h,t,group,task,size))return;
  String first=p.sf(t);if(!"Off".equals(first))return;
  long start=SystemClock.elapsedRealtime();String token=surface(t);if(token==null||!unambiguous(r,t)||!p.attached(h)||!Resume.named(p,group))return;
  SystemClock.sleep(Math.max(0L,170-(SystemClock.elapsedRealtime()-start)));
  if(!stable(r,h,t,group,task,size)||!token.equals(surface(t)))return;
  String second=p.sf(t);
  if(!MapRule.allow(t.id,group,t.state,first,second,a.category,SystemClock.elapsedRealtime()-start,r.active(),h.same(p.get(h.id))&&r.guard.top(h.id).home,p.exact(t)&&map(t),task==r.guard.top(t.id).taskId,r.isolated(group),p.attached(h),p.phone().contains("keyguard=true"),"true".equals(p.interactive(t.id)),p.get(0).state==1&&"false".equals(p.interactive(0)),size.equals(p.size(t))))return;
  if(!unambiguous(r,t)||!stable(r,h,t,group,task,size)||!token.equals(surface(t))||!"Off".equals(p.sf(t))||!stable(r,h,t,group,task,size))return;
  if(!rule.take(SystemClock.elapsedRealtime(),rule.epoch()+":"+token)){
   Guard.log("MAP_LIMIT home="+h.id+" id="+t.id+" size="+size);return;
  }
  boolean off=false,on=false;
  try{off=(Boolean)p.request.invoke(p.dm,t.id,1);if(off)SystemClock.sleep(40);}
  finally{if(t.same(p.get(t.id))&&p.group(t.id)==group&&p.group(0)==0)on=(Boolean)p.request.invoke(p.dm,t.id,2);}
  SystemClock.sleep(125);
  Guard.log("MAP_REBIND home="+h.id+" id="+t.id+" group="+group+" size="+size+" before=Off off="+off+" on="+on+" after="+p.sf(t)+" ms="+(SystemClock.elapsedRealtime()-start)+" primary="+p.get(0).state+" pm0="+p.interactive(0)+p.phone());
 }
}