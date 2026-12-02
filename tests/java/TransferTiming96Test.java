package local.shiftflow.demo;
public final class TransferTiming96Test {
 static int n;
 static void check(boolean yes,String label){if(!yes)throw new AssertionError(label);n++;}
 public static void main(String[] args){
  check(TransferTiming96.eventDue(100,1200,420,true)==420,"early event respects settle floor");
  check(TransferTiming96.eventDue(700,1200,420,true)==820,"late event debounce");
  check(TransferTiming96.eventDue(1190,1200,420,true)==1200,"never delay fallback");
  check(TransferTiming96.eventDue(100,1200,420,false)==1200,"protected write and sync timers");
  check(TransferTiming96.eventDue(100,-1,420,true)==-1,"no callback when idle");
  TransferTiming96.Wait w=new TransferTiming96.Wait();
  check(!w.expired("open",100,20000),"initial");
  for(int i=1;i<=200;i++)check(!w.expired("open",100+i*50,20000),"event frequency does not shorten wait");
  check(!w.expired("open",20099,20000),"before bound");
  check(w.expired("open",20100,20000),"exact bound");
  check(!w.expired("other",20101,15000),"new observed stage");
  w.pause(60000);
  check(!w.expired("other",95100,15000),"lock does not consume wait");
  check(w.expired("other",95101,15000),"bounded after pause");
  w.reset();
  check(!w.expired("other",100000,15000),"new operation");
  check(!w.expired("other",10,15000),"monotonic clock reset safe");
  check(TransferTiming96.READBACK_MS>TransferTiming96.FIELD_MS,"readback grace");
  check(TransferTiming96.SYNC_MS>=TransferTiming96.OPEN_MS,"slow network grace");
  System.out.println("PASS "+n+"/"+n+" timing, pause and event-observation checks");
 }
}
