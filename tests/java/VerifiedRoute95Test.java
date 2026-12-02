package local.shiftflow.demo;
public final class VerifiedRoute95Test {
 static int n;
 static void check(boolean b,String label){if(!b)throw new AssertionError(label);n++;System.out.println("PASS "+label);}
 public static void main(String[] args){
  String key="local/00000000-0000-4000-8000-000000000001";
  VerifiedRoute95.Hint h=new VerifiedRoute95.Hint(key,3,"2031-04-15","DEMO","Operator","№100","№200","Product A",1000);
  check(h.eligible(key,4,"2031-04-15","DEMO","Operator",2000),"next confirmed queue item");
  check(!h.eligible(key,5,"2031-04-15","DEMO","Operator",2000),"nonconsecutive");
  check(!h.eligible(key,3,"2031-04-15","DEMO","Operator",2000),"repeat ordinal");
  check(!h.eligible("local/00000000-0000-4000-8000-000000000002",4,"2031-04-15","DEMO","Operator",2000),"different queue");
  check(!h.eligible(key,4,"2031-04-16","DEMO","Operator",2000),"different date");
  check(!h.eligible(key,4,"2031-04-15","OTHER","Operator",2000),"different restaurant");
  check(!h.eligible(key,4,"2031-04-15","DEMO","Other",2000),"different executor");
  check(!h.eligible(key,4,"2031-04-15","DEMO","Operator",301001),"expired verification");
  check(!h.eligible(key,4,"2031-04-15","DEMO","Operator",999),"clock regression");
  check(VerifiedRoute95.responseMatches(h,"200",true,true,true,false),"actual verified response");
  check(!VerifiedRoute95.responseMatches(h,"100",true,true,true,false),"main task is not response");
  check(!VerifiedRoute95.responseMatches(h,"№201",true,true,true,false),"wrong response");
  check(!VerifiedRoute95.responseMatches(h,"№200",false,true,true,false),"wrong date/title");
  check(!VerifiedRoute95.responseMatches(h,"№200",true,false,true,false),"wrong restaurant");
  check(!VerifiedRoute95.responseMatches(h,"№200",true,true,false,false),"wrong status");
  check(!VerifiedRoute95.responseMatches(h,"№200",true,true,true,true),"executor conflict");
  check(!VerifiedRoute95.distinctIds("100","№100")&&!VerifiedRoute95.distinctIds("x100","200"),"strict distinct identifiers");
  VerifiedRoute95.ProductScan s=new VerifiedRoute95.ProductScan();
  check(s.next("a")==1&&s.next("b")==1,"forward on moving list");
  check(s.next("b")==VerifiedRoute95.ProductScan.WAIT&&s.next("b")==VerifiedRoute95.ProductScan.WAIT&&s.next("b")==-1,"wait for new viewport before reversing once");
  check(s.next("a")==-1&&s.next("a")==VerifiedRoute95.ProductScan.WAIT&&s.next("a")==VerifiedRoute95.ProductScan.WAIT&&s.next("a")==0,"wait and stop at other end");
  check(VerifiedRoute95.shouldOpenAll(false,false,false),"open All once when needed");
  check(!VerifiedRoute95.shouldOpenAll(true,false,false),"already selected tab untouched");
  check(!VerifiedRoute95.shouldOpenAll(false,true,false),"today visible, no tab navigation");
  check(!VerifiedRoute95.shouldOpenAll(false,false,true),"empty result never causes another tap");
  check(new VerifiedRoute95.ProductScan().next("")==0,"unknown viewport");
  s=new VerifiedRoute95.ProductScan();for(int i=0;i<42;i++)check(s.next("row"+i)==1,"bounded step "+i);
  check(s.next("another")==0,"hard scan bound");
  check(VerifiedRoute95.pastZero("Руккола",true,"2031-04-14","2031-04-15"),"past zero arugula");
  check(!VerifiedRoute95.pastZero("Руккола",true,"2031-04-15","2031-04-15"),"same day zero remains writable");
  check(!VerifiedRoute95.pastZero("Руккола",false,"2031-04-14","2031-04-15"),"positive stock not exempt");
  check(!VerifiedRoute95.pastZero("Other",true,"2031-04-14","2031-04-15"),"no other product exemption");
  check(!VerifiedRoute95.pastZero("Руккола",true,"bad","2031-04-15"),"invalid date");
  check(VerifiedRoute95.verifyOnlyCount(1,1,true),"unique saved record");
  check(!VerifiedRoute95.verifyOnlyCount(0,0,true)&&!VerifiedRoute95.verifyOnlyCount(0,1,true)&&!VerifiedRoute95.verifyOnlyCount(1,2,true)&&!VerifiedRoute95.verifyOnlyCount(2,2,true)&&!VerifiedRoute95.verifyOnlyCount(1,1,false),"no draft creation or ambiguous readback");
  System.out.println("TOTAL "+n+"/"+n+" verified navigation and zero-stock checks");
 }
}
