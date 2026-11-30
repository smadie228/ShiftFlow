package local.shiftflow.demo;
public final class ArugulaZeroTest{
 static int n;
 static void check(boolean v,String label){if(!v)throw new AssertionError(label);n++;}
 public static void main(String[] args){
  for(String v:new String[]{"0","0.0","0,00","000"})check(BatchTransfer.zeroArugulaStock("Руккола","Количество пакетов","number",v),"valid zero "+v);
  for(String v:new String[]{"","1","-1","0e0","0x0","0.0000001"," 0 ","NaN"})check(!BatchTransfer.zeroArugulaStock("Руккола","Количество пакетов","number",v),"invalid "+v);
  check(!BatchTransfer.zeroArugulaStock("Байтсы ETC","Количество пакетов","number","0"),"other product");
  check(!BatchTransfer.zeroArugulaStock("Руккола","Списано (если всё продано, внеси 0)","number","0"),"write-off alone");
  check(!BatchTransfer.zeroArugulaStock("Руккола","Количество пакетов","text","0"),"wrong field type");
  System.out.println("PASS "+n+"/"+n+" Java arugula zero-stock policy checks");
 }
}
