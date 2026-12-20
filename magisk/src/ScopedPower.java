import android.os.*;
import java.lang.reflect.Method;
// Only the eight-argument API with an explicit display. Never request a wake-up.
final class ScopedPower {
 private final Object service;private final Method acquire,release;private final Handler expiry;
 private IBinder token;private int current=-1;private Runnable alarm;
 ScopedPower(Handler timer)throws Exception{
  expiry=timer;Object binder=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"power");
  service=Class.forName("android.os.IPowerManager$Stub").getMethod("asInterface",IBinder.class).invoke(null,binder);
  Class<?> api=Class.forName("android.os.IPowerManager");
  acquire=api.getMethod("acquireWakeLock",IBinder.class,int.class,String.class,String.class,WorkSource.class,String.class,int.class,Class.forName("android.os.IWakeLockCallback"));
  release=api.getMethod("releaseWakeLock",IBinder.class,int.class);
 }
 synchronized boolean held(){return token!=null;}
 synchronized void drop()throws Exception{
  if(token==null)return;
  release.invoke(service,token,0);token=null;current=-1;
  if(alarm!=null)expiry.removeCallbacks(alarm);alarm=null;
 }
 synchronized void lease(Platform p,Policy.Target t,int group)throws Exception{
  if(t==null||!t.virtual()||t.uid!=0||t.id<=0||group<=0||p.group(0)!=0||!t.same(p.get(t.id))||p.group(t.id)!=group||!"true".equals(p.interactive(t.id)))throw new IllegalStateException("scope changed");
  for(int id:p.ids())if(id!=t.id&&p.group(id)==group){Policy.Target sibling=p.get(id);if(!p.exact(sibling)||!sibling.media()&&!"hypercar-map-amap".equals(sibling.name))throw new IllegalStateException("unexpected group member");}
  if(!t.same(p.get(t.id))||p.group(t.id)!=group||p.group(0)!=0)throw new IllegalStateException("identity changed");
  // Transfer without releasing the last group hold before the new one exists.
  if(token==null||current!=t.id){IBinder previous=token;IBinder own=new Binder();acquire.invoke(service,own,PowerManager.SCREEN_BRIGHT_WAKE_LOCK,"HyperCarFix:dedicated","android",null,null,t.id,null);token=own;current=t.id;
   if(previous!=null)try{release.invoke(service,previous,0);}catch(Exception failure){android.os.Process.killProcess(android.os.Process.myPid());throw failure;}
  }
  if(alarm!=null)expiry.removeCallbacks(alarm);
  alarm=new Runnable(){public void run(){synchronized(ScopedPower.this){if(this!=alarm)return;try{drop();Guard.log("LEASE_EXPIRED");}catch(Exception failure){android.os.Process.killProcess(android.os.Process.myPid());}}}};
  if(!expiry.postDelayed(alarm,18000))drop();
 }
}