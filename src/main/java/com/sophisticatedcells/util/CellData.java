package com.sophisticatedcells.util;

import appeng.api.config.FuzzyMode;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.util.ConfigInventory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Forge 1.20 的精妙升级本身也使用 upgrades。AE2 配置使用独立子标签，与容量汇总分开。 */
public final class CellData {
    public static final String KEY = "sophisticated_cells_config";
    private static final String PARTITION = "partition";
    private static final String CARDS = "cards";
    private static final String MODE = "fuzzyMode";

    private CellData() {}

    /** 只读；写入时整体替换，方便网络按引用判断过滤器是否失效。 */
    @org.jetbrains.annotations.Nullable
    public static CompoundTag read(ItemStack stack) {
        return stack.getTagElement(KEY);
    }

    private static CompoundTag copy(ItemStack stack) {
        var tag = read(stack);
        return tag == null ? new CompoundTag() : tag.copy();
    }

    public static void set(ItemStack stack, CompoundTag config) {
        if (stack.getCount() != 1) return;
        if (config.isEmpty()) stack.removeTagKey(KEY);
        else stack.addTagElement(KEY, config);
    }

    public static FuzzyMode mode(ItemStack stack) {
        var tag = read(stack);
        if (tag != null && tag.contains(MODE)) {
            try {
                return FuzzyMode.valueOf(tag.getString(MODE));
            } catch (IllegalArgumentException ignored) {
                // 未知值与未指定时一致。
            }
        }
        return FuzzyMode.IGNORE_ALL;
    }

    public static void setMode(ItemStack stack, FuzzyMode mode) {
        var tag = copy(stack);
        if (mode == FuzzyMode.IGNORE_ALL) tag.remove(MODE);
        else tag.putString(MODE, mode.name());
        set(stack, tag);
    }

    public static boolean hasPartition(ItemStack stack) {
        var tag = read(stack);
        return tag != null && tag.contains(PARTITION);
    }

    public static ConfigInventory partition(ItemStack stack) {
        return new Partition(stack).inventory;
    }

    private static final class Partition {
        private final ItemStack stack;
        private final ConfigInventory inventory = ConfigInventory.configTypes(63, this::save);
        private boolean ready;

        private Partition(ItemStack stack) {
            this.stack = stack;
            var tag = read(stack);
            if (tag != null) inventory.readFromChildTag(tag, PARTITION);
            ready = true;
        }

        private void save() {
            if (!ready || stack.getCount() != 1) return;
            var tag = copy(stack);
            inventory.writeToChildTag(tag, PARTITION);
            set(stack, tag);
        }
    }

    public static boolean hasCards(ItemStack stack) {
        var tag = read(stack);
        return tag != null && tag.contains(CARDS);
    }

    public static IUpgradeInventory cards(ItemStack stack) {
        // AE2 的 forItem 会在构造时创建根标签，只允许它操作代理，避免空箱不可堆叠。
        var inventory = UpgradeInventories.forItem(new ItemStack(stack.getItem()), 3);
        var tag = read(stack);
        if (tag != null) inventory.readFromNBT(tag, CARDS);
        return inventory;
    }

    public static void saveCards(ItemStack stack, IUpgradeInventory inventory) {
        var tag = copy(stack);
        inventory.writeToNBT(tag, CARDS);
        set(stack, tag);
    }
}