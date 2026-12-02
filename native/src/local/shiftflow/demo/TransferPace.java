package local.shiftflow.demo;

import java.util.HashMap;
import java.util.Map;

/** Bounded, once-per-observed-state actions and read-only scan budget. */
final class TransferPace {
 static final int READ_SCAN_LIMIT=8;
 static final long CONTROL_WAIT_MS=7000L, MAX_LOCK_MS=600000L;
 private TransferPace(){}
 static boolean lockTimedOut(long started,long now){return started>=0&&now>=started&&now-started>=MAX_LOCK_MS;}
 static boolean partialReadback(String message){
  return message!=null&&(message.startsWith("Число внешних карточек")||message.startsWith("Партия видна не полностью")||message.startsWith("Не все поля партии видны")||message.equals("Список партий не виден"));
 }
 static final class ControlGate {
  private final Map<String,Long> sent=new HashMap<>();
  void reset(){sent.clear();}
  void pause(long duration){if(duration>0)for(Map.Entry<String,Long> e:sent.entrySet())e.setValue(e.getValue()+duration);}
  boolean allow(String key,long now,String reason){
   Long previous=sent.get(key);
   if(previous!=null){
    if(now<previous||now-previous>=CONTROL_WAIT_MS)throw new IllegalStateException(reason);
    return false;
   }
   if(sent.size()>=64)throw new IllegalStateException("Слишком много действий в одном поле");
   sent.put(key,now);return true;
  }
 }
}
