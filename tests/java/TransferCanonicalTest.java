package local.shiftflow.demo;
public final class TransferCanonicalTest {
 static int count=0;
 static void ok(String type,String input,String expected)throws Exception{
  String got=BatchTransfer.canon(type,input);if(!expected.equals(got))throw new AssertionError(type+" mismatch "+got);count++;
 }
 static void reject(String type,String input)throws Exception{
  boolean rejected=false;try{BatchTransfer.canon(type,input);}catch(Exception e){rejected=true;}
  if(!rejected)throw new AssertionError("Accepted invalid "+type);count++;
 }
 public static void main(String[] args)throws Exception{
  ok("date","23.09.2026","2026-09-23");ok("date","2028-02-29","2028-02-29");
  reject("date","29.02.2027");reject("date","2026-13-01");reject("date","Не выбрано");
  ok("datetime-local","29.11.2026 08:33","2026-11-29T08:33");ok("datetime-local","2026-11-29T00:01","2026-11-29T00:01");
  reject("datetime-local","29.11.2026 25:00");reject("datetime-local","2026-11-29T08:60");reject("datetime-local","2026-11-29");
  ok("number","3.0","3");ok("number","3,50","3.5");ok("number","0","0");
  reject("number","-1");reject("number","NaN");reject("number","Infinity");reject("number","1e4");reject("number","");
  ok("text","TEST-ONLY","TEST-ONLY");reject("text","");reject("text","  ");reject("unsupported","1");
  System.out.println("PASS "+count+"/"+count+" Java canonical value checks");
 }
}
