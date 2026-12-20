final class MapRule{
 static boolean allow(int id,int group,int state,String a,String b,String category,long dt,boolean supported,boolean home,boolean target,boolean sameTask,boolean groupOK,boolean attached,boolean lock,boolean pm,boolean screenOff,boolean sameSize){
  return id>0&&group>0&&state==2&&"Off".equals(a)&&"Off".equals(b)&&"amap".equals(category)&&dt>=150&&dt<=1200&&supported&&home&&target&&sameTask&&groupOK&&attached&&lock&&pm&&screenOff&&sameSize;
 }
 private String key="";private long next;private String binding="";private int generation;
 boolean due(String state,long time){
  if(!state.equals(key)){key=state;next=time+480;return true;}
  if(time<next)return false;
  next=time+6000;return true;
 }
 // Distinguish a real change of destination from repeated stale observations.
 void destination(String live){if(!live.equals(binding)){binding=live;generation++;}}
 String epoch(){return Integer.toString(generation);}
 private final java.util.LinkedHashMap<String,Long> recent=new java.util.LinkedHashMap<>();
 private long last=-1;
 boolean take(long time,String output){
  if(output==null||output.isEmpty()||time<0||(last>=0&&time-last<1000))return false;
  java.util.Iterator<Long> it=recent.values().iterator();
  while(it.hasNext())if(time-it.next()>=60000L)it.remove();
  if(recent.containsKey(output)||recent.size()>=12)return false;
  recent.put(output,time);last=time;return true;
 }
}
