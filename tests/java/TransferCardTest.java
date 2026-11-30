package local.shiftflow.demo;
public final class TransferCardTest{
 public static void main(String[] args){
 int count=0;
 for(int mask=0;mask<16;mask++){
  boolean card=(mask&1)!=0,click=(mask&2)!=0,visible=(mask&4)!=0,nested=(mask&8)!=0;
  if(BatchTransfer.outerBatchCandidate(card,click,visible,nested)!=(mask==7))throw new AssertionError("candidate "+mask);
  count++;
 }
 System.out.println("PASS "+count+"/"+count+" outer card classification checks");
 }
}