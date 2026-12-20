class MapRuleTest {
 static int count; static void ok(boolean yes){if(!yes)throw new AssertionError("map case "+(count+1));count++;}
 public static void main(String[] args){
  for(int i=0;i<18;i++)ok(MapRule.allow(i==0?0:3,i==1?0:1,i==2?1:2,i==3?"On":"Off",i==4?"unknown":"Off",i==5?"other":"amap",i==6?0:180,i!=7,i!=8,i!=9,i!=10,i!=11,i!=12,i!=13,i!=14,i!=15,i!=16)==(i==17));
  ok(!MapRule.allow(3,1,2,"Off","Off","amap",1800,true,true,true,true,true,true,true,true,true,true));
  MapRule r=new MapRule();ok(r.due("card",0));ok(!r.due("card",150));ok(r.due("full",200));ok(r.due("full",900));ok(!r.due("full",1500));ok(r.due("full",8000));
  r.destination("card");String epoch=r.epoch();ok(r.take(8100,epoch));ok(!r.take(8400,"extra"));r.destination("card");ok(!r.take(9800,r.epoch()));r.destination("full");ok(r.take(11800,r.epoch()));r.destination("card");ok(r.take(14300,r.epoch()));ok(r.take(69300,epoch));
  System.out.println("PASS "+count+" map rebind checks");
 }
}