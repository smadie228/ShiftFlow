package local.shiftflow.demo;
/** Decision only after fresh, complete readback; ambiguity never causes a write. */
final class TransferRetry{
 static String decide(boolean retry,boolean reconcile,boolean uncertainNew,int count,int total,int exactMatches,boolean sameIdentity,boolean resumable){
  if(count<0||total<count||total>30)return "RECHECK";
  if(count==0&&total==0)return "CREATE";
  if(count==0&&total==1)return resumable?"RESUME":"RECHECK";
  if(count!=total)return "RECHECK";
  if(retry||reconcile){
   if(exactMatches==1&&!uncertainNew)return "MATCH";
   if(exactMatches>0||uncertainNew)return "RECHECK";
   if(count==1&&sameIdentity)return "UPDATE";
   return "RECHECK";
  }
  return count==1?"CREATE":"RECHECK";
 }
}
