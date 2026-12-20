import android.os.*;
import android.hardware.display.DisplayManager;
import android.app.ActivityManager;
import java.io.*;
import java.util.*;
import java.lang.reflect.*;

final class Platform {
 final Class<?> api,info,atm;
 final Object dm,am;
 final Method read,request,list,taskList;
 Platform() throws Exception {
  api=Class.forName("android.hardware.display.DisplayManagerGlobal");
  dm=api.getMethod("getInstance").invoke(null);
  info=Class.forName("android.view.DisplayInfo");
  read=api.getMethod("getDisplayInfo",int.class);
  list=api.getMethod("getDisplayIds");
  request=api.getMethod("requestDisplayPower",int.class,int.class);
  atm=Class.forName("android.app.ActivityTaskManager");
  am=atm.getMethod("getInstance").invoke(null);
  taskList=atm.getMethod("getTasks",int.class,boolean.class,boolean.class,int.class);
 }
 int[] ids()throws Exception{return (int[])list.invoke(dm);}
 int group(int id){try{return info.getField("displayGroupId").getInt(read.invoke(dm,id));}catch(Exception e){return -1;}}
 private String flag(String service,String iface,String method){
  try{
   Object binder=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,service);
   Object manager=Class.forName(iface+"$Stub").getMethod("asInterface",IBinder.class).invoke(null,binder);
   return String.valueOf(Class.forName(iface).getMethod(method).invoke(manager));
  }catch(Exception e){return "unknown";}
 }
 String phone(){return " interactive="+flag("power","android.os.IPowerManager","isInteractive")+" keyguard="+flag("window","android.view.IWindowManager","isKeyguardLocked");}
 Policy.Target get(int id)throws Exception {
  Object d=read.invoke(dm,id);
  if(d==null || info.getField("displayId").getInt(d)!=id)return null;
  return new Policy.Target(id,(String)info.getField("name").get(d),info.getField("type").getInt(d),info.getField("ownerUid").getInt(d),(String)info.getField("ownerPackageName").get(d),info.getField("state").getInt(d),(String)info.getField("uniqueId").get(d));
 }
 @SuppressWarnings("unchecked")
 List<ActivityManager.RunningTaskInfo> tasks(int id)throws Exception {
  return (List<ActivityManager.RunningTaskInfo>)taskList.invoke(am,4,false,false,id);
 }
 boolean exact(Policy.Target t)throws Exception{
  if(t==null||!t.virtual())return false;
  Object raw=read.invoke(dm,t.id);if(raw==null||!t.key.equals(info.getField("uniqueId").get(raw)))return false;
  return Lease.identity(t.id,t.name,t.key,t.uid,t.owner,t.type,info.getField("flags").getInt(raw));
 }
 boolean attached(Policy.Target t)throws Exception {
  java.lang.Process p=new ProcessBuilder("/system/bin/dumpsys","-t","2","display").redirectErrorStream(true).start();
  try(BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream()))){return Policy.attached(in,t.key);}finally{p.destroy();}
 }
 void listen(DisplayManager.DisplayListener cb,Handler h)throws Exception {
  api.getMethod("registerDisplayListener",DisplayManager.DisplayListener.class,Handler.class,long.class,String.class).invoke(dm,cb,h,7L,"com.android.shell");
 }
 String size(Policy.Target t){
  try{Object d=read.invoke(dm,t.id);if(!t.key.equals(info.getField("uniqueId").get(d)))return "unknown";
   return info.getField("logicalWidth").getInt(d)+"x"+info.getField("logicalHeight").getInt(d);
  }catch(Exception e){return "unknown";}
 }
 String interactive(int id){
  try{Object b=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"power");
   Object m=Class.forName("android.os.IPowerManager$Stub").getMethod("asInterface",IBinder.class).invoke(null,b);
   return String.valueOf(Class.forName("android.os.IPowerManager").getMethod("isDisplayInteractive",int.class).invoke(m,id));
  }catch(Exception e){return "unknown";}
 }
 // Extract only diagnostic fields in memory. No input coordinates, app content or raw dumps logged.
 private String readDiag(String what){
  String[] args=what.equals("sf")?new String[]{"SurfaceFlinger","--displays"}:what.equals("input")?new String[]{"input"}:new String[]{"window","windows"};
  List<String> command=new ArrayList<>(Arrays.asList("/system/bin/dumpsys","-t","1"));Collections.addAll(command,args);
  java.lang.Process child=null;
  try{child=new ProcessBuilder(command).redirectErrorStream(true).start();
   try(BufferedReader in=new BufferedReader(new InputStreamReader(child.getInputStream()))){
    StringBuilder out=new StringBuilder();boolean live=false;
    for(String line;(line=in.readLine())!=null;){String x=line.trim();
     if(what.equals("input")){
      if(x.contains("last ANR"))break;
      if(x.startsWith("NonInteractiveDisplays:"))live=true;
      if(!live)continue;
      out.append(x).append('\n');if(x.equals("Configuration:")||x.endsWith("<none>"))break;
     }else if(what.equals("window")){
      if(x.startsWith("Window #")||x.startsWith("mDisplayId=")||x.startsWith("mHasSurface=")||x.contains("mDrawState="))out.append(x).append('\n');
     }else out.append(line).append('\n');
     if(out.length()>196608)return "";
    }
    return out.toString();
   }
  }catch(Exception ignored){return "";}finally{if(child!=null)child.destroy();}
 }
 String sf(Policy.Target t){return Policy.sf(readDiag("sf"),t);}
 String input(int id){return Policy.input(readDiag("input"),id);}
 String draw(int id,String category){
  if(!category.equals("youtube")&&!category.equals("ytmusic"))return "unknown";
  return Policy.draw(readDiag("window"),id,category.equals("youtube")?"com.google.android.youtube":"com.google.android.apps.youtube.music");
 }
 interface Live { boolean stillActive()throws Exception; }
 // The only OFF request is to reconcile DMS with an ALREADY DARK compositor.
 // Never turn a lit SurfaceFlinger display off. Restore only the same display instance.
 String realign(Policy.Target t,String size,Live live)throws Exception{
  if(!t.media()||t.state!=2||!live.stillActive()||!attached(t)||!sf(t).equals("Off"))return "skip_recheck";
  if(!live.stillActive()||!size.equals(size(t))||!phone().contains("keyguard=true")||!"false".equals(interactive(0))||get(0).state!=1)return "skip_changed";
  Policy.Target last=get(t.id);
  if(!t.same(last)||last.state!=2)return "skip_changed";
  boolean off=false,on=false;
  try{
   off=(Boolean)request.invoke(dm,t.id,1);
   if(off)SystemClock.sleep(40);
  }finally{
   if(t.same(get(t.id)))on=(Boolean)request.invoke(dm,t.id,2);
  }
  return "off="+off+" on="+on;
 }
}