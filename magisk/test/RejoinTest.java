import java.util.*;
class RejoinTest{
 static int n; static void ok(boolean yes){if(!yes)throw new AssertionError("case "+(n+1));n++;}
 public static void main(String[]args){
  String vd="com.android.server.display.VirtualDisplayAdapter$VirtualDisplayDevice@";
  String group="  Group 1:\n    Display 3 "+vd+"7e83cd2\n    Display 11 "+vd+"63d4db1\n    Group Name: cc.evan.hclab.receiver.v2\n    Flags: 0\n";
  Set<Integer> ids=new HashSet<>(Arrays.asList(3,11));
  ok(!Rejoin.matches(group,0,ids));ok(!Rejoin.matches(group,2,ids));
  for(String bad:new String[]{group.replace("Flags: 0","Flags: 1"),group.replace("Display 3 ","Display 0 "),group.replace("Display 11 ","Display 3 "),group.replace("receiver.v2","receiver.v3"),group.replace("VirtualDisplayAdapter","LocalDisplayAdapter"),group.replace("    Flags:","    Display 12 "+vd+"b3\n    Flags:"),group+group,""})ok(!Rejoin.matches(bad,1,ids));
  ok(Rejoin.matches(group,1,ids));
  for(int i=0;i<12;i++)ok(Rejoin.permit(i==0?0:11,i==1?0:1,i==2?1:0,i==3?2:1,i==4?"true":"false",i==5?"unknown":"false",i!=6,i!=7,i!=8,i!=9,i!=10)==(i==11));
  Rejoin r=new Rejoin();ok(r.ready(2000,"a"));r.mark(2000,"a");ok(!r.ready(27000,"a"));ok(!r.ready(3000,"b"));ok(r.ready(20000,"b"));r.mark(20000,"b");ok(!r.ready(21000,"b"));
  System.out.println("PASS "+n+" dedicated rejoin checks");
 }
}