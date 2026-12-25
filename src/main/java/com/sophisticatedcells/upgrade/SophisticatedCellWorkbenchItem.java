package com.sophisticatedcells.upgrade;

import appeng.api.config.FuzzyMode;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.util.ConfigInventory;
import com.sophisticatedcells.util.CellData;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 合成的 {@link ICellWorkbenchItem}：让精妙容器物品能被 AE2 元件工作台识别与编辑升级。
 *
 * <p>因为容器物品类（精妙的）不实现 {@link ICellWorkbenchItem}，这里用一个持有物品栈的
 * 适配器，在 {@code CellWorkbenchBlockEntity#getCell()} 里通过 mixin 返回它。</p>
 */
public final class SophisticatedCellWorkbenchItem implements ICellWorkbenchItem {

    private final ItemStack stack;

    public SophisticatedCellWorkbenchItem(ItemStack stack) {
        this.stack = stack;
    }

    @Override
    public Item asItem() {
        return stack.getItem();
    }

    @Override
    public boolean isEditable(ItemStack stack) {
        return stack.getCount() == 1;
    }

    @Override
    public ConfigInventory getConfigInventory(ItemStack stack) {
        return isEditable(stack) ? CellData.partition(stack) : ConfigInventory.EMPTY_TYPES;
    }

    @Override
    public FuzzyMode getFuzzyMode(ItemStack stack) {
        return CellData.mode(stack);
    }

    @Override
    public void setFuzzyMode(ItemStack stack, FuzzyMode mode) {
        if (isEditable(stack)) CellData.setMode(stack, mode);
    }

    @Override
    public IUpgradeInventory getUpgrades(ItemStack stack) {
        if (!isEditable(stack)) {
            return UpgradeInventories.empty();
        }
        try {
            return CellWrapperHelper.getUpgradeInventory(stack);
        } catch (Exception e) {
            // 容器数据读取失败时返回空升级仓库
            return UpgradeInventories.empty();
        }
    }
}