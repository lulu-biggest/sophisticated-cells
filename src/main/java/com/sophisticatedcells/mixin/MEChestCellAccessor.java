package com.sophisticatedcells.mixin;

import appeng.blockentity.storage.MEChestBlockEntity;
import appeng.util.inv.AppEngInternalInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** ME 箱子的普通物品输入也用同一库存类，必须按实例区分元件槽。 */
@Mixin(MEChestBlockEntity.class)
public interface MEChestCellAccessor {
    @Accessor(value = "cellInventory", remap = false)
    AppEngInternalInventory sophisticatedCells$cellInventory();
}
