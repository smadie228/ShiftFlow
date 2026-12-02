package local.shiftflow.demo;

import java.time.LocalDate;
import java.util.Objects;

/** Only an immediately preceding confirmed record may supply an ephemeral navigation hint.
 * The current screen still must establish its identity before another record is opened. */
final class VerifiedRoute95 {
 static final long MAX_AGE_MS=300000L;
 private VerifiedRoute95(){}
 static boolean validSession(String token){
  return token!=null&&token.matches("local/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
 }
 static String id(String raw){return raw!=null&&raw.trim().matches("№?\\s*\\d+")?raw.replaceAll("[^0-9]",""):"";}
 static boolean distinctIds(String task,String response){return !id(task).isEmpty()&&!id(response).isEmpty()&&!id(task).equals(id(response));}
 static final class Hint {
  final String session,day,restaurant,executor,task,response,product;
  final int index; final long verifiedAt;
  Hint(String session,int index,String day,String restaurant,String executor,String task,String response,String product,long verifiedAt){
   this.session=session;this.index=index;this.day=day;this.restaurant=restaurant;this.executor=executor;this.task=task;this.response=response;this.product=product;this.verifiedAt=verifiedAt;
  }
  boolean eligible(String session,int index,String day,String restaurant,String executor,long now){
   return validSession(session)&&this.session.equals(session)&&this.index>=0&&index==this.index+1&&index<660&&
    this.day.equals(day)&&this.restaurant.equals(restaurant)&&this.executor.equals(executor)&&
    distinctIds(task,response)&&!product.isEmpty()&&verifiedAt>=0&&now>=verifiedAt&&now-verifiedAt<=MAX_AGE_MS;
  }
 }
 static boolean responseMatches(Hint hint,String currentId,boolean dates,boolean restaurant,boolean inWork,boolean executorConflict){
  return hint!=null&&distinctIds(hint.task,hint.response)&&id(hint.response).equals(id(currentId))&&dates&&restaurant&&inWork&&!executorConflict;
 }
 static boolean pastZero(String product,boolean explicitZero,String expiryDay,String taskDay){
  if(!"Руккола".equals(product)||!explicitZero)return false;
  try{return LocalDate.parse(expiryDay).isBefore(LocalDate.parse(taskDay));}catch(Exception e){return false;}
 }
 static boolean verifyOnlyCount(int count,int total,boolean singleLocal){return singleLocal&&count==1&&total==1;}
 static boolean shouldOpenAll(boolean selected,boolean todayVisible,boolean dispatched){
  return !selected&&!todayVisible&&!dispatched;
 }
 static final class ProductScan {
  static final int WAIT=2;
  private int direction=1,moves=0,stagnant=0;
  private boolean reversed=false;
  private String last="";
  int next(String viewport){
   if(viewport==null||viewport.isEmpty()||moves>=42)return 0;
   stagnant=Objects.equals(last,viewport)?stagnant+1:0;last=viewport;
   if(stagnant>0){
    if(stagnant<3)return WAIT; // observe the result of the last swipe; never resend it on the unchanged viewport
    if(reversed)return 0;reversed=true;direction=-1;stagnant=0;
   }
   moves++;return direction;
  }
 }
}
