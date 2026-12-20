class TurnoverTest{
 static int n;static void ok(boolean condition){n++;if(!condition)throw new AssertionError("handoff case "+n);}
 public static void main(String[]args){
  MapRule a=new MapRule();int k=0;
  for(long stamp:new long[]{1146798,1149950,1155682,1158300,1160700})ok(a.take(stamp,"output-"+(k++)));
  ok(!a.take(1160900,"output-5"));ok(!a.take(1162400,"output-4"));ok(a.take(1163000,"output-5"));
  ok(!a.take(1164000,""));ok(!a.take(1164200,null));
  MapRule b=new MapRule();for(int i=0;i<12;i++)ok(b.take(1400*i,"turn"+i));
  ok(!b.take(20000,"new"));ok(!b.take(59999,"next"));ok(b.take(60000,"next"));ok(!b.take(61000,"next"));ok(b.take(61400,"other"));
  MapRule c=new MapRule();ok(c.take(5000,"square"));ok(!c.take(6500,"square"));ok(!c.take(6800,"square"));ok(c.take(7200,"card"));ok(!c.take(12500,"square"));ok(c.take(66000,"square"));
  System.out.println("PASS "+n+" map turnover checks");
 }
}