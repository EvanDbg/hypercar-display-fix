import java.util.regex.*;
final class Orphan {
 static long down(String text,int id){
  if(id<=0||!text.startsWith("Input Dispatcher State:\n")||!text.endsWith("Configuration:\n"))return -1;
  String[] lines=text.split("\n");int idle=0,block=0,queue=0,cmd=0;boolean non=false;long stamp=-1;
  for(int i=0;i<lines.length;i++){
   String x=lines[i];
   if(x.equals("TouchStatesByDisplay: <no displays touched>"))idle++;
   else if(x.equals("InboundQueue: <empty>"))queue++;
   else if(x.equals("CommandQueue: <empty>"))cmd++;
   else if(x.startsWith("PendingEvent:")&&!x.endsWith("<none>"))return -1;
   else if(x.equals("NonInteractiveDisplays:"))non=true;
   else if(non&&!x.equals("Configuration:")&&(!x.matches("[0-9]+")||x.equals(""+id)))return -1;
   if(x.equals("Filter verifier on display "+id+":")){
    if(++block!=1||i+3>=lines.length||!lines[i+1].equals("Touching pointer IDs by device: {DeviceId(-1): {0}}")||!lines[i+2].equals("Hovering pointer IDs by device: {}"))return -1;
    Matcher m=Pattern.compile("Down times by device: \\{DeviceId\\(-1\\): ([1-9][0-9]{0,11})000000\\}").matcher(lines[i+3]);if(!m.matches())return -1;stamp=Long.parseLong(m.group(1));
   }
  }
  return idle==1&&queue==1&&cmd==1&&non&&block==1?stamp:-1;
 }
 String who="";long observed=-1,first,last=-1,spent=-1;int count;
 boolean ready(String k,long down,long now){
  if(down<=0||down>now||spent==down||count>=12){observed=-1;return false;}
  if(observed!=down||!k.equals(who)||now<first){observed=down;first=now;who=k;return false;}
  return now-first>=2600&&now-down>=4500&&(last<0||now-last>=15000);
 }
 void mark(long down,long now){spent=down;last=now;count++;}
}