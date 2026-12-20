class OrphanTest {
 static int n;static void ok(boolean c){if(!c)throw new AssertionError("case "+(n+1));n++;}
 public static void main(String[]a){
 String block="Filter verifier on display 23:\nTouching pointer IDs by device: {DeviceId(-1): {0}}\nHovering pointer IDs by device: {}\nDown times by device: {DeviceId(-1): 60049796000000}\n";
 String text="Input Dispatcher State:\nTouchStatesByDisplay: <no displays touched>\n"+block+block.replace("23:","28:").replace("{DeviceId(-1): {0}}","{}")+"InboundQueue: <empty>\nCommandQueue: <empty>\nNonInteractiveDisplays:\n0\n58\nConfiguration:\n";
 long at=60049796L;ok(Orphan.down(text,23)==at);ok(Orphan.down(text,28)<0);ok(Orphan.down(text,0)<0);ok(Orphan.down(text,2)<0);
 for(String bad:new String[]{"DeviceId(5): {0}","DeviceId(-1): {0, 1}","DeviceId(-1): {1}","DeviceId(-1): {}"})ok(Orphan.down(text.replace("DeviceId(-1): {0}",bad),23)<0);
 for(String bad:new String[]{"no displays touched","CommandQueue: <empty>","InboundQueue: <empty>","Configuration:","60049796000000","Hovering pointer IDs by device: {}"})ok(Orphan.down(text.replace(bad,"other"),23)<0);
 ok(Orphan.down(text.replace(block,block+block),23)<0);ok(Orphan.down(text.replace("58\n","23\n"),23)<0);ok(Orphan.down(text.replace("60049796000000","60049796000001"),23)<0);
 Orphan r=new Orphan();ok(!r.ready("a",at,at+1));ok(!r.ready("a",at,at+1900));ok(!r.ready("b",at,at+6500));ok(!r.ready("b",at,at+7000));ok(r.ready("b",at,at+9800));r.mark(at,at+9800);ok(!r.ready("b",at,at+80000));ok(!r.ready("b",-1,at+80001));ok(!r.ready("b",at+100000,at+80002));System.out.println("PASS "+n+" stale stream checks");
 }
}