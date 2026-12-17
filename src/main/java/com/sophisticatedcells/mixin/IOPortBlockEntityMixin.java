package com.sophisticatedcells.mixin;

import appeng.api.inventories.InternalInventory;
import appeng.blockentity.storage.IOPortBlockEntity;
import appeng.util.inv.AppEngInternalInventory;
import com.sophisticatedcells.CellSummaryTicker;
import com.sophisticatedcells.util.IOPortInput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = IOPortBlockEntity.class, remap = false)
public abstract class IOPortBlockEntityMixin {
    @Shadow @Final private AppEngInternalInventory inputCells;
    @Shadow @Final private InternalInventory inputCellsExt;
    @Shadow @Final private InternalInventory combinedInventory;

    /** AE2 的输出库存会复制输入物品，不会调用 StorageCell.persist()。 */
    @Inject(method = "moveSlot", at = @At("HEAD"))
    private void sophisticatedCells$finishTransfer(int slot, CallbackInfoReturnable<Boolean> cir) {
        CellSummaryTicker.flush(inputCells.getStackInSlot(slot));
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void sophisticatedCells$markInputs(CallbackInfo ci) {
        int count = inputCells.size();
        ((IOPortInput) inputCells).sophisticatedCells$setInputSlots(count);
        ((IOPortInput) inputCellsExt).sophisticatedCells$setInputSlots(count);
        ((IOPortInput) combinedInventory).sophisticatedCells$setInputSlots(count);
    }
}
