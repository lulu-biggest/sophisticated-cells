package com.sophisticatedcells.util;

import com.sophisticatedcells.CellSummaryTicker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.ItemContentsStorage;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StackStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem;

/** 仅对已经脱离活动元件的单件箱桶，回收默认空库存。不能根据状态灯或提示数字删除库存。 */
public final class EmptyStorageReset {
    private EmptyStorageReset() {
    }

    public static boolean tryReset(ItemStack stack) {
        if (stack.getCount() != 1 || !CellWrapperHelper.isStorageBlock(stack)
                || !CellSummaryTicker.onServerThread()) return false;
        var id = CellWrapperHelper.storageId(stack);
        if (id == null || stack.getTagElement("BlockEntityTag") != null
                || StorageBlockEntity.hasLinkedStorageEndpoint(stack) || StorageBlockItem.isLocked(stack)
                || WoodStorageBlockItem.isPacked(stack) || ChestBlockItem.isDoubleChest(stack)) return false;
        var summary = CellSummaryHelper.read(stack);
        if (!summary.hasUUID("createdStorage") || !id.equals(summary.getUUID("createdStorage"))
                || summary.getInt("usedSlots") != 0 || summary.getInt("usedFluidTanks") != 0) return false;
        if (CellData.hasCards(stack)) return false;
        int slots = StorageBlockItem.getDefaultNumberOfInventorySlots(stack);
        int upgrades = StorageBlockItem.getDefaultNumberOfUpgradeSlots(stack);
        if (slots <= 0 || summary.getInt("totalSlots") != slots
                || StorageBlockItem.getNumberOfInventorySlots(stack.copy()) != slots
                || StorageBlockItem.getNumberOfUpgradeSlots(stack.copy()) != upgrades) return false;

        var storage = ItemContentsStorage.get();
        var raw = storage.getStorageContents(id).orElse(null);
        if (raw == null) return false;
        var expected = defaultEmptyRecord(slots);
        if (!raw.equals(expected)) return false;

        // 还要核实尚未落盘的包装器，不能仅靠持久化记录推断没有升级、记忆槽或流体。
        var wrapper = (StackStorageWrapper) CellWrapperHelper.getWrapperForRead(stack);
        if (wrapper == null || !id.equals(wrapper.getContentsUuid().orElse(null))
                || !InventoryHelper.isEmpty(wrapper.getInventoryHandler())
                || !InventoryHelper.isEmpty(wrapper.getUpgradeHandler())
                || !wrapper.getSettingsHandler().getNbt().isEmpty()
                || wrapper.getFluidHandler().isPresent() || wrapper.getEnergyStorage().isPresent()
                || !raw.equals(expected)) return false;

        // 当前 ItemStack 的 Forge 能力会被复用，回收身份时也要释放旧处理器。
        wrapper.setContentsUuid(null);
        wrapper.onContentsNbtUpdated();
        stack.removeTagKey("uuid");
        stack.removeTagKey("numberOfInventorySlots");
        stack.removeTagKey("numberOfUpgradeSlots");
        CellSummaryHelper.normalizeEmptyStorage(stack);
        storage.removeStorageContents(id);
        return true;
    }

    /** 精妙默认空箱只包含空物品表与默认分区。任何额外字段（包括未知模组数据）均不匹配。 */
    private static CompoundTag defaultEmptyRecord(int slots) {
        var inventory = new CompoundTag();
        inventory.putInt("Size", slots);
        inventory.put("Items", new ListTag());
        var parts = new ListTag();
        parts.add(StringTag.valueOf("default"));
        var partitioner = new CompoundTag();
        partitioner.putIntArray("baseIndexes", new int[]{0});
        partitioner.put("inventoryPartNames", parts);
        var contents = new CompoundTag();
        contents.put("inventory", inventory);
        contents.put("partitioner", partitioner);
        var wrapper = new CompoundTag();
        wrapper.put("contents", contents);
        var record = new CompoundTag();
        record.put("storageWrapper", wrapper);
        return record;
    }
}