package local.shiftflow.demo;
public final class TransferPaceTest {
 static int n;
 static void check(boolean b,String title){if(!b)throw new AssertionError(title);n++;}
 static void fails(Runnable r,String title){try{r.run();}catch(IllegalStateException e){n++;return;}throw new AssertionError(title);}
 public static void main(String[] args){
  TransferPace.ControlGate g=new TransferPace.ControlGate();
  check(g.allow("month:2031-04",100,"timeout"),"first click");
  check(!g.allow("month:2031-04",550,"timeout"),"same month waits");
  check(!g.allow("month:2031-04",7099,"timeout"),"delayed calendar");
  fails(()->g.allow("month:2031-04",7100,"timeout"),"month timeout");
  g.reset();check(g.allow("month:2031-04",8000,"timeout"),"fresh picker");
  check(g.allow("month:2031-05",8500,"timeout"),"observed month change");
  check(!g.allow("month:2031-04",8900,"timeout"),"backtracking does not repeat click");
  g.reset();check(g.allow("maker-search",100,"timeout"),"first search");
  check(!g.allow("maker-search",700,"timeout"),"no duplicate input");
  check(g.allow("time-toggle",700,"timeout"),"different control");
  check(!g.allow("time-toggle",1000,"timeout"),"no double toggle");
  check(g.allow("hour",1000,"timeout")&&g.allow("minute",1500,"timeout"),"independent controls");
  fails(()->g.allow("hour",8000,"timeout"),"hour did not accept value");
  check(!TransferPace.lockTimedOut(100,600099),"pause under limit");
  check(TransferPace.lockTimedOut(100,600100),"bounded lock");
  check(!TransferPace.lockTimedOut(-1,900000),"no pause");
  check(TransferPace.partialReadback("Партия видна не полностью: дата"),"partial row");
  check(TransferPace.partialReadback("Число внешних карточек (0) не совпадает"),"loading cards");
  check(TransferPace.partialReadback("Список партий не виден"),"loading list");
  check(!TransferPace.partialReadback("Существующая партия изменилась"),"changed baseline is not transient");
  check(!TransferPace.partialReadback("Дополнительное заполненное поле"),"unknown filled field is not transient");
  check(TransferPace.READ_SCAN_LIMIT>=4&&TransferPace.READ_SCAN_LIMIT<=8,"bounded read-only work");
  g.reset();check(g.allow("date-select",100,"timeout"),"first date action");
  g.pause(10000);
  check(!g.allow("date-select",10500,"timeout"),"pause never replays dispatched action");
  fails(()->g.allow("date-select",17100,"timeout"),"action times out after active wait");
  System.out.println("PASS "+n+"/"+n+" transfer pacing and recovery");
 }
}
