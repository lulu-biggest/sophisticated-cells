package vesper.cells;
import java.util.*;
public final class LedgerTest implements Ledger.Slots<Integer> {
 final Integer[] keys=new Integer[108];
 final int[] counts=new int[108];
 public Integer key(int i){return keys[i];}
 public int count(int i){return counts[i];}
 public int limit(int i){return i%8==0?Integer.MAX_VALUE:64<<(i%7);}
 public int write(int i,Integer k,int n){keys[i]=n==0?null:k;return counts[i]=n;}
 long reference(int k,long n,boolean put,boolean commit){
  long left=n;
  for(int pass=0;pass<(put?2:1);pass++)for(int i=0;i<keys.length && left>0;i++){
   if(pass==0?!Objects.equals(k,keys[i]):keys[i]!=null)continue;
   int delta=(int)Math.min(left,put?limit(i)-counts[i]:counts[i]);
   if(commit)write(i,k,put?counts[i]+delta:counts[i]-delta);
   left-=delta;
  }
  return n-left;
 }
 public static void main(String[] args){
  Random rng=new Random(73);
  var store=new LedgerTest();
  var baseline=new LedgerTest();
  Ledger<Integer> ledger=new Ledger<>(store,108);
  for(int step=0;step<200000;step++){
   if(step%31==0){
    int slot=rng.nextInt(108),k=rng.nextInt(48),v=rng.nextInt(65);
    baseline.write(slot,k,v);store.write(slot,k,v);
    ledger.dirty.set(slot);
   }
   int key=rng.nextInt(48);
   long amount=switch(step%13){case 0->Long.MAX_VALUE;case 1->0;case 2->2147483648L;default->rng.nextInt(5000);};
   boolean put=rng.nextBoolean(),commit=rng.nextBoolean();
   long x=baseline.reference(key,amount,put,commit),y=ledger.move(key,amount,put,commit);
   ledger.sync();
   if(x!=y||!Arrays.equals(store.keys,baseline.keys)||!Arrays.equals(store.counts,baseline.counts))
    throw new AssertionError(step+" "+x+" "+y);
   long units=0;int partial=0;
   for(int i=0;i<108;i++){
    if((store.counts[i]==0)!=ledger.vacant.get(i))throw new AssertionError(step);
    units+=store.counts[i];
    if(store.counts[i]>0 && store.counts[i]<store.limit(i))partial++;
   }
   if(units!=ledger.units||partial!=ledger.partial)throw new AssertionError(step);
  }
  System.out.println("PASS 200000 operations, 108 slots, 48 keys, seed 73");
 }
}
