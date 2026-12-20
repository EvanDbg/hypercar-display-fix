class LeaseCycleTest {
 static int n;static void ok(boolean b){n++;if(!b)throw new AssertionError("cycle "+n);}
 public static void main(String[] a){Lease l=new Lease();
  ok(l.plan(null,0)==0);ok(l.plan("h1/m1",0)==1);l.acquired("h1/m1",0);
  ok(l.plan("h1/m1",5000)==0);ok(l.plan("h1/m1",10000)==2);l.acquired("h1/m1",10000);
  ok(l.plan("h1/m2",10001)==3);ok(l.plan(null,10001)==-1);l.reset();ok(l.plan(null,10002)==0);
  l.acquired("h1/m1",10003);ok(l.plan("h1/m1",10002)==-1);ok(l.plan(null,22000)==-1);ok(l.plan("h1/m1",7200000+10003)==-1);
  ok(Lease.identity(3,"hypercar-map-amap","virtual:com.android.shell,0,hypercar-map-amap,1",0,"com.android.shell",5,0xb88));
  ok(!Lease.identity(0,"hypercar-map-amap","virtual:com.android.shell,0,hypercar-map-amap,1",0,"com.android.shell",5,0xb88));
  ok(!Lease.identity(3,"hypercar-map-amap","virtual:com.android.shell,0,hypercar-map-amap,1",0,"com.android.shell",1,0xb88));
  ok(!Lease.identity(3,"hypercar-map-amap","virtual:com.android.shell,0,hypercar-map-amap,1",0,"com.android.shell",5,0x984));
  ok(!Lease.identity(3,"hypercar-map-amap","virtual:com.android.shell,0,hypercar-map-amap,1a",0,"com.android.shell",5,0xb88));
  ok(!Lease.identity(3,"hypercar-map-amap","virtual:com.android.shell,0,hypercar-media-card,1",0,"com.android.shell",5,0xb88));
  ok(!Lease.identity(3,"hypercar-map-amap","virtual:com.android.shell,0,hypercar-map-amap,1",2000,"com.android.shell",5,0xb88));
  System.out.println("PASS "+n+" renewal/identity checks");
 }
}