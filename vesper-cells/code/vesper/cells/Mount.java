package vesper.cells;

import appeng.api.config.*;
import appeng.api.ids.AEComponents;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.cells.*;
import appeng.core.definitions.AEItems;
import appeng.items.contents.CellConfig;
import appeng.util.prioritylist.IPartitionList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.p3pp3rf1y.sophisticatedcore.api.*;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.infinity.InfinityUpgradeItem;

final class Mount implements StorageCell {
    final ItemStack host;
    private final ISaveProvider storage;
    private final int multiplier;
    private IStorageWrapper view;
    private InventoryHandler items;
    private Ledger<AEItemKey> index;
    private int base;
    private boolean infinite;
    private IPartitionList filter;
    private IncludeExclude policy;
    private boolean partitioned,overflow;
    private ItemContainerContents cards;

    Mount(ItemStack host,ISaveProvider storage) {
        this.host=host;
        this.storage=storage;
        multiplier=Port.factor(host);
    }
    public Component getDescription(){return host.getHoverName();}
    public double getIdleDrain(){return 0;}
    public boolean canFitInsideCell(){return true;}

    private void prepare() {
        if(view==null) view=Port.open(host,false);
        InventoryHandler current=view.getInventoryHandler();
        if(items!=current || index==null || index.counts.length!=current.getSlots() || base!=current.getBaseSlotLimit()) {
            items=current;
            base=current.getBaseSlotLimit();
            var upgrades=view.getUpgradeHandler();
            infinite=false;
            for(int n=0;n<upgrades.getSlots();n++)
                if(upgrades.getStackInSlot(n).getItem() instanceof InfinityUpgradeItem) infinite=true;
            index=new Ledger<>(new Adapter(current,multiplier),current.getSlots());
            ((Changes)current).vesper$watch(index.dirty);
        }
        index.sync();
    }
    private record Adapter(InventoryHandler handler,int factor) implements Ledger.Slots<AEItemKey> {
        public AEItemKey key(int i) {
            var s=handler.getStackInSlot(i);
            return s.isEmpty()?null:AEItemKey.of(s);
        }
        public int count(int i){return handler.getStackInSlot(i).getCount();}
        public int limit(int i){return (int)Math.min(Integer.MAX_VALUE,(long)factor*handler.getSlotLimit(i));}
        public int write(int i,AEItemKey k,int count) {
            var previous=handler.getStackInSlot(i);
            if(!previous.isEmpty() && !k.matches(previous)) return previous.getCount();
            handler.setStackInSlot(i,count==0?ItemStack.EMPTY:previous.isEmpty()?k.toStack(count):previous.copyWithCount(count));
            var now=handler.getStackInSlot(i);
            return now.isEmpty()?0:now.getCount();
        }
    }
    // Native bulk update saves NBT once. Custom partitions must use their own per-slot hooks.
    private long batch(AEItemKey key,long n,boolean put,Ledger.Group group) {
        if(!put && group==null) return 0;
        var updates=new java.util.LinkedHashMap<Integer,ItemStack>();
        long left=n;
        for(int stage=0;stage<(put?2:1) && left>0;stage++){
            if(stage==0 && group==null) continue;
            var bits=stage==1?index.vacant:put?group.writable:group.members;
            for(int i=bits.nextSetBit(0);i>=0 && left>0;i=bits.nextSetBit(i+1)){
                int before=index.counts[i];
                int diff=(int)Math.min(left,put?index.limit(i)-before:before);
                if(diff<=0) continue;
                if(items.getInventoryPartitioner().getPartBySlot(i).getClass()!=
                    net.p3pp3rf1y.sophisticatedcore.inventory.IInventoryPartHandler.Default.class)
                    return index.move(key,n,put,true);
                int after=put?before+diff:before-diff;
                var old=items.getStackInSlot(i);
                if(old.getCount()!=before || (before>0 && !key.matches(old))) {
                    index.refresh(i);
                    return 0;
                }
                updates.put(i,after==0?ItemStack.EMPTY:before==0?key.toStack(after):old.copyWithCount(after));
                left-=diff;
            }
        }
        if(updates.isEmpty()) return 0;
        if(updates.size()==1) updates.forEach(items::setStackInSlot);
        else items.setSlotStacks(updates,updates.keySet());
        for(int slot:updates.keySet()) index.refresh(slot);
        return n-left;
    }

