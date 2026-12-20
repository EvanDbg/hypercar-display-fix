package cc.evan.hclab;
import static cc.evan.hclab.MapperFixture.*;
public final class LabTest {
 static int checks;
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg); checks++;}
 public static void main(String[] args)throws Throwable{
  MapperFixture base=new MapperFixture();LogicalDisplay raw=new LogicalDisplay();base.assign(raw);
  check(group(raw)==0,"baseline should reproduce the problem");System.out.println("baseline: group="+group(raw));
  MapperFixture f=new MapperFixture();LogicalDisplay probe=new LogicalDisplay();Gate g=new Gate(LogicalDisplay.class);
  Object r=g.around(probe,()->{f.assign(probe);return probe;});
  check(group(probe)>0,"test-only display should get a non-default group");int chosen=group(probe);
  check(r==probe&&probe.getLayoutGroupNameLocked()==null,"restore original metadata");
  check(f.getDisplayGroupLocked(chosen).getFlags()==0,"must not be default-adjacent");
  g.around(probe,()->{f.assign(probe);return null;});check(group(probe)==chosen,"stable group on re-evaluation");
  check(!f.getDisplayGroupLocked(0).members.contains(probe),"not in primary");
  for(int k=0;k<23;k++){
   LogicalDisplay bad=new LogicalDisplay();Info i=info(bad);
   switch(k){
    case 0:id(bad,0);break; case 1:i.type=1;break;case 2:i.ownerUid=2000;break;case 3:i.ownerPackageName="android";break;
    case 4:i.flags=0xb88;break;case 5:i.flags &= ~0x100;break;case 6:i.flags &= ~0x80;break;
    case 7:i.name="hypercar-media-card";break;case 8:i.name="hypercar-map-amap";break;case 9:i.name="hypercar-d1";break;
    case 10:i.uniqueId+="a";break;case 11:i.uniqueId=null;break;case 12:i.uniqueId="virtual:com.android.shell,0,hc-isolation-probe-17,";break;
    case 13:i.logicalHeight=835;break;case 14:i.logicalWidth=480;break;case 15:named(bad,"existing");break;case 16:i.displayId=88;break;
    case 17:i.uniqueId=i.uniqueId.replace(",0,",",2000,");break;case 18:i.ownerPackageName=null;break;case 19:i.name=null;break;case 20:id(bad,-1);break;
    case 21:i.uniqueId+="\n";break;case 22:i.flags|=0x200;break;
   }
   String before=bad.getLayoutGroupNameLocked();int[] calls={0};
   Object res=g.around(bad,()->{calls[0]++;check(before==bad.getLayoutGroupNameLocked(),"foreign mutation");return bad;});
   check(calls[0]==1&&res==bad,"pass through "+k);
  }
  for(Object x:new Object[]{null,new Object()})check(g.around(x,()->"done").equals("done"),"invalid instance");
  RuntimeException err=new RuntimeException();int[] count={0};
  try{g.around(probe,()->{count[0]++;throw err;});throw new AssertionError();}catch(RuntimeException x){check(x==err&&count[0]==1&&probe.getLayoutGroupNameLocked()==null,"propagate once + restore");}
  LogicalDisplay other=new LogicalDisplay();id(other,777);info(other).name="hypercar-media-card";
  g.around(other,()->{f.assign(other);return null;});check(group(other)==0,"real app must not be targeted");
  check(!Gate.supports(36,Gate.BUILD)&&!Gate.supports(37,"other")&&Gate.supports(37,Gate.BUILD),"firmware gate");
  System.out.println("isolated probe group="+chosen+"; real app fixture group="+group(other)+"; PASS "+checks+" checks");
 }
}
