package com.sophisticatedcells.upgrade;

import appeng.api.config.FuzzyMode;
import appeng.api.ids.AEComponents;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.items.contents.CellConfig;
import appeng.util.ConfigInventory;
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
        // 白名单：使用 AE2 标准的 63 个配置槽位（无需升级卡），数据存在物品的
        // STORAGE_CELL_CONFIG_INV 组件里，支持手持点击与 JEI 拖入标记
        return isEditable(stack) ? CellConfig.create(stack) : ConfigInventory.emptyTypes();
    }

    @Override
    public FuzzyMode getFuzzyMode(ItemStack stack) {
        FuzzyMode mode = stack.get(AEComponents.STORAGE_CELL_FUZZY_MODE);
        return mode != null ? mode : FuzzyMode.IGNORE_ALL;
    }

    @Override
    public void setFuzzyMode(ItemStack stack, FuzzyMode mode) {
        if (!isEditable(stack)) {
            return;
        }
        // 与 AE2 原生存储元件一致：模糊模式存在 STORAGE_CELL_FUZZY_MODE 组件里
        if (mode == FuzzyMode.IGNORE_ALL) {
            stack.remove(AEComponents.STORAGE_CELL_FUZZY_MODE);
        } else {
            stack.set(AEComponents.STORAGE_CELL_FUZZY_MODE, mode);
        }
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
