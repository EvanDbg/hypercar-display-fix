public class LeaseTest {
 static int checks;static void ok(boolean b){checks++;if(!b)throw new AssertionError("lease check "+checks);}
 public static void main(String[] args){
  for(int i=0;i<12;i++)ok(Lease.permit(i==0?0:3,i==1?0:1,i==2?1:0,i!=3,i!=4,i!=5,i!=6,i!=7,i!=8,i!=9,i!=10)==(i==11));
  ok(!Lease.permit(3,-1,0,true,true,true,true,true,true,true,true));
  ok(!Lease.permit(3,1,-1,true,true,true,true,true,true,true,true));
  for(String a:new String[]{"youtube","ytmusic","qqmusic"})ok(Lease.allowed(false,a));
  ok(Lease.allowed(true,"amap"));ok(!Lease.allowed(false,"amap"));ok(!Lease.allowed(true,"youtube"));ok(!Lease.allowed(false,"other"));
  System.out.println("PASS "+checks+" lease checks");
 }
}
