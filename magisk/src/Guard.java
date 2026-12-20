import android.app.ActivityManager;
import android.content.ComponentName;
import android.hardware.display.DisplayManager;
import android.os.*;
import java.io.*;
import java.nio.channels.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** HyperCar Display Fix. Scoped group lease only. Only terminal CANCEL on an orphaned AMap stream; no unlocking or app launches. */
public final class Guard implements DisplayManager.DisplayListener {
    static final File root = new File(System.getProperty("user.dir", "."));
    static final String HOME="io.github.hypercar.carui.CarHomeActivity";
    static final String HC="io.github.hypercar";
    static final String VERSION="2.0.0-beta6";
    static final class Record {
        final Policy.Target first;
        final Policy.Budget limit=new Policy.Budget();
        String last="";
        Policy.Trace trace=new Policy.Trace();
        final Policy.Handoff handoff=new Policy.Handoff();
        long nextCheck,resizeAt;
        int calls;
        Record(Policy.Target first){this.first=first;}
        void state(String value){
            if(!last.equals(value)){log("media="+first.id+" "+value);last=value;}
        }
    }
    final Map<Integer,Record> tracked=new HashMap<>();
    Receiver receiver;final MapRecovery maps=new MapRecovery();final MapCancel cancel=new MapCancel();
    final Platform p;
    final Object monitor=new Object();
    boolean dirty;
    int lastHome=-1,lastPrimary=-1, failures, requests;
    long heartbeat;
    Guard() throws Exception {p=new Platform();}
    static File path(String name){return new File(root,name);}
    static boolean enabled(){return path("module.prop").isFile()&&!path("disable").exists()&&!path("remove").exists()&&!path("stop").exists();}
    static void log(String msg){
        try {
            File f=path("events.log");
            if(f.length()>512*1024){
                File old=path("events.log.1");
                if(!f.renameTo(old))return;
            }
            SimpleDateFormat df=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS",Locale.ROOT);
            df.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
            try(PrintWriter w=new PrintWriter(new FileOutputStream(f,true))){w.println(df.format(new Date())+" mono="+SystemClock.elapsedRealtime()+" "+msg);}
        } catch(IOException ignored){}
    }
    static String error(Throwable e){while(e.getCause()!=null&&e.getCause()!=e)e=e.getCause();return e.getClass().getSimpleName();}
    public void onDisplayAdded(int id){signal();}
    public void onDisplayRemoved(int id){signal();}
    public void onDisplayChanged(int id){signal();}
    void signal(){synchronized(monitor){dirty=true;monitor.notifyAll();}}
    static final class Task {
        final boolean home,app,visible;
        final String category;
        final int taskId;
        Task(boolean h,boolean a,boolean v,String c){this(h,a,v,c,-1);}
        Task(boolean h,boolean a,boolean v,String c,int id){taskId=id;home=h;app=a;visible=v;category=c;}
    }
    Task top(int id) throws Exception {
        for(ActivityManager.RunningTaskInfo task:p.tasks(id)){
            if(task.getClass().getField("displayId").getInt(task)!=id || !task.isRunning || task.topActivity==null)continue;
            ComponentName c=task.topActivity;
            String pkg=c.getPackageName();
            boolean h=HC.equals(pkg)&&HOME.equals(c.getClassName());
            boolean app=!pkg.equals(HC)&&!pkg.equals("android")&&!pkg.startsWith("com.android.systemui")&&!pkg.contains("permissioncontroller")&&!pkg.equals("com.android.settings")&&!pkg.equals("com.android.shell");
            String tag=h?"home":!app?"restricted":pkg.equals("com.google.android.youtube")?"youtube":pkg.equals("com.google.android.apps.youtube.music")?"ytmusic":pkg.equals("com.ss.android.ugc.aweme")?"douyin":pkg.equals("com.tencent.qqmusic")?"qqmusic":pkg.equals("com.autonavi.minimap")&&"com.autonavi.map.activity.UcarMapActivity".equals(c.getClassName())?"amap":"other";
            return new Task(h,app,task.isVisible(),tag,task.taskId);
        }
        return new Task(false,false,false,"none");
    }
    boolean sameSession(Policy.Target home,Policy.Target media,Task before)throws Exception {
        if(home==null||!enabled()||path("diagnostics_only").exists()||Build.VERSION.SDK_INT!=37)return false;
        if(!"cheetah".equals(Build.DEVICE)||home.uid!=0||media.uid!=0||!"com.android.shell".equals(media.owner)||!home.owner.equals(media.owner))return false;
        Policy.Target h=p.get(home.id);
        if(!home.same(h)||!h.home()||!top(home.id).home||!media.same(p.get(media.id)))return false;
        Task now=top(media.id);
        return now.visible&&now.app&&before.category.equals(now.category)&&now.taskId==before.taskId&&now.taskId>=0;
    }
    void observe(Policy.Target home,Policy.Target m,int primary,Record r,Task a,String size,long now)throws Exception {
        if(!r.trace.sample(size+":"+m.state+":"+primary+":"+a.category+":"+a.visible+":"+a.taskId,now))return;
        String sf=p.sf(m);String interactive=p.interactive(m.id);
        String input=p.input(m.id);String draw=p.draw(m.id,a.category);
        if(!m.same(p.get(m.id))||!size.equals(p.size(m)))return;
        log("DETAIL media="+m.id+" size="+size+" dms="+m.state+" sf="+sf+" group="+p.group(m.id)+" displayInteractive="+interactive+" input="+input+" window="+draw+" primary="+primary+" app="+a.category+" visible="+a.visible+p.phone());
        if(!r.handoff.pending())return;
        if(primary!=1||home==null||now-r.resizeAt>6500){r.handoff.cancel();return;}
        if(!r.handoff.confirm(sf,now))return;
        if(r.calls>=12||!sameSession(home,m,a)||!p.attached(m)){r.handoff.cancel();return;}
        String second=p.sf(m);
        if(!Policy.rebind(m,primary,a.category,a.visible,true,true,enabled(),sf,second)||!r.limit.take(SystemClock.elapsedRealtime())){r.handoff.cancel();return;}
        r.handoff.spend(now);r.calls++;requests++;
        log("REPAIR_CHECK media="+m.id+" size="+size+" dms=2 sf=Off confirmed=true app="+a.category);
        String result=p.realign(m,size,()->sameSession(home,m,a)&&SystemClock.elapsedRealtime()-r.resizeAt<8500);
        SystemClock.sleep(350);
        Policy.Target after=p.get(m.id);
        log("REPAIR_RESULT media="+m.id+" "+result+" dms="+(m.same(after)?after.state:-1)+" sf="+p.sf(m)+" input="+p.input(m.id)+" primary="+p.get(0).state+p.phone());
        r.trace=new Policy.Trace();
    }
    void consider(Policy.Target home,Policy.Target media,int primary,Record r)throws Exception {
        if(path("diagnostics_only").exists())return;
        long now=SystemClock.elapsedRealtime();
        if(now<r.nextCheck)return;
        r.nextCheck=now+900;
        Task a=top(media.id);
        String status="state="+media.state+" primary="+primary+" task="+a.category+" visible="+a.visible;
        String size=p.size(media);
        if(r.handoff.changed(size)){
            r.resizeAt=now;
            log("RESIZE media="+media.id+" size="+size+" primary="+primary+" dms="+media.state);
        }
        if(media.state!=1){
            r.state(status+" observe");
            if(media.state==2)observe(home,media,primary,r,a,size,now);
            return;
        }
        r.handoff.cancel();
        if(home==null||home.uid!=media.uid||!home.owner.equals(media.owner)){r.state(status+" skip=no_active_home");return;}
        if(!a.app){r.state(status+" skip=no_app");return;}
        if(primary!=1&&primary!=3&&primary!=4){r.state(status+" skip=phone_active");return;}
        if(!top(home.id).home){r.state(status+" skip=no_home_task");return;}
        if(r.calls>=12){r.state(status+" skip=display_limit");return;}
        if(r.limit.used>=3 && now-r.limit.start<60000){r.state(status+" skip=budget");return;}
        if(!p.attached(media)){r.state(status+" skip=no_surface");r.nextCheck=now+3500;return;}
        String phone=p.phone();
        // Recheck both displays and tasks after the bounded dumpsys call. Uncertain identity -> no operation.
        boolean tasks=top(home.id).home && top(media.id).app;
        Policy.Target h=p.get(home.id),main=p.get(0),m=p.get(media.id);
        if(!home.same(h)||!media.same(m)||main==null||!m.allow(main.state,h.home(),tasks,true,enabled())){
            r.state(status+" skip=changed");return;
        }
        if(!r.limit.take(SystemClock.elapsedRealtime()))return;
        requests++;r.calls++;r.last="";
        boolean accepted;
        try{accepted=(Boolean)p.request.invoke(p.dm,m.id,2);}
        catch(Exception e){log("REQUEST_ERROR media="+m.id+" type="+error(e)+" attempt="+r.limit.used+phone);return;}
        log("REQUEST media="+m.id+" home="+h.id+" "+status+" surface=attached attempt="+r.limit.used+phone);
        SystemClock.sleep(250);
        Policy.Target after=p.get(m.id);
        Task post=media.same(after)?top(m.id):new Task(false,false,false,"gone");
        log("RESULT media="+m.id+" accepted="+accepted+" state="+(media.same(after)?after.state:-1)+" primary="+p.get(0).state+" task="+post.category+" visible="+post.visible+p.phone());
    }
    long scan()throws Exception {
        Policy.Target home=null;
        List<Policy.Target> media=new ArrayList<>();
        int homes=0,mapCount=0;Policy.Target map=null;
        for(int id:p.ids()){
            if(id<=0)continue;
            Policy.Target d=p.get(id);if(d==null)continue;
            if(d.home()){home=d;homes++;}
            if(d.media())media.add(d);
            if(MapRecovery.map(d)&&d.state==2){map=d;mapCount++;}
        }
        if(homes!=1)home=null;
        int active=home==null?0:home.id;
        int primary=(active>0||!media.isEmpty())?p.get(0).state:-1;
        if(active!=lastHome || primary!=lastPrimary){
            log(active==0&&media.isEmpty()?"IDLE no active projection":"SESSION home="+active+" primary="+primary+" mediaCount="+media.size()+p.phone());
            lastHome=active;lastPrimary=primary;
        }
        if(receiver!=null)receiver.scan(home);
        if(receiver!=null&&mapCount==1&&primary==1){try{maps.scan(receiver,home,map);}catch(Exception failure){log("MAP_ERROR type="+error(failure));}}
        if(receiver!=null&&mapCount==1&&primary==1&&home!=null&&receiver.power.held()){
            try{cancel.scan(receiver,home,map);}catch(Exception failure){log("MAP_CANCEL_ERROR type="+error(failure));}
        }
        Set<Integer> removed=new HashSet<>(tracked.keySet());
        for(Policy.Target d:media){
            removed.remove(d.id);
            Record r=tracked.get(d.id);
            if(r==null || !r.first.same(d)){
                r=new Record(d);tracked.put(d.id,r);
                log("FOUND media="+d.id+" state="+d.state+" group="+p.group(d.id)+" home="+active+" homeGroup="+(active==0?-1:p.group(active))+" primary="+primary);
            }
            consider(home,d,primary,r);
        }
        for(int id:removed){Record old=tracked.remove(id);log("REMOVED media="+id+" requests="+old.calls);}
        long now=SystemClock.elapsedRealtime();
        if(now>=heartbeat){log("HEALTH home="+active+" mediaCount="+media.size()+" totalRequests="+requests);heartbeat=now+3600000;}
        return active>0&&primary==1&&mapCount==1&&map.state==2?245:!media.isEmpty()?1000:active>0?1100:3500;
    }
    void run()throws Exception {
        Policy.Target primary=p.get(0);
        if(primary==null||primary.type==5||p.tasks(0)==null)throw new IllegalStateException("api");
        HandlerThread thread=new HandlerThread("hdf-events");thread.start();
        try {
            try{receiver=new Receiver(this,new Handler(thread.getLooper()));}catch(Exception fail){log("V2_UNAVAILABLE type="+error(fail));}
            boolean callback=true;
            try{p.listen(this,new Handler(thread.getLooper()));}catch(Exception e){callback=false;log("LISTENER fallback="+error(e));}
            log("START v="+VERSION+" pid="+android.os.Process.myPid()+" sdk="+Build.VERSION.SDK_INT+" primary="+primary.state+" listener="+callback+" taskApi=ok"+p.phone());
            while(enabled()){
                long delay;
                try{delay=scan();failures=0;}catch(Exception e){
                    if(receiver!=null)receiver.stop();
                    failures++;if(failures<=3||failures%60==0)log("SCAN_ERROR type="+error(e)+" count="+failures);
                    delay=failures<4?2000:30000;
                }
                synchronized(monitor){if(!dirty)monitor.wait(callback?delay:Math.min(delay,3000));dirty=false;}
                SystemClock.sleep(100);
            }
            log("STOP disabled/removed");
        }finally{if(receiver!=null)receiver.stop();thread.quitSafely();}
    }
    public static void main(String[] args){
        if(android.os.Process.myUid()!=0||!enabled())System.exit(0);
        int code=0;
        try(RandomAccessFile f=new RandomAccessFile(path("guard.lock"),"rw");FileLock lock=f.getChannel().tryLock()){
            if(lock==null)System.exit(0);
            Looper.prepareMainLooper();
            new Guard().run();
        }catch(Throwable e){log("FATAL type="+error(e));code=1;}
        System.exit(code);
    }
}