package local.shiftflow.demo;
import java.util.*;
public final class TransferRetryTest{
 static int n;
 static void eq(String actual,String expected){if(!expected.equals(actual))throw new AssertionError(actual+" != "+expected);n++;}
 public static void main(String[] args){
  eq(TransferRetry.decide(true,true,false,1,1,1,false,false),"MATCH");
  eq(TransferRetry.decide(true,true,false,0,0,0,false,false),"CREATE");
  eq(TransferRetry.decide(true,true,false,0,1,0,false,true),"RESUME");
  eq(TransferRetry.decide(true,true,false,0,1,0,false,false),"RECHECK");
  eq(TransferRetry.decide(true,true,false,1,1,0,true,false),"UPDATE");
  eq(TransferRetry.decide(true,true,false,1,1,0,false,false),"RECHECK");
  eq(TransferRetry.decide(true,true,false,2,2,2,false,false),"RECHECK");
  eq(TransferRetry.decide(false,true,false,1,1,1,false,false),"MATCH");
  eq(TransferRetry.decide(false,false,false,1,1,1,false,false),"CREATE");
  eq(TransferRetry.decide(false,false,false,1,1,0,false,false),"CREATE");
  eq(TransferRetry.decide(false,true,true,1,1,1,false,false),"RECHECK");
  eq(TransferRetry.decide(true,true,false,1,2,1,false,false),"RECHECK");
  System.out.println("PASS "+n+"/"+n+" retry decision checks");
 }
}
