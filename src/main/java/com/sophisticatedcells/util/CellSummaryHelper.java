package com.sophisticatedcells.util;

import appeng.api.config.FuzzyMode;
import appeng.api.ids.AEComponents;
import appeng.api.stacks.GenericStack;
import com.sophisticatedcells.cell.CellItemIndex;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import org.jetbrains.annotations.Nullable;

/**
 * 元件悬浮提示用的「内容汇总」读写。
 *
 * <p>箱子/木桶的真实内容在服务端 {@code ItemContentsStorage}（按 UUID 键控），
 * 客户端悬浮提示读不到；背包在驱动器里时 NBT 也不会实时同步。
 * 因此这里把已用槽位/数量/流体量写进物品的 {@code CUSTOM_DATA}，由客户端读取。</p>
 */
public final class CellSummaryHelper {

    /** CUSTOM_DATA 里的根标签名。 */
    public static final String ROOT_TAG = "sophisticated_cells";

    private CellSummaryHelper() {
    }

    /** 同一次扫描获取分子与分母。即使库存为空，也要明确同步零值。 */
    public record Summary(int usedSlots, int totalSlots, long totalCount, long capacity, long maxPerSlot,
                          int usedFluidTanks, int totalTanks, long fluidAmount, long fluidCapacity) {
        private CompoundTag toTag() {
            var tag = new CompoundTag();
            tag.putInt("usedSlots", usedSlots);
            tag.putInt("totalSlots", totalSlots);
            tag.putLong("totalCount", totalCount);
            tag.putLong("capacity", capacity);
            tag.putLong("maxPerSlot", maxPerSlot);
            tag.putInt("usedFluidTanks", usedFluidTanks);
            tag.putInt("totalTanks", totalTanks);
            tag.putLong("fluidAmount", fluidAmount);
            tag.putLong("fluidCapacity", fluidCapacity);
            return tag;
        }

        private static Summary fromTag(CompoundTag tag) {
            return new Summary(tag.getInt("usedSlots"), tag.getInt("totalSlots"), tag.getLong("totalCount"),
                    tag.getLong("capacity"), tag.getLong("maxPerSlot"), tag.getInt("usedFluidTanks"),
                    tag.getInt("totalTanks"), tag.getLong("fluidAmount"), tag.getLong("fluidCapacity"));
        }
    }

    private static Summary compute(ItemStack stack, IStorageWrapper wrapper) {
        var inv = wrapper.getInventoryHandler();
        int slots = inv.getSlots();
        int multiplier = CellWrapperHelper.getBaseStackSizeMultiplier(stack);
        int usedSlots = 0;
        long count = 0;
        long capacity = 0;
        long maxPerSlot = 0;
        // 普通玩家背包不主动建索引，只复用已打开元件的增量统计。
        var index = CellItemIndex.get(inv, multiplier, false);
        if (index != null) {
            usedSlots = index.usedSlots();
            count = index.totalCount();
            maxPerSlot = index.slotLimit();
            capacity = maxPerSlot * slots;
        } else {
            for (int i = 0; i < slots; i++) {
                long limit = (long) inv.getSlotLimit(i) * multiplier;
                capacity += limit;
                maxPerSlot = Math.max(maxPerSlot, limit);
                var item = inv.getStackInSlot(i);
                if (!item.isEmpty()) {
                    usedSlots++;
                    count += item.getCount();
                }
            }
        }
        var fluids = wrapper.getFluidHandler().orElse(null);
        int tanks = fluids == null ? 0 : fluids.getTanks();
        int usedTanks = 0;
        long amount = 0;
        long fluidCapacity = 0;
        for (int i = 0; i < tanks; i++) {
            fluidCapacity += fluids.getTankCapacity(i);
            var fluid = fluids.getFluidInTank(i);
            if (!fluid.isEmpty()) {
                usedTanks++;
                amount += fluid.getAmount();
            }
        }
        return new Summary(usedSlots, slots, count, capacity, maxPerSlot, usedTanks, tanks, amount, fluidCapacity);
    }

