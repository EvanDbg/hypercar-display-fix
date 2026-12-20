final class Lease {
 static boolean permit(int id,int group,int primaryGroup,boolean supported,boolean active,boolean home,boolean target,boolean app,boolean surface,boolean isolated,boolean awake){
  return id>0&&group>0&&primaryGroup==0&&supported&&active&&home&&target&&app&&surface&&isolated&&awake;
 }
 static boolean allowed(boolean map,String category){
  return map?"amap".equals(category):("douyin".equals(category)||"youtube".equals(category)||"ytmusic".equals(category)||"qqmusic".equals(category));
 }
 static boolean identity(int id,String name,String key,int uid,String owner,int type,int flags){
  if(id<=0||type!=5||uid!=0||!"com.android.shell".equals(owner)||flags!=0xb88||key==null)return false;
  if(!"hypercar-map-amap".equals(name)&&!"hypercar-media-card".equals(name)&&!"hypercar-d1".equals(name))return false;
  String prefix="virtual:com.android.shell,0,"+name+",";
  if(!key.startsWith(prefix)||key.length()<=prefix.length()||key.length()>prefix.length()+10)return false;
  for(int i=prefix.length();i<key.length();i++)if(key.charAt(i)<'0'||key.charAt(i)>'9')return false;
  return true;
 }
 private String held;private long first,last;
 int plan(String next,long now){
  if(held==null)return next==null?0:1;
  if(next==null||now<last||now-first>=7200000L)return -1;
  if(!held.equals(next))return 3;
  return now-last>=10000L?2:0;
 }
 void acquired(String next,long now){if(!next.equals(held))first=now;held=next;last=now;}
 void reset(){held=null;}
}