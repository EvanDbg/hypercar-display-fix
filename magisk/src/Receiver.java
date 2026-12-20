import android.os.*;
final class Receiver {
 static final String BUILD="google/cheetah/cheetah:17/CP3A.261005.002.A1/16269273:user/release-keys";
 final Roster transition=new Roster();Policy.Target heldTarget;int heldGroup=-1;
 final Resume resume=new Resume();
 final Guard guard;final Platform p;final ScopedPower power;final Lease policy=new Lease();
 String last="",session="";long since,reviewAt,lastReview;int heldId=-1;
 Receiver(Guard g,Handler timer)throws Exception{guard=g;p=g.p;power=new ScopedPower(timer);}
 void stop()throws Exception{power.drop();policy.reset();transition.reset();heldTarget=null;heldGroup=-1;if(heldId>0)Guard.log("LEASE_RELEASE display="+heldId);heldId=-1;}
 boolean active(){return Guard.enabled()&&!Guard.path("diagnostics_only").exists()&&!Guard.path("no_lease").exists()&&Build.VERSION.SDK_INT==37&&BUILD.equals(Build.FINGERPRINT);}
 boolean isolated(int group)throws Exception{
  if(group<=0||p.group(0)!=0)return false;
  for(int id:p.ids())if(p.group(id)==group){Policy.Target t=p.get(id);if(!p.exact(t)||(!t.media()&&!"hypercar-map-amap".equals(t.name)))return false;}
  return true;
 }
 boolean good(Policy.Target home,Policy.Target t,int group,boolean verify)throws Exception{
  if(!active()||home==null||t==null||!home.home()||!p.exact(home)||p.group(home.id)!=0||!p.exact(t)||t.state!=2||group<=0)return false;
  boolean map="hypercar-map-amap".equals(t.name);if(!map&&!t.media())return false;
  Guard.Task a=guard.top(t.id);if(!a.visible||!Lease.allowed(map,a.category)||!guard.top(home.id).home)return false;
  if(verify&&((map&&!MapRecovery.unambiguous(this,t))||!p.attached(t)||!p.attached(home)))return false;
  Policy.Target target=p.get(t.id),h=p.get(home.id);
  return Lease.permit(t.id,group,p.group(0),BUILD.equals(Build.FINGERPRINT),active(),home.same(h)&&h.home(),t.same(target)&&target.state==2&&p.group(t.id)==group,
      a.taskId>=0,!verify||p.exact(target),isolated(group),"true".equals(p.interactive(t.id)));
 }
 void scan(Policy.Target home)throws Exception{
  long now=SystemClock.elapsedRealtime();String key=home==null?"":home.key;
  if(!session.equals(key)){stop();since=now;session=key;reviewAt=0;last="";}
  if(home==null||!active()||now-since>=7200000L){stop();return;}
  if(now<reviewAt)return;reviewAt=now+700;
  Policy.Target best=null;int group=-1;StringBuilder status=new StringBuilder();
  for(int id:p.ids())if(id>0&&id!=home.id){Policy.Target t=p.get(id);if(!p.exact(t)||(!t.media()&&!"hypercar-map-amap".equals(t.name)))continue;
   int gid=p.group(id);Guard.Task a=guard.top(id);String pm=p.interactive(id);
   status.append(" id=").append(id).append(" group=").append(gid).append(" dms=").append(t.state).append(" pm=").append(pm).append(" app=").append(a.category).append(" visible=").append(a.visible);
   if(gid>0&&(best==null||id==heldId)&&good(home,t,gid,false)){best=t;group=gid;}
  }
  String summary=status.toString();if(!summary.equals(last)){last=summary;Guard.log("V2 home="+home.id+summary);}
  if(best==null&&!power.held()&&resume.budget.ready(now,home.key)&&now>=resume.retryAt&&p.get(0).state==1){
   for(int id:p.ids())if(id>0&&id!=home.id&&p.group(id)>0){Policy.Target t=p.get(id);
    if(t!=null&&t.state==2&&p.exact(t)&&"false".equals(p.interactive(id))&&resume.attempt(this,home,t,p.group(id))){best=t;group=p.group(id);break;}
   }
   resume.retryAt=now+2200;
  }
  if(!power.held()){policy.reset();heldTarget=null;heldGroup=-1;transition.reset();}
  // Never renew a missing target. Retain only the existing short lease during an
  // attached home switching away from an exact, now parked map to a media task.
  if(best==null&&heldTarget!=null&&MapRecovery.map(heldTarget)&&power.held()){
   Policy.Target old=p.get(heldId);
   boolean hold=old!=null&&heldTarget.same(old)&&old.state==1&&p.exact(old)&&heldGroup>0&&p.group(heldId)==heldGroup&&isolated(heldGroup)&&"true".equals(p.interactive(heldId))
     &&p.get(0).state==1&&"false".equals(p.interactive(0))&&p.phone().contains("keyguard=true")&&p.exact(home)&&p.group(home.id)==0&&guard.top(home.id).home&&p.attached(home)&&home.same(p.get(home.id))&&active();
   if(transition.bridge(now,hold))return;
  }
  if(best!=null)transition.reset();
  String next=best==null?null:home.key+":"+best.key+":"+group;
  int action=policy.plan(next,now);
  if(action==0)return;
  if(action<0){stop();return;}
  if(!good(home,best,group,true)){stop();return;}
  Guard.Task a=guard.top(best.id);if(!a.visible||!Lease.allowed(!best.media(),a.category)||!guard.top(home.id).home||!active()){stop();return;}
  power.lease(p,best,group);policy.acquired(next,now);heldId=best.id;heldTarget=best;heldGroup=group;
  if(power.held()&&"true".equals(p.interactive(best.id)))resume.budget.confirm(home.key);
  if(action!=2||now-lastReview>=60000){lastReview=now;Guard.log("LEASE display="+best.id+" group="+group+" app="+a.category+" input="+p.input(best.id)+" sf="+p.sf(best)+" primary="+p.get(0).state+" pm0="+p.interactive(0)+p.phone());}
 }
}