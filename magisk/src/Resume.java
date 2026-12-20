import android.os.*;
import java.io.*;
import java.util.*;
import java.lang.reflect.Method;
/** Resume an already-on, noninteractive, dedicated app display on reconnect only. */
final class Resume {
 final Rejoin budget=new Rejoin();long retryAt;
 static boolean named(Platform p,int group)throws Exception{
  Set<Integer> ids=new HashSet<>();
  for(int id:p.ids()){
   int g=p.group(id);if(g<0)return false;if(g!=group)continue;
   Policy.Target t=p.get(id);if(id<=0||!p.exact(t)||(!t.media()&&!"hypercar-map-amap".equals(t.name)))return false;
   ids.add(id);
  }
  java.lang.Process dump=new ProcessBuilder("/system/bin/dumpsys","-t","2","display").redirectErrorStream(true).start();
  try(BufferedReader r=new BufferedReader(new InputStreamReader(dump.getInputStream()))){
   boolean read=false;StringBuilder b=new StringBuilder();
   for(String line;(line=r.readLine())!=null;){String x=line.trim();
    if(x.equals("Group "+group+":"))read=true;
    if(!read)continue;
    if(b.length()>1500)return false;
    b.append(x).append('\n');if(x.startsWith("Flags:"))return Rejoin.matches(b.toString(),group,ids);
   }
   return false;
  }finally{dump.destroy();}
 }
 static boolean verify(Receiver r,Policy.Target home,Policy.Target t,int group)throws Exception{
  Platform p=r.p;
  if(home==null||t==null||group<=0||!p.exact(t)||!p.exact(home)||!home.home()||t.state!=2||p.group(home.id)!=0||p.group(t.id)!=group||!"false".equals(p.interactive(t.id)))return false;
  Guard.Task a=r.guard.top(t.id);if(!a.visible||a.taskId<0||!Lease.allowed(!t.media(),a.category)||!r.guard.top(home.id).home)return false;
  if((!t.media()&&!MapRecovery.unambiguous(r,t))||!p.attached(t)||!p.attached(home)||!named(p,group)||!"blocked".equals(p.input(t.id)))return false;
  Guard.Task after=r.guard.top(t.id);Policy.Target h=p.get(home.id),d=p.get(t.id);
  if(!a.category.equals(after.category)||!after.visible||a.taskId!=after.taskId||!r.guard.top(home.id).home)return false;
  return Rejoin.permit(t.id,group,p.group(0),p.get(0).state,p.interactive(0),p.interactive(t.id),p.phone().contains("keyguard=true"),home.same(h)&&h.home()&&p.group(home.id)==0,t.same(d)&&d.state==2&&p.exact(d),r.isolated(group)&&p.group(t.id)==group,true);
 }
 static Method api()throws Exception{return Class.forName("android.os.IPowerManager").getMethod("wakeUpWithDisplayId",long.class,int.class,String.class,String.class,int.class);}
 boolean attempt(Receiver r,Policy.Target home,Policy.Target t,int group)throws Exception{
  long now=SystemClock.elapsedRealtime();Platform p=r.p;
  if(!r.active()||Guard.path("no_resume").exists()||now<retryAt||!budget.ready(now,home.key)||!verify(r,home,t,group))return false;
  Method m=api();Object b=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"power");
  Object power=Class.forName("android.os.IPowerManager$Stub").getMethod("asInterface",IBinder.class).invoke(null,b);
  if(!r.active()||group<=0||t.id<=0||!home.same(p.get(home.id))||!t.same(p.get(t.id))||!r.isolated(group)||p.group(t.id)!=group||p.get(0).state!=1||!"false".equals(p.interactive(0))||!p.phone().contains("keyguard=true")||!"false".equals(p.interactive(t.id)))return false;
  budget.mark(now,home.key);
  m.invoke(power,SystemClock.uptimeMillis(),2,"HyperCarFix:virtual-rejoin","android",t.id);
  SystemClock.sleep(220);
  boolean safe=p.get(0).state==1&&"false".equals(p.interactive(0))&&p.phone().contains("keyguard=true");
  Guard.log("REJOIN home="+home.id+" id="+t.id+" group="+group+" pm="+p.interactive(t.id)+" input="+p.input(t.id)+" primary="+p.get(0).state+" pm0="+p.interactive(0)+p.phone());
  return safe&&r.good(home,t,group,true);
 }
}