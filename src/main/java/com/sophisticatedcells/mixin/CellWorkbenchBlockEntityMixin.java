package com.sophisticatedcells.mixin;

import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.blockentity.misc.CellWorkbenchBlockEntity;
import appeng.api.inventories.ISegmentedInventory;
import appeng.util.ConfigInventory;
import com.sophisticatedcells.upgrade.SophisticatedCellWorkbenchItem;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让元件工作台把精妙容器物品当成可编辑元件：{@code getCell()} 对容器物品返回合成适配器。
 */
@Mixin(value = CellWorkbenchBlockEntity.class, remap = false)
public abstract class CellWorkbenchBlockEntityMixin {

    @Inject(method = "getCell", at = @At("HEAD"), cancellable = true)
    private void soph$getCell(CallbackInfoReturnable<ICellWorkbenchItem> cir) {
        var cellInv = ((ISegmentedInventory) this).getSubInventory(ISegmentedInventory.CELLS);
        ItemStack stack = cellInv.getStackInSlot(0);
        if (!stack.isEmpty() && CellWrapperHelper.isContainer(stack)) {
            cir.setReturnValue(stack.getCount() == 1 ? new SophisticatedCellWorkbenchItem(stack) : null);
        }
    }

    // AE2 会缓存分区库存；数量异常时即使已有缓存，也不能让 configChanged 写回整叠。
    @Inject(method = "getCellConfigInventory", at = @At("HEAD"), cancellable = true, remap = false)
    private void soph$guardConfig(CallbackInfoReturnable<ConfigInventory> cir) {
        ItemStack stack = ((ISegmentedInventory) this).getSubInventory(ISegmentedInventory.CELLS).getStackInSlot(0);
        if (stack.getCount() > 1 && CellWrapperHelper.isContainer(stack)) {
            cir.setReturnValue(null);
        }
    }
}