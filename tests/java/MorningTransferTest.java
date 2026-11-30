package local.shiftflow.demo;
import java.util.*;
public final class MorningTransferTest{
 static int n;
 static List<String> l(String...a){return Arrays.asList(a);}
 static void check(String result,String want,String label){if(!want.equals(result))throw new AssertionError(label+": "+result+" != "+want);n++;}
 public static void main(String[] args){
  check(MorningTransferPolicy.decide(l(),l("a","b"),"a",0),"CREATE","first party");
  check(MorningTransferPolicy.decide(l("a"),l("a","b"),"b",0),"CREATE","second distinct party");
  check(MorningTransferPolicy.decide(l("a","b"),l("a","b","c"),"c",0),"CREATE","third distinct party");
  check(MorningTransferPolicy.decide(l("a"),l("a","b"),"a",1),"MATCH","no duplicate on retry");
  check(MorningTransferPolicy.decide(l("a","b"),l("a","b"),"b",0),"UPDATE","same identity new quantity");
  check(MorningTransferPolicy.decide(l("a","b"),l("a","b"),"a",1),"MATCH","existing exact record");
  check(MorningTransferPolicy.decide(l("unknown"),l("a","b"),"b",0),"RECHECK","unknown existing party");
  check(MorningTransferPolicy.decide(l("a","a"),l("a","b"),"b",0),"RECHECK","ambiguous duplicate in QVALON");
  check(MorningTransferPolicy.decide(l("a"),l("a","a"),"a",1),"RECHECK","ambiguous local plan");
  check(MorningTransferPolicy.decide(l("a"),l("a","b"),"c",0),"RECHECK","outside plan");
  check(MorningTransferPolicy.decide(l("a"),l("a","b"),"b",1),"RECHECK","inconsistent readback");
  check(MorningTransferPolicy.decide(l("a"),l("a","b"),"a",2),"RECHECK","multiple exact signatures");
  System.out.println("PASS "+n+"/"+n+" morning transfer policy checks");
 }
}
