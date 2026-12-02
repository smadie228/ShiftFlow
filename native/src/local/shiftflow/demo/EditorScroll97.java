package local.shiftflow.demo;
import java.util.HashSet;
import java.util.Set;

/** Observe a different viewport before scrolling again. One reverse attempt at an unchanged boundary. */
final class EditorScroll97 {
 static final long REVERSE_AFTER_MS=1800L, MIN_MOVE_GAP_MS=650L;
 private String key="",viewport="";
 private long sent=-1;
 private int direction,moves;
 private final Set<String> attempted=new HashSet<>();
 void reset(){key=viewport="";sent=-1;direction=moves=0;attempted.clear();}
 void pause(long duration){if(sent>=0&&duration>0)sent+=duration;}
 int next(String target,String seen,int preferred,long now,boolean allowReverse){
  if(!key.equals(target)){reset();key=target;}
  if(seen==null||seen.isEmpty()||moves>=20||now<0)return 0;
  if(sent>=0&&(now<sent||now-sent<MIN_MOVE_GAP_MS))return 0;
  boolean unchanged=seen.equals(viewport);
  int wanted=preferred>0?1:-1;
  if(unchanged&&sent>=0){
   if(!allowReverse||now-sent<REVERSE_AFTER_MS)return 0;
   wanted=-direction;
  }
  String stamp=seen+"|"+wanted;
  if(attempted.contains(stamp))return 0;
  attempted.add(stamp);viewport=seen;sent=now;direction=wanted;moves++;
  return wanted;
 }
}
