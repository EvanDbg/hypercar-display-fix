import java.util.*;
final class Rejoin {
 // Same session may sleep again. Rearm only after a confirmed lease; cap across sessions.
 private final ArrayDeque<Long> events=new ArrayDeque<>();
 void confirm(String home){if(attempted.equals(home))attempted="";}
 private String attempted="";private long next;
 boolean ready(long now,String session){while(!events.isEmpty()&&now-events.peekFirst()>=60000L)events.removeFirst();return events.size()<3&&session!=null&&!session.isEmpty()&&!attempted.equals(session)&&now>=next;}
 void mark(long now,String session){events.addLast(now);attempted=session;next=now+12000;}
 static boolean matches(String block,int group,Set<Integer> ids){
  if(group<=0||ids==null||ids.isEmpty()||ids.size()>3||ids.contains(0))return false;
  Set<Integer> seen=new HashSet<>();int state=0;
  for(String line:block.split("\\n")){
   String x=line.trim();if(x.isEmpty())continue;
   if(state==0&&x.equals("Group "+group+":")){state=1;continue;}
   if(state==1&&x.startsWith("Display ")){
    String[] fields=x.split(" +");
    if(fields.length!=3||!fields[1].matches("[1-9][0-9]{0,8}")||!fields[2].matches("com\\.android\\.server\\.display\\.VirtualDisplayAdapter\\$VirtualDisplayDevice@[0-9a-fA-F]+")||!seen.add(Integer.valueOf(fields[1])))return false;
    continue;
   }
   if(state==1&&x.equals("Group Name: cc.evan.hclab.receiver.v2")){state=2;continue;}
   if(state==2&&x.equals("Flags: 0")){state=3;continue;}
   return false;
  }
  return state==3&&ids.equals(seen);
 }
 static boolean permit(int id,int group,int primaryGroup,int primary,String pm0,String pm,boolean locked,boolean home,boolean exact,boolean isolated,boolean attached){
  return id>0&&group>0&&primaryGroup==0&&primary==1&&"false".equals(pm0)&&"false".equals(pm)&&locked&&home&&exact&&isolated&&attached;
 }
}