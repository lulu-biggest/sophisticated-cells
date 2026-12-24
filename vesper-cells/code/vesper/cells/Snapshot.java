package vesper.cells;

import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.*;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;

@EventBusSubscriber(modid="vespercells")
public final class Snapshot {
    private static final Set<Mount> pending=new HashSet<>();
    static void queue(Mount m) {
        var s=ServerLifecycleHooks.getCurrentServer();
        if(s!=null && s.isSameThread()) pending.add(m);
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post e) {
        if(pending.isEmpty()) return;
        var todo=pending.toArray(Mount[]::new);
        pending.clear();
        for(var mount:todo) mount.persist();
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){pending.clear();}
    @SubscribeEvent public static void carry(PlayerTickEvent.Post e) {
        var player=e.getEntity();
        if(player.level().isClientSide || (player.tickCount+player.getId())%10!=0) return;
        var bag=player.getInventory();
        for(int i=0;i<bag.getContainerSize();i++) {
            var stack=bag.getItem(i);
            if(Port.supports(stack.getItem()) && !(stack.getItem() instanceof BackpackItem))
                write(stack,Port.open(stack,false),null);
        }
    }
    static CompoundTag measure(ItemStack stack,IStorageWrapper view,Ledger<?> ledger) {
        var inv=view.getInventoryHandler();
        int slots=inv.getSlots(),used=0;
        long cap=0,units=0;
        if(ledger==null) {
            int factor=Port.factor(stack);
            for(int i=0;i<slots;i++) {
                cap+=Math.min(Integer.MAX_VALUE,(long)factor*inv.getSlotLimit(i));
                var s=inv.getStackInSlot(i);
                if(!s.isEmpty()){used++; units+=s.getCount();}
            }
        } else {
            used=slots-ledger.vacant.cardinality();
            units=ledger.units;
            cap=ledger.capacity;
        }
        var tag=new CompoundTag();
        tag.putLong("items",units);
        tag.putLong("limit",cap);
        tag.putInt("used",used);
        tag.putInt("slots",slots);
        var fluid=view.getFluidHandler().orElse(null);
        if(fluid!=null) {
            long liquid=0,space=0;
            int filled=0;
            for(int i=0;i<fluid.getTanks();i++){
                var f=fluid.getFluidInTank(i);
                if(!f.isEmpty()) filled++;
                liquid+=f.getAmount();
                space+=fluid.getTankCapacity(i);
            }
            tag.putInt("tanks",fluid.getTanks());
            tag.putInt("filled",filled);
            tag.putLong("mb",liquid);
            tag.putLong("volume",space);
        }
        return tag;
    }
    static void write(ItemStack s,IStorageWrapper view,Ledger<?> ledger) {
        var tag=measure(s,view,ledger);
        if(tag.getInt("slots")==0) return;
        var root=s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(tag.equals(root.get("vespercells"))) return;
        root.put("vespercells",tag);
        s.set(DataComponents.CUSTOM_DATA,CustomData.of(root));
    }
}
