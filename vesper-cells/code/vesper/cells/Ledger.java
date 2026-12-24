package vesper.cells;

import java.util.*;

/** One ledger per mounted handler. Slot order is deterministic even after holes are reused. */
final class Ledger<K> {
    interface Slots<K> {
        K key(int slot);
        int count(int slot);
        int limit(int slot);
        int write(int slot, K key, int count);
    }
    static final class Group {
        final BitSet members = new BitSet();
        final BitSet writable = new BitSet();
        long total;
    }
    final Map<K,Group> groups = new HashMap<>();
    final BitSet vacant = new BitSet(), dirty = new BitSet();
    final List<K> keys;
    final int[] counts;
    final Slots<K> source;
    long units,capacity;
    int partial;
    private final int[] limits;

    Ledger(Slots<K> source,int size) {
        this.source=source;
        keys=new ArrayList<>(Collections.nCopies(size,null));
        counts=new int[size];
        limits=new int[size];
        dirty.set(0,size);
        sync();
    }
    void sync() {
        for(int i=dirty.nextSetBit(0); i>=0; i=dirty.nextSetBit(i+1)) refresh(i);
    }
    void refresh(int i) {
        dirty.clear(i);
        K next=source.key(i), old=keys.get(i);
        int n=next==null?0:source.count(i);
        int cap=Math.max(0,source.limit(i));
        if(old!=null && old.equals(next) && cap==limits[i]) {
            adjust(i,n,groups.get(old));
            return;
        }
        if(old!=null) {
            Group g=groups.get(old);
            g.total-=counts[i];
            if(g.writable.get(i)) partial--;
            if(!old.equals(next)) {
                g.members.clear(i);
                g.writable.clear(i);
                if(g.members.isEmpty()) groups.remove(old);
            }
        }
        if(next!=null) {
            Group g=groups.computeIfAbsent(next,k->new Group());
            g.members.set(i);
            g.writable.set(i,n<cap);
            if(n<cap) partial++;
            g.total+=n;
        }
        vacant.set(i,next==null);
        keys.set(i,next);
        units+=(long)n-counts[i];
        capacity+=(long)cap-limits[i];
        counts[i]=n;
        limits[i]=cap;
    }
    private void adjust(int i,int n,Group g) {
        int delta=n-counts[i];
        units+=delta;
        g.total+=delta;
        boolean available=n<limits[i];
        if(available!=g.writable.get(i)) {
            partial+=available?1:-1;
            g.writable.set(i,available);
        }
        counts[i]=n;
    }
    int limit(int i){return limits[i];}
    long move(K key,long request,boolean put,boolean commit) {
        if(request<=0) return 0;
        sync();
        Group g=groups.get(key);
        if(!put && (g==null || !commit)) return g==null?0:Math.min(request,g.total);
        long left=request;
        if(g!=null) left=pass(put?g.writable:g.members,key,left,put,commit);
        if(put && left>0) left=pass(vacant,key,left,true,commit);
        return request-left;
    }
    private long pass(BitSet candidates,K k,long left,boolean put,boolean commit) {
        for(int i=candidates.nextSetBit(0); i>=0 && left>0; i=candidates.nextSetBit(i+1)) {
            int before=counts[i];
            int delta=(int)Math.min(left,put?limits[i]-before:before);
            if(delta<=0) continue;
            if(commit) {
                int actual=source.write(i,k,put?before+delta:before-delta);
                if(actual>0 && before>0 && actual==(put?before+delta:before-delta)) {
                    dirty.clear(i);
                    adjust(i,actual,groups.get(k));
                } else refresh(i);
                delta=Math.max(0,Math.min(delta,put?actual-before:before-actual));
            }
            left-=delta;
        }
        return left;
    }
}
