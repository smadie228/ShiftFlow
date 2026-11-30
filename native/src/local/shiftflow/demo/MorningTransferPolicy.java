package local.shiftflow.demo;
import java.util.*;
/** Every external identity must be accounted for by a unique reviewed morning batch. */
final class MorningTransferPolicy{
 static String decide(List<String> existing,List<String> planned,String wanted,int exactMatches){
  if(existing.size()>30||planned.isEmpty()||planned.size()>30||
   new HashSet<>(existing).size()!=existing.size()||new HashSet<>(planned).size()!=planned.size()||
   !planned.contains(wanted)||!planned.containsAll(existing)||exactMatches<0||exactMatches>1)return "RECHECK";
  boolean present=existing.contains(wanted);
  if(exactMatches==1)return present?"MATCH":"RECHECK";
  return present?"UPDATE":"CREATE";
 }
}
