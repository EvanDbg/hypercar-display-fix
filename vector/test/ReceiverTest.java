package cc.evan.hclab;
import static cc.evan.hclab.MapperFixture.*;
public class ReceiverTest {
 static int checks;static void ok(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
 static final String MAP="hypercar-map-amap",MEDIA="hypercar-media-card",HOME="hypercar-d1";
 static LogicalDisplay make(int index,String n){LogicalDisplay d=new LogicalDisplay(); id(d,index);Info i=info(d);i.flags=0xb88;i.name=n;i.uniqueId="virtual:com.android.shell,0,"+n+",55";i.logicalWidth=1078;i.logicalHeight=1122;return d;}
 static class Model extends MapperFixture {final SparseArray<LogicalDisplay> mLogicalDisplays=new SparseArray<>();}
 static int run(Model f,Gate g,LogicalDisplay d)throws Throwable{
  f.mLogicalDisplays.put(info(d).displayId,d);String before=d.getLayoutGroupNameLocked();int[] calls={0};g.around(f,d,()->{calls[0]++;f.assign(d);return null;});ok(calls[0]==1&&d.getLayoutGroupNameLocked()==before);return group(d);}
 public static void main(String[] args)throws Throwable{
  Gate g=new Gate(LogicalDisplay.class,Model.class);Model f=new Model();LogicalDisplay h=make(2,HOME),m=make(3,MAP),y=make(4,MEDIA);
  ok(run(f,g,m)==0);ok(run(f,g,h)==0);int gr=run(f,g,m);ok(gr>0);ok(run(f,g,y)==gr);ok(f.getDisplayGroupLocked(gr).getFlags()==0);
  for(int[] size:new int[][]{{1920,990},{424,1064},{480,835},{1696,1696},{1221,901},{1731,990}}){info(y).logicalWidth=size[0];info(y).logicalHeight=size[1];ok(run(f,g,y)==gr);}
  f.mLogicalDisplays.remove(2);ok(run(f,g,m)==gr);ok(run(f,g,make(9,MEDIA))==0);
  for(int k=0;k<20;k++){
   Model a=new Model();LogicalDisplay home=make(2,HOME),d=make(3,MEDIA);Info i=info(d);
   switch(k){case 0:id(d,0);break;case 1:i.ownerUid=2000;break;case 2:i.type=1;break;case 3:i.flags=0x984;break;case 4:i.name=MAP;break;case 5:i.uniqueId+="x";break;case 6:i.ownerPackageName="android";break;case 7:i.uniqueId=null;break;case 8:i.logicalWidth=1;break;case 9:i.logicalHeight=9000;break;case 10:i.displayId=909;break;case 11:info(home).ownerUid=2000;break;case 12:info(home).flags=0x984;break;case 13:info(home).type=1;break;case 14:info(home).uniqueId+="q";break;case 15:info(home).name="hypercar-d2";break;case 16:run(a,g,make(60,HOME));break;case 17:i.uniqueId="virtual:com.android.shell,0,"+MEDIA+",";break;case 18:i.flags|=4;break;case 19:i.name=null;break;}
   run(a,g,home);ok(run(a,g,d)==0);
  }
  Model b=new Model();run(b,g,make(2,HOME));LogicalDisplay d=make(3,MEDIA);b.mLogicalDisplays.put(3,d);
  try{g.around(b,d,()->{throw new Exception("propagate");});throw new AssertionError();}catch(Exception e){ok(e.getMessage().equals("propagate")&&d.getLayoutGroupNameLocked()==null);}
  System.out.println("PASS "+checks+" live mapper checks, group="+gr);
 }
}
