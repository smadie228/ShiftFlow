package local.shiftflow.demo;
public final class EditorScroll97Test {
 static int n;
 static void check(boolean yes,String label){if(!yes)throw new AssertionError(label);n++;}
 public static void main(String[] args){
  EditorScroll97 g=new EditorScroll97();
  check(g.next("p1","",1,100,true)==0,"missing viewport waits");
  check(g.next("p1","A",1,100,true)==1,"one first action");
  check(g.next("p1","A",1,500,true)==0,"same screen no retry");
  check(g.next("p1","B",1,600,true)==0,"animation guard");
  check(g.next("p1","B",1,750,true)==1,"changed screen allows move");
  check(g.next("p1","B",1,2549,true)==0,"wait at boundary");
  check(g.next("p1","B",1,2550,true)==-1,"one reverse");
  check(g.next("p1","B",1,5000,true)==0,"no oscillation");
  check(g.next("p1","A",1,5650,true)==0,"do not revisit same action");
  check(g.next("p2","A",-1,5650,true)==-1,"new confirmed field resets gate");
  g.pause(10000);
  check(g.next("p2","A",-1,15651,true)==0,"pause preserves settle period");
  check(g.next("p2","A",-1,17450,true)==1,"reverse after active time");
  check(g.next("save","C",1,20000,false)==1,"save lookup once");
  check(g.next("save","C",1,24000,false)==0,"save lookup never reverses");
  for(int i=1;i<20;i++)check(g.next("save","C"+i,1,24000+i*700L,false)==1,"bounded new view "+i);
  check(g.next("save","end",1,50000,false)==0,"hard movement cap");
  g.reset();check(g.next("fresh","A",1,10,true)==1,"reset");
  System.out.println("PASS "+n+"/"+n+" editor viewport and settle checks");
 }
}
