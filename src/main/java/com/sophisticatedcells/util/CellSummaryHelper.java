package com.sophisticatedcells.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import appeng.api.stacks.GenericStack;

import java.util.ArrayList;
import java.util.List;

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

    /** 汇总里内容列表的标签名。 */
    public static final String CONTENT_TAG = "content";

    private CellSummaryHelper() {
    }

    /** 汇总字段（用于比较是否有变化）。 */
    private record Summary(int usedSlots, long totalCount, long fluidAmount, int usedFluidTanks, long maxPerSlot) {
    }

    /** 汇总里最多记录多少条内容用于 tooltip 图标展示。 */
    public static final int MAX_TOOLTIP_CONTENT = 20;

    /** 收集前 {@code limit} 条内容，用于 tooltip 的物品图标。 */
    public static List<GenericStack> collectContent(IStorageWrapper wrapper, int limit) {
        List<GenericStack> content = new ArrayList<>();
        var inv = wrapper.getInventoryHandler();
        for (int slot = 0; slot < inv.getSlots() && content.size() < limit; slot++) {
            ItemStack s = inv.getStackInSlot(slot);
            if (!s.isEmpty()) {
                GenericStack gs = GenericStack.fromItemStack(s.copyWithCount(1));
                if (gs != null) {
                    content.add(gs);
                }
            }
        }
        var fluidHandler = wrapper.getFluidHandler();
        if (fluidHandler.isPresent()) {
            for (int tank = 0; tank < fluidHandler.get().getTanks() && content.size() < limit; tank++) {
                var fs = fluidHandler.get().getFluidInTank(tank);
                if (!fs.isEmpty()) {
                    GenericStack gs = GenericStack.fromFluidStack(fs.copyWithAmount(1));
                    if (gs != null) {
                        content.add(gs);
                    }
                }
            }
        }
        return content;
    }

    /** 读取汇总里记录的内容列表（客户端用）。 */
    public static List<GenericStack> readContent(CompoundTag summary, HolderLookup.Provider registries) {
        List<GenericStack> result = new ArrayList<>();
        ListTag list = summary.getList(CONTENT_TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            try {
                GenericStack gs = GenericStack.readTag(registries, list.getCompound(i));
                if (gs != null) {
                    result.add(gs);
                }
            } catch (Exception ignored) {
                // 单条解析失败时跳过
            }
        }
        return result;
    }

    /** 根据包装器内容计算汇总（槽位只遍历一次，同时统计数量与单槽上限）。 */
    private static Summary compute(ItemStack stack, IStorageWrapper wrapper) {
        var inv = wrapper.getInventoryHandler();
        // 基础倍率必须从方块取：物品态包装器的 getBaseStackSizeMultiplier() 恒为 1
        int baseMultiplier = CellWrapperHelper.getBaseStackSizeMultiplier(stack);

        int usedSlots = 0;
        long totalCount = 0;
        long maxPerSlot = 0;
        for (int slot = 0; slot < inv.getSlots(); slot++) {
            maxPerSlot = Math.max(maxPerSlot, (long) inv.getSlotLimit(slot) * baseMultiplier);
            ItemStack s = inv.getStackInSlot(slot);
            if (!s.isEmpty()) {
                usedSlots++;
                totalCount += s.getCount();
            }
        }

        long fluidAmount = 0;
        int usedFluidTanks = 0;
        var fluidHandler = wrapper.getFluidHandler();
        if (fluidHandler.isPresent()) {
            for (int tank = 0; tank < fluidHandler.get().getTanks(); tank++) {
                var fluidInTank = fluidHandler.get().getFluidInTank(tank);
                if (!fluidInTank.isEmpty()) {
                    usedFluidTanks++;
                    fluidAmount += fluidInTank.getAmount();
                }
            }
        }
        return new Summary(usedSlots, totalCount, fluidAmount, usedFluidTanks, maxPerSlot);
    }

    /** 读取物品上已有的汇总（没有则返回空标签）。 */
    public static CompoundTag read(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return new CompoundTag();
        }
        return data.copyTag().getCompound(ROOT_TAG);
    }

    /**
     * 用给定包装器刷新物品上的汇总；内容未变化时不写入（避免无谓的同步）。
     *
     * @return 是否真的写入了
     */
    public static boolean refresh(ItemStack stack, IStorageWrapper wrapper) {
        Summary summary;
        try {
            summary = compute(stack, wrapper);
        } catch (Exception e) {
            return false;
        }

        CompoundTag old = read(stack);
        // 数字没变、且已经带有内容列表与单槽上限时才跳过；否则补写一次
        if (old.getInt("usedSlots") == summary.usedSlots()
                && old.getLong("totalCount") == summary.totalCount()
                && old.getLong("fluidAmount") == summary.fluidAmount()
                && old.getInt("usedFluidTanks") == summary.usedFluidTanks()
                && old.getLong("maxPerSlot") == summary.maxPerSlot()
                && old.contains(CONTENT_TAG)) {
            return false;
        }

        CompoundTag summaryTag = new CompoundTag();
        summaryTag.putInt("usedSlots", summary.usedSlots());
        summaryTag.putLong("totalCount", summary.totalCount());
        summaryTag.putLong("fluidAmount", summary.fluidAmount());
        summaryTag.putInt("usedFluidTanks", summary.usedFluidTanks());
        summaryTag.putLong("maxPerSlot", summary.maxPerSlot());
        writeContent(summaryTag, wrapper);

        CustomData existing = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = existing != null ? existing.copyTag() : new CompoundTag();
        tag.put(ROOT_TAG, summaryTag);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return true;
    }

    /** 把内容列表写进汇总（供客户端绘制 tooltip 图标）。 */
    private static void writeContent(CompoundTag summaryTag, IStorageWrapper wrapper) {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        var registries = server.registryAccess();
        ListTag list = new ListTag();
        for (GenericStack gs : collectContent(wrapper, MAX_TOOLTIP_CONTENT)) {
            try {
                list.add(GenericStack.writeTag(registries, gs));
            } catch (Exception ignored) {
                // 单条写入失败时跳过
            }
        }
        summaryTag.put(CONTENT_TAG, list);
    }

    /** 自动获取包装器并刷新汇总（异常时静默跳过）。 */
    public static void refresh(ItemStack stack) {
        if (!CellWrapperHelper.isContainer(stack)) {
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
