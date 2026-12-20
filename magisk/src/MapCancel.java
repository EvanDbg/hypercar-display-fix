import android.os.SystemClock;
import android.view.InputEvent;
import android.view.InputDevice;
import android.view.MotionEvent;
import java.io.*;
/** A single terminal CANCEL for a stuck virtual pointer. Never create a touch. */
final class MapCancel {
 final Orphan state=new Orphan();long next;
 static long read(int id)throws Exception{
  java.lang.Process d=new ProcessBuilder("/system/bin/dumpsys","-t","1","input").redirectErrorStream(true).start();
  StringBuilder s=new StringBuilder();boolean live=false,non=false;
  try(BufferedReader in=new BufferedReader(new InputStreamReader(d.getInputStream()))){
   for(String line;(line=in.readLine())!=null;){String x=line.trim();
    if(x.equals("Input Dispatcher State:"))live=true;
    if(!live)continue;
    if(x.contains("last ANR")||x.contains("TIMED OUT"))break;
    if(x.equals("NonInteractiveDisplays:"))non=true;
    if(non||x.startsWith("Input Dispatcher State:")||x.startsWith("TouchStatesByDisplay:")||x.startsWith("Filter verifier on display ")||x.startsWith("Touching pointer IDs by device:")||x.startsWith("Hovering pointer IDs by device:")||x.startsWith("Down times by device:")||x.startsWith("PendingEvent:")||x.startsWith("InboundQueue:")||x.startsWith("CommandQueue:"))s.append(x).append('\n');
    if(non&&x.equals("Configuration:"))break;
    if(s.length()>12288)return -1;
   }
  }finally{d.destroy();}
  return Orphan.down(s.toString(),id);
 }
 static boolean check(Receiver r,Policy.Target h,Policy.Target t,int group,int task,String size)throws Exception{
  Platform p=r.p;return !Guard.path("no_cancel").exists()&&MapRecovery.map(t)&&t.id>0&&p.exact(h)&&p.exact(t)&&r.guard.top(t.id).visible&&MapRecovery.stable(r,h,t,group,task,size)&&r.isolated(group);
 }
 boolean scan(Receiver r,Policy.Target h,Policy.Target t)throws Exception{
  long now=SystemClock.uptimeMillis();if(now<next||h==null||!MapRecovery.map(t)||!r.active()||Guard.path("no_map").exists()||Guard.path("no_cancel").exists())return false;
  next=now+3400;Platform p=r.p;int group=p.group(t.id);Guard.Task a=r.guard.top(t.id);String size=p.size(t);
  if(!a.visible||!"amap".equals(a.category)||!"true".equals(p.interactive(t.id))||!p.exact(t)||group<=0)return false;
  long down=read(t.id);
  if(!state.ready(h.key+":"+t.key+":"+a.taskId+":"+size,down,now))return false;
  if(!check(r,h,t,group,a.taskId,size)||!Resume.named(p,group)||!MapRecovery.unambiguous(r,t)||!p.attached(h)||!"On".equals(p.sf(t)))return false;
  String token=MapRecovery.surface(t);if(token==null)return false;
  Class<?> c=Class.forName("android.hardware.input.InputManagerGlobal");Object im=c.getMethod("getInstance").invoke(null);
  java.lang.reflect.Method send=c.getMethod("injectInputEvent",InputEvent.class,int.class,int.class);
  if(!token.equals(MapRecovery.surface(t))||!check(r,h,t,group,a.taskId,size)||read(t.id)!=down)return false;
  MotionEvent e=MotionEvent.obtain(down,SystemClock.uptimeMillis(),MotionEvent.ACTION_CANCEL,0f,0f,0);
  boolean ack;
  try{
   e.setSource(InputDevice.SOURCE_TOUCHSCREEN);InputEvent.class.getMethod("setDisplayId",int.class).invoke(e,t.id);
   if((Integer)InputEvent.class.getMethod("getDisplayId").invoke(e)!=t.id||e.getAction()!=MotionEvent.ACTION_CANCEL||!check(r,h,t,group,a.taskId,size)||read(t.id)!=down||!t.same(p.get(t.id))||p.group(t.id)!=group||!r.active()||Guard.path("no_cancel").exists())return false;
   state.mark(down,SystemClock.uptimeMillis());ack=(Boolean)send.invoke(im,e,1,-1);
  }finally{e.recycle();}
  SystemClock.sleep(120);long after=read(t.id);
  Guard.log("MAP_CANCEL id="+t.id+" ack="+ack+" staleStillObserved="+(after==down)+" primary="+p.get(0).state+" pm0="+p.interactive(0)+p.phone());return true;
 }
}