    public static CompoundTag read(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(ROOT_TAG)) return new CompoundTag();
        return data.copyTag().getCompound(ROOT_TAG);
    }

    /** 本地精妙库存可能是上次按 Shift 时的缓存，不能用它覆盖服务端给出的零值。 */
    @Nullable
    public static Summary snapshot(ItemStack stack) {
        var tag = read(stack);
        return tag.getInt("totalSlots") > 0 ? Summary.fromTag(tag) : null;
    }

    public static Summary forTooltip(ItemStack stack, IStorageWrapper wrapper) {
        Summary saved = snapshot(stack);
        return saved != null ? saved : compute(stack, wrapper);
    }

    /** 只回收本模组在首次实际写入时分配的身份，不能接管精妙或其他模组已有的存储。 */
    static void markCreated(ItemStack stack) {
        var id = stack.get(ModCoreDataComponents.STORAGE_UUID);
        if (id == null) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            var data = new CompoundTag();
            data.putUUID("createdStorage", id);
            tag.put(ROOT_TAG, data);
        });
    }

    /** 不同步物品明细；Shift 预览仍走精妙自身的内容同步协议。 */
    public static boolean refresh(ItemStack stack, IStorageWrapper wrapper) {
        if (stack.getCount() != 1 || CellWrapperHelper.isUninitializedStorage(stack)) return false;
        Summary summary;
        try {
            summary = compute(stack, wrapper);
        } catch (RuntimeException e) {
            return false;
        }
        var old = read(stack);
        if (summary.totalSlots() <= 0 || summary.equals(Summary.fromTag(old))) return false;
        var updated = summary.toTag();
        if (old.hasUUID("createdStorage")) updated.putUUID("createdStorage", old.getUUID("createdStorage"));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(ROOT_TAG, updated));
        return true;
    }

    /** 只读分区标记，避免为了判空创建带写回监听器的工作台库存。 */
    public static boolean hasPartition(ItemStack stack) {
        return hasPartition(stack.getComponents());
    }

    public static boolean hasPartition(DataComponentMap components) {
        var config = components.get(AEComponents.STORAGE_CELL_CONFIG_INV);
        if (config != null) {
            for (GenericStack entry : config) {
                if (entry != null) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * AE2 清空分区后可能留下 63 个 null，卸下最后一张卡后也可能留下空组件。
     * 只清理没有存储身份的箱桶，不动 UUID、精妙设置和其他模组的自定义数据。
     * @return 是否为无需读取真实库存的空箱桶
     */
    public static boolean normalizeEmptyStorage(ItemStack stack) {
        if (!CellWrapperHelper.isUninitializedStorage(stack)) {
            return false;
        }
        if (stack.has(AEComponents.STORAGE_CELL_CONFIG_INV) && !hasPartition(stack)) {
            stack.remove(AEComponents.STORAGE_CELL_CONFIG_INV);
        }
        var cards = stack.get(AEComponents.UPGRADES);
        if (cards != null && !cards.nonEmptyItems().iterator().hasNext()) {
            stack.remove(AEComponents.UPGRADES);
        }
        if (stack.get(AEComponents.STORAGE_CELL_FUZZY_MODE) == FuzzyMode.IGNORE_ALL) {
            stack.remove(AEComponents.STORAGE_CELL_FUZZY_MODE);
        }
        var custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom != null && custom.contains(ROOT_TAG)) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(ROOT_TAG));
        }
        return true;
    }

    /** 自动获取包装器并刷新汇总（异常时静默跳过）。 */
    public static void refresh(ItemStack stack) {
        if (!CellWrapperHelper.isContainer(stack)) {
            return;
        }
        if (normalizeEmptyStorage(stack) || stack.getCount() != 1
                || !stack.has(ModCoreDataComponents.STORAGE_UUID)) {
            return;
        }
        try {
            // 只读路径：不调用 onInit，避免重置共享缓存实例的 slotTracker
            IStorageWrapper wrapper = CellWrapperHelper.getWrapperForRead(stack);
            if (wrapper.getInventoryHandler().getSlots() <= 0) {
                // 槽数异常（未初始化）时才回退到完整初始化
                wrapper = CellWrapperHelper.getWrapper(stack);
            }
            refresh(stack, wrapper);
        } catch (Exception ignored) {
            // 数据损坏或未初始化时跳过
        }
    }
}
