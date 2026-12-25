package com.sophisticatedcells.mixin;

import appeng.api.inventories.InternalInventory;
import appeng.api.storage.cells.StorageCell;
import appeng.blockentity.storage.IOPortBlockEntity;
import appeng.util.inv.AppEngInternalInventory;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.sophisticatedcells.CellSummaryTicker;
import com.sophisticatedcells.cell.SophisticatedStorageCell;
import com.sophisticatedcells.util.IOPortInput;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.IdentityHashMap;
import java.util.Map;

@Mixin(value = IOPortBlockEntity.class, remap = false)
public abstract class IOPortBlockEntityMixin {
    @Shadow @Final private AppEngInternalInventory inputCells;
    @Shadow @Final private InternalInventory inputCellsExt;
    @Shadow @Final private InternalInventory combinedInventory;
    @Unique private final Map<ItemStack, SophisticatedStorageCell> sophisticatedCells$opened = new IdentityHashMap<>(6);

    @ModifyExpressionValue(method = "tickingRequest", at = @At(value = "INVOKE",
            target = "Lappeng/api/storage/StorageCells;getCellInventory(Lnet/minecraft/world/item/ItemStack;Lappeng/api/storage/cells/ISaveProvider;)Lappeng/api/storage/cells/StorageCell;"))
    private StorageCell sophisticatedCells$reuseInput(StorageCell opened) {
        if (opened instanceof SophisticatedStorageCell cell) cell.reusePortWrapper(sophisticatedCells$opened);
        return opened;
    }

    @Inject(method = "onChangeInventory", at = @At("HEAD"))
    private void sophisticatedCells$forgetInputs(AppEngInternalInventory inventory, int slot, CallbackInfo ci) {
        if (inventory == inputCells) sophisticatedCells$opened.clear();
    }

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
