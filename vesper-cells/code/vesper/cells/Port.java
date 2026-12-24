package vesper.cells;

import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.*;
import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.item.*;
import net.p3pp3rf1y.sophisticatedstorage.block.IStorageBlock;

@Mod("vespercells")
public final class Port implements ICellHandler {
    public Port(IEventBus bus) {
        StorageCells.addCellHandler(this);
        bus.addListener((FMLCommonSetupEvent e)->e.enqueueWork(()->{
            for(Item i:BuiltInRegistries.ITEM) if(supports(i)) {
                for(var card:java.util.List.of(AEItems.INVERTER_CARD,AEItems.VOID_CARD,AEItems.FUZZY_CARD))
                    Upgrades.add(card.get(),i,1,"vespercells.family");
            }
        }));
    }
    public static boolean supports(Item i) {
        return i instanceof BackpackItem || i instanceof BarrelBlockItem || i instanceof ChestBlockItem;
    }
    public boolean isCell(ItemStack s) {return s!=null && supports(s.getItem());}
    public StorageCell getCellInventory(ItemStack s,ISaveProvider p) {
        return isCell(s)?new Mount(s,p):null;
    }
    static int factor(ItemStack s) {
        return s.getItem() instanceof BlockItem b && b.getBlock() instanceof IStorageBlock block
            ? Math.max(1,block.getBaseStackSizeMultiplier()):1;
    }
    static IStorageWrapper open(ItemStack s,boolean edit) {
        if(s.getItem() instanceof BackpackItem) return BackpackWrapper.fromStack(s);
        var server=ServerLifecycleHooks.getCurrentServer();
        if(server==null) return new StackStorageWrapper(s);
        var view=StackStorageWrapper.fromStack(server.registryAccess(),s);
        if(edit) view.onInit(server.overworld());
        return view;
    }
}
