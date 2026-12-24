package vesper.cells;

import appeng.api.upgrades.*;
import appeng.core.definitions.AEItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.*;
import net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.infinity.InfinityUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankUpgradeItem;
import net.p3pp3rf1y.sophisticatedstorage.block.LimitedBarrelBlock;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;

final class Rack implements IUpgradeInventory {
    private final IUpgradeInventory cards;
    private final ItemStack host;
    private final IStorageWrapper wrapper;
    private final UpgradeHandler modules;
    private final String type;
    Rack(ItemStack stack) {
        host=stack;
        cards=UpgradeInventories.forItem(stack,3);
        wrapper=Port.open(stack,true);
        if(stack.getItem() instanceof BackpackItem && wrapper.getContentsUuid().isEmpty()) {
            var server=net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
            if(server!=null && server.isSameThread() && wrapper instanceof net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper b) b.setContentsUuid(java.util.UUID.randomUUID());
        }
        modules=wrapper.getUpgradeHandler();
        type=stack.getItem() instanceof BackpackItem?"backpack":stack.getItem() instanceof ChestBlockItem?"chest":
            stack.getItem() instanceof BlockItem b && b.getBlock() instanceof LimitedBarrelBlock?"limited_barrel":"barrel";
    }
    public ItemLike getUpgradableItem(){return host.getItem();}
    public int size(){return 3+modules.getSlots();}
    private boolean valid(int i){return i>=0 && i<size();}
    public ItemStack getStackInSlot(int i){
        return !valid(i)?ItemStack.EMPTY:i<3?cards.getStackInSlot(i):modules.getStackInSlot(i-3);
    }
    public int getSlotLimit(int i){return i>=3 && valid(i)?modules.getSlotLimit(i-3):1;}
    public int getInstalledUpgrades(ItemLike target){
        int sum=0;
        for(int i=0;i<size();i++){
            var stack=getStackInSlot(i);
            if(stack.is(target.asItem())) sum+=stack.getCount();
        }
        return sum;
    }
    public int getMaxInstalled(ItemLike target){
        return target.asItem() instanceof IUpgradeItem m?Math.min(modules.getSlots(),m.getUpgradesPerStorage(type)):1;
    }
    public boolean isItemValid(int i,ItemStack input){
        if(!valid(i)) return false;
        if(input.isEmpty()) return true;
        if(i<3) {
            if(!(AEItems.INVERTER_CARD.is(input)||AEItems.VOID_CARD.is(input)||AEItems.FUZZY_CARD.is(input))) return false;
            for(int n=0;n<3;n++) if(n!=i && getStackInSlot(n).is(input.getItem())) return false;
            return true;
        }
        Item item=input.getItem();
        if(!(item instanceof StackUpgradeItem || item instanceof InfinityUpgradeItem || item instanceof TankUpgradeItem)) return false;
        if(!input.is(type.equals("backpack")?net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems.BACKPACK_UPGRADE_TAG:
                net.p3pp3rf1y.sophisticatedstorage.init.ModItems.STORAGE_UPGRADE_TAG)) return false;
        IUpgradeItem upgrade=(IUpgradeItem)item;
        if(getInstalledUpgrades(item)>=upgrade.getUpgradesPerStorage(type)) return false;
        var group=upgrade.getUpgradeGroup();
        int room=upgrade.getUpgradesInGroupPerStorage(type);
        for(int n=3;group!=null && n<size();n++){
            if(getStackInSlot(n).getItem() instanceof IUpgradeItem other && group.equals(other.getUpgradeGroup())) room--;
        }
        return room>0 && upgrade.canAddUpgradeTo(wrapper,input,false,false).successful();
    }
    public ItemStack insertItem(int i,ItemStack input,boolean simulate){
        if(input.isEmpty() || !isItemValid(i,input)) return input;
        return i<3?cards.insertItem(i,input,simulate):modules.insertItem(i-3,input,simulate);
    }
    public ItemStack extractItem(int i,int n,boolean simulate){
        if(n<=0 || !valid(i)) return ItemStack.EMPTY;
        if(i<3) return cards.extractItem(i,n,simulate);
        if(getStackInSlot(i).getItem() instanceof IUpgradeItem u && !u.canRemoveUpgradeFrom(wrapper,false).successful()) return ItemStack.EMPTY;
        return modules.extractItem(i-3,n,simulate);
    }
    public void setItemDirect(int i,ItemStack value){
        if(!valid(i)) return;
        if(i<3) cards.setItemDirect(i,value); else modules.setStackInSlot(i-3,value);
    }
    public boolean isEmpty(){
        for(int i=0;i<size();i++) if(!getStackInSlot(i).isEmpty()) return false;
        return true;
    }
    public void clear(){for(int i=0;i<size();i++) setItemDirect(i,ItemStack.EMPTY);}
    // Both stores own their persistence. Never serialize a second inventory into the workbench.
    public void readFromNBT(CompoundTag n,String key,HolderLookup.Provider registry){}
    public void writeToNBT(CompoundTag n,String key,HolderLookup.Provider registry){}
}
