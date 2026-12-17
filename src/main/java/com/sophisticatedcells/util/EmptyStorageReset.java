package com.sophisticatedcells.util;

import appeng.api.ids.AEComponents;
import com.sophisticatedcells.CellSummaryTicker;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.StorageWrapperRepository;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.ItemContentsStorage;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.init.ModDataComponents;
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
        var id = stack.get(ModCoreDataComponents.STORAGE_UUID);
        if (id == null || stack.has(DataComponents.BLOCK_ENTITY_DATA)
                || stack.has(ModDataComponents.SLOT_COLORS) || stack.has(ModDataComponents.FIRST_INVENTORY_SLOT)
                || StorageBlockEntity.hasLinkedStorageEndpoint(stack) || StorageBlockItem.isLocked(stack)
                || WoodStorageBlockItem.isPacked(stack) || ChestBlockItem.isDoubleChest(stack)) return false;
        var custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null || custom.contains("uuid") || custom.contains("BlockEntityTag")) return false;
        var summary = CellSummaryHelper.read(stack);
        if (!summary.hasUUID("createdStorage") || !id.equals(summary.getUUID("createdStorage"))
                || summary.getInt("usedSlots") != 0 || summary.getInt("usedFluidTanks") != 0) return false;
        var cards = stack.get(AEComponents.UPGRADES);
        if (cards != null && cards.nonEmptyItems().iterator().hasNext()) return false;

        int slots = StorageBlockItem.getDefaultNumberOfInventorySlots(stack);
        int upgrades = StorageBlockItem.getDefaultNumberOfUpgradeSlots(stack);
        if (slots <= 0 || summary.getInt("totalSlots") != slots
                || stack.getOrDefault(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS, slots) != slots
                || stack.getOrDefault(ModCoreDataComponents.NUMBER_OF_UPGRADE_SLOTS, upgrades) != upgrades) return false;

        var storage = ItemContentsStorage.get();
        var raw = storage.getStorageContents(id).orElse(null);
        if (raw == null) return false;
        var expected = defaultEmptyRecord(slots);
        if (!raw.equals(expected)) return false;

        // 还要核实尚未落盘的包装器，不能仅靠持久化记录推断没有升级、记忆槽或流体。
        var wrapper = StorageWrapperRepository.getExistingStorageWrapper(stack, StackStorageWrapper.class).orElse(null);
        if (wrapper == null || !id.equals(wrapper.getContentsUuid().orElse(null))
                || !InventoryHelper.isEmpty(wrapper.getInventoryHandler())
                || !InventoryHelper.isEmpty(wrapper.getUpgradeHandler())
                || !wrapper.getSettingsHandler().getNbt().isEmpty()
                || wrapper.getFluidHandler().isPresent() || wrapper.getEnergyStorage().isPresent()
                || !raw.equals(expected)) return false;

        // UUID 缓存与 ItemStack 实例缓存是两份；只清 UUID 会让原物品重用旧包装器。
        stack.remove(ModCoreDataComponents.STORAGE_UUID);
        stack.remove(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS);
        stack.remove(ModCoreDataComponents.NUMBER_OF_UPGRADE_SLOTS);
        CellSummaryHelper.normalizeEmptyStorage(stack);
        StorageWrapperRepository.removeStorageWrapper(id, wrapper);
        StorageWrapperRepository.setStorageWrapper(stack, new StackStorageWrapper(stack));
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
