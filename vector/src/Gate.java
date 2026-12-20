package cc.evan.hclab;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
/** Only used inside assignDisplayGroupLocked. No Binder, filesystem or waits under the display lock. */
final class Gate {
 static final String BUILD="google/cheetah/cheetah:17/CP3A.261005.002.A1/16269273:user/release-keys";
 static final String PROBE="hc-isolation-probe-17", GROUP="cc.evan.hclab.probe.v1";
 private static final String PREFIX="virtual:com.android.shell,0,"+PROBE+",";
 interface Call { Object run() throws Throwable; }
 static boolean supports(int sdk,String fp){return sdk==37&&BUILD.equals(fp);}
 private final Class<?> logical;
 private final Field base,group,id,infoId,type,flags,uid,owner,name,key,width,height;
 private static Field field(Class<?> c,String n,Class<?> t)throws ReflectiveOperationException{
  Field f=c.getDeclaredField(n);
  if(Modifier.isStatic(f.getModifiers())||(t!=null&&f.getType()!=t))throw new NoSuchFieldException(n);
  f.setAccessible(true);return f;
 }
 Gate(Class<?> cls)throws ReflectiveOperationException{
  logical=cls;group=field(cls,"mDisplayGroupName",String.class);
  if(Modifier.isFinal(group.getModifiers()))throw new NoSuchFieldException(group.getName());
  id=field(cls,"mDisplayId",int.class);base=field(cls,"mBaseDisplayInfo",null);
  Class<?> inf=base.getType();infoId=field(inf,"displayId",int.class);type=field(inf,"type",int.class);
  flags=field(inf,"flags",int.class);uid=field(inf,"ownerUid",int.class);owner=field(inf,"ownerPackageName",String.class);
  name=field(inf,"name",String.class);key=field(inf,"uniqueId",String.class);
  width=field(inf,"logicalWidth",int.class);height=field(inf,"logicalHeight",int.class);
 }
 private boolean enter(Object d){
  if(d==null||d.getClass()!=logical)return false;
  try{
   int index=id.getInt(d);if(index<=0||group.get(d)!=null)return false;
   Object i=base.get(d);
   if(i==null||type.getInt(i)!=5||!PROBE.equals(name.get(i))||infoId.getInt(i)!=index||uid.getInt(i)!=0
     ||!"com.android.shell".equals(owner.get(i))||flags.getInt(i)!=0x984||width.getInt(i)!=320||height.getInt(i)!=180)return false;
   String k=(String)key.get(i);
   if(k==null||!k.startsWith(PREFIX)||k.length()<=PREFIX.length()||k.length()>PREFIX.length()+10)return false;
   for(int n=PREFIX.length();n<k.length();n++)if(k.charAt(n)<'0'||k.charAt(n)>'9')return false;
   group.set(d,GROUP);return true;
  }catch(ReflectiveOperationException|RuntimeException bad){return false;}
 }
 Object around(Object d,Call original)throws Throwable{
  if(!enter(d))return original.run();
  try{return original.run();}finally{
   try{if(group.get(d)==GROUP)group.set(d,null);}catch(ReflectiveOperationException|RuntimeException ignored){}
  }
 }
 // Fixed session group name avoids an unbounded set of framework mapping keys.
 private static final String SESSION="cc.evan.hclab.receiver.v2", MAP="hypercar-map-amap", MEDIA="hypercar-media-card", HOME="hypercar-d1";
 private final java.util.WeakHashMap<Object,String> assigned=new java.util.WeakHashMap<>();
 private Field displays;private java.lang.reflect.Method size,at,valid;
 Gate(Class<?> cls,Class<?> mapper)throws ReflectiveOperationException{
  this(cls);displays=field(mapper,"mLogicalDisplays",null);
  size=displays.getType().getMethod("size");at=displays.getType().getMethod("valueAt",int.class);
  valid=cls.getDeclaredMethod("isValidLocked");valid.setAccessible(true);
 }
 private String exact(Object d,boolean home)throws ReflectiveOperationException{
  if(d==null||d.getClass()!=logical||id.getInt(d)<=0||group.get(d)!=null)return null;
  Object i=base.get(d);if(i==null||type.getInt(i)!=5||uid.getInt(i)!=0||infoId.getInt(i)!=id.getInt(d)||flags.getInt(i)!=0xb88||!"com.android.shell".equals(owner.get(i)))return null;
  String n=(String)name.get(i);if(home?!HOME.equals(n):!(MEDIA.equals(n)||MAP.equals(n)))return null;
  String k=(String)key.get(i),prefix="virtual:com.android.shell,0,"+n+",";
  if(k==null||!k.startsWith(prefix)||k.length()<=prefix.length()||k.length()>prefix.length()+10)return null;
  for(int j=prefix.length();j<k.length();j++)if(k.charAt(j)<'0'||k.charAt(j)>'9')return null;
  return Boolean.TRUE.equals(valid.invoke(d))?k:null;
 }
 private boolean bounds(Object d)throws ReflectiveOperationException{
  Object i=base.get(d);int w=width.getInt(i),h=height.getInt(i);return w>=240&&h>=160&&w<=4096&&h<=4096;
 }
 private boolean select(Object mapper,Object d){
  try{
   String k=exact(d,false);if(k==null)return false;
   // Keep identity stable for an existing retained display. No power here.
   if(!k.equals(assigned.get(d))){
    if(!bounds(d))return false;
    Object table=displays.get(mapper);int count=(Integer)size.invoke(table);if(count<2||count>32)return false;
    int homes=0;boolean member=false;
    for(int j=0;j<count;j++){
     Object other=at.invoke(table,j);if(other==d){member=true;continue;}
     if(exact(other,true)!=null&&bounds(other))homes++;
    }
    if(homes!=1||!member)return false;
    assigned.put(d,k);
   }
   group.set(d,SESSION);return true;
  }catch(ReflectiveOperationException|RuntimeException|LinkageError e){return false;}
 }
 Object around(Object mapper,Object d,Call orig)throws Throwable{
  if(!select(mapper,d))return orig.run();
  try{return orig.run();}finally{
   try{if(group.get(d)==SESSION)group.set(d,null);}catch(ReflectiveOperationException|RuntimeException ignored){}
  }
 }
}