    private boolean accepts(AEKey key) {
        var installed=host.get(AEComponents.UPGRADES);
        if(filter==null || installed!=cards) {
            cards=installed;
            policy=IncludeExclude.WHITELIST;
            overflow=false;
            var builder=IPartitionList.builder();
            if(cards!=null) for(var card:cards.nonEmptyItems()) {
                if(AEItems.INVERTER_CARD.is(card)) policy=IncludeExclude.BLACKLIST;
                if(AEItems.VOID_CARD.is(card)) overflow=true;
                if(AEItems.FUZZY_CARD.is(card))
                    builder.fuzzyMode(host.getOrDefault(AEComponents.STORAGE_CELL_FUZZY_MODE,FuzzyMode.IGNORE_ALL));
            }
            var set=CellConfig.create(host).keySet();
            partitioned=!set.isEmpty();
            builder.addAll(set);
            filter=builder.build();
        }
        return filter.matchesFilter(key,policy);
    }

    public long insert(AEKey k,long n,Actionable a,IActionSource src){return transfer(k,n,a,true);}
    public long extract(AEKey k,long n,Actionable a,IActionSource src){return transfer(k,n,a,false);}

    private long transfer(AEKey key,long amount,Actionable mode,boolean put) {
        if(amount<1 || (put && !accepts(key))) return 0;
        prepare();
        boolean voidable=put && overflow;
        boolean known=partitioned || (voidable && !index.vacant.isEmpty());
        long result;
        if(key instanceof AEItemKey k) {
            var group=index.groups.get(k);
            known|=group!=null;
            if(infinite && group!=null) {
                for(int i=group.members.nextSetBit(0);i>=0;i=group.members.nextSetBit(i+1))
                    if(items.isInfinite(i) && put) return amount;
            }
            if(infinite && !put) {
                if(group==null) return 0;
                result=0;
                for(int i=group.members.nextSetBit(0);i>=0 && result<amount;i=group.members.nextSetBit(i+1)) {
                    int count=(int)Math.min(Integer.MAX_VALUE,amount-result);
                    result+=items.extractItem(i,count,mode.isSimulate()).getCount();
                    if(!mode.isSimulate()) index.refresh(i);
                }
            } else if(!infinite && !mode.isSimulate() && amount>=128)
                result=batch(k,amount,put,group);
            else result=index.move(k,amount,put,!mode.isSimulate());
        } else if(key instanceof AEFluidKey k) {
            var tanks=view.getFluidHandler().orElse(null);
            result=0;
            if(tanks!=null) {
                if(voidable && !known) for(int i=0;i<tanks.getTanks();i++) {
                    var fluid=tanks.getFluidInTank(i);
                    if(!fluid.isEmpty() && k.matches(fluid)) {known=true;break;}
                }
                var batch=k.toStack((int)Math.min(amount,Integer.MAX_VALUE));
                result=put?tanks.fill(batch,mode.getFluidAction(),false):tanks.drain(batch,mode.getFluidAction(),false).getAmount();
            }
        } else return 0;
        if(result>0 && !mode.isSimulate()) {
            Snapshot.queue(this);
            if(storage!=null) storage.saveChanges();
        }
        return voidable && known?amount:result;
    }

    public void getAvailableStacks(KeyCounter dest) {
        prepare();
        index.groups.forEach((key,group)->dest.add(key,group.total));
        var fluid=view.getFluidHandler().orElse(null);
        if(fluid!=null) for(int i=0;i<fluid.getTanks();i++) {
            var stack=fluid.getFluidInTank(i);
            if(!stack.isEmpty()) dest.add(AEFluidKey.of(stack),stack.getAmount());
        }
    }
    public CellState getStatus() {
        prepare();
        if(infinite) return CellState.EMPTY;
        boolean occupied=index.units!=0, room=!index.vacant.isEmpty();
        var fluid=view.getFluidHandler().orElse(null);
        if(fluid!=null) for(int i=0;i<fluid.getTanks();i++) {
            var f=fluid.getFluidInTank(i);
            occupied|=!f.isEmpty();
            room|=f.getAmount()<fluid.getTankCapacity(i);
        }
        if(!occupied) return CellState.EMPTY;
        if(room) return CellState.NOT_EMPTY;
        return index.partial==0?CellState.FULL:CellState.TYPES_FULL;
    }
    public void persist() {
        if(view==null) return;
        prepare();
        Snapshot.write(host,view,index);
    }
}
