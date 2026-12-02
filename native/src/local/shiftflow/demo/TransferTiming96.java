package local.shiftflow.demo;

/** Monotonic, bounded observation windows. Events can advance a read, not resend an action. */
final class TransferTiming96 {
 static final long OPEN_MS=20000L, SYNC_MS=60000L, WORK_MS=45000L, FIELD_MS=15000L, READBACK_MS=45000L;
 static final long OBSERVE_MIN_MS=320L, EVENT_SETTLE_MS=120L;
 private TransferTiming96(){}
 static long eventDue(long now,long scheduled,long floor,boolean allowed){
  if(!allowed||scheduled<0)return scheduled;
  return Math.min(scheduled,Math.max(floor,now+EVENT_SETTLE_MS));
 }
 static final class Wait {
  private String key="";
  private long since=-1;
  void reset(){key="";since=-1;}
  boolean expired(String next,long now,long limit){
   if(since<0||!key.equals(next)||now<since){key=next;since=now;}
   return now-since>=limit;
  }
  void pause(long duration){if(since>=0&&duration>0)since+=duration;}
 }
}
