package local.shiftflow.demo;
public final class TransferFlowTest {
 static int n;
 static void eq(int got,int want){if(got!=want)throw new AssertionError("direction "+got+" != "+want);n++;}
 public static void main(String[] args){
 eq(BatchTransfer.scrollDirection(4,0,2,0),1);eq(BatchTransfer.scrollDirection(0,2,4,0),-1);
 eq(BatchTransfer.scrollDirection(1,1,3,0),-1);eq(BatchTransfer.scrollDirection(3,1,3,0),1);
 eq(BatchTransfer.scrollDirection(2,-1,-1,0),1);eq(BatchTransfer.scrollDirection(2,-1,-1,1),-1);
 System.out.println("PASS "+n+"/"+n+" scroll direction checks");
 }
}
