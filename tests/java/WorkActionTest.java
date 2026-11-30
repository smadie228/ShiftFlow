package local.shiftflow.demo;
public final class WorkActionTest {
 static int n;
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);n++;System.out.println("PASS "+m);}
 static int[] screen={0,0,1080,2168},action={0,2061,1080,2168},label={427,2129,654,2168};
 static boolean test(String state,int markers,int labels,int scoped,boolean live,boolean click,int[] parent,int[] text){
  return WorkActionPolicy.eligible(state,markers,labels,scoped,live,click,screen,action,parent,text);
 }
 public static void main(String[] args){
  check(WorkActionPolicy.label("В РАБОТУ")&&WorkActionPolicy.label("В\u00a0работу"),"exact normalized label");
  check(!WorkActionPolicy.label("В работе")&&!WorkActionPolicy.label("Завершить")&&!WorkActionPolicy.label("В работу другую"),"wrong actions rejected");
  check(test("Новая",1,1,1,true,true,action,label),"captured nonclickable label and clickable parent");
  check(!test("В работе",1,1,1,true,true,action,label),"already started");
  check(!test("Новая",0,1,1,true,true,action,label),"missing marker");
  check(!test("Новая",2,1,1,true,true,action,label),"duplicate markers");
  check(!test("Новая",1,2,1,true,true,action,label),"duplicate labels");
  check(!test("Новая",1,1,0,true,true,action,label),"label outside scope");
  check(!test("Новая",1,1,1,false,true,action,label),"disabled or foreign node");
  check(!test("Новая",1,1,1,true,false,action,label),"nonclickable container");
  check(!test("Новая",1,1,1,true,true,screen,label),"screen-wide ancestor rejected");
  check(!test("Новая",1,1,1,true,true,action,new int[]{427,2030,654,2100}),"label outside container");
  check(!test("Новая",1,1,1,true,true,action,new int[]{427,2130,430,2133}),"tiny label rejected");
  System.out.println("TOTAL "+n+"/"+n+" verified action checks");
 }
}
