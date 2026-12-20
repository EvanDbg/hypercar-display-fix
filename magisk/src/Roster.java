final class Roster {
 static int pick(int a,int sa,int b,int sb){
  if(a<=0||b<=0||a==b)return -1;
  return sa==2&&sb==1?a:sb==2&&sa==1?b:-1;
 }
 // Require one complete record per uniqueId. Missing or ambiguous is never 'detached'.
 static boolean pair(String text,String live,String parked){
  if(live==null||parked==null||live.equals(parked))return false;
  int seen=0,entry=0;boolean surface=false;
  for(String line:text.split("\n")){
   String s=line.trim();
   if(s.startsWith("mUniqueId=")){
    if(entry!=0)return false;
    entry=s.equals("mUniqueId="+live)?1:s.equals("mUniqueId="+parked)?2:0;
    if((seen&entry)!=0)return false;
    surface=false;
   }else if(entry!=0&&s.startsWith("mCurrentSurface=")){
    if(surface||!(entry==1?s.startsWith("mCurrentSurface=Surface("):s.equals("mCurrentSurface=null")))return false;
    surface=true;
   }else if(entry!=0&&s.startsWith("mStopped=")){
    if(!surface||!s.equals("mStopped=false"))return false;
    seen|=entry;entry=0;
   }
  }
  return entry==0&&seen==3;
 }
 private long lost=-1;
 void reset(){lost=-1;}
 boolean bridge(long now,boolean valid){if(!valid)return false;if(lost<0)lost=now;return now>=lost&&now-lost<6000;}
}