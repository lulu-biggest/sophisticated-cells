package com.sophisticatedcells;

import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.ICellHandler;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import com.sophisticatedcells.cell.SophisticatedStorageCell;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedstorage.item.BarrelBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;

/**
 * 把精妙存储的箱子/木桶/背包物品注册到 AE2 的元件注册表 {@link StorageCells}，
 * 使它们能被 ME 驱动器识别为存储元件。
 */
public class SophisticatedCellHandler implements ICellHandler {

    public static void register() {
        StorageCells.addCellHandler(new SophisticatedCellHandler());
    }

    @Override
    public boolean isCell(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return stack.getItem() instanceof ChestBlockItem
                || stack.getItem() instanceof BarrelBlockItem
                || stack.getItem() instanceof BackpackItem;
    }

    @Override
    public StorageCell getCellInventory(ItemStack stack, ISaveProvider saveProvider) {
        // 必须自己判断！AE2 的 StorageCells.getCellInventory 会遍历所有 handler
        // 并采用第一个返回非 null 的结果（不调用 isCell），
        // 若此处不判断就会抢占其它模组（含 AE2 自身）的存储元件。
        if (!isCell(stack)) {
            return null;
        }
        return new SophisticatedStorageCell(stack, saveProvider);
    }
}
