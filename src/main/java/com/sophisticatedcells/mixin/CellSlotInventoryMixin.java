package com.sophisticatedcells.mixin;

import appeng.api.inventories.BaseInternalInventory;
import appeng.blockentity.misc.CellWorkbenchBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.blockentity.storage.IOPortBlockEntity;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.InternalInventoryHost;
import com.sophisticatedcells.CellSummaryTicker;
import com.sophisticatedcells.util.CellSlotRules;
import com.sophisticatedcells.util.CellSummaryHelper;
import com.sophisticatedcells.util.CellWrapperHelper;
import com.sophisticatedcells.util.EmptyStorageReset;
import com.sophisticatedcells.util.IOPortInput;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 同时覆盖菜单和自动化使用的底层库存，不替换 AE2 原有的物品过滤器。 */
@Mixin(value = AppEngInternalInventory.class, remap = false)
public abstract class CellSlotInventoryMixin extends BaseInternalInventory {
    @Shadow public abstract InternalInventoryHost getHost();

    /** 从普通背包界面直接送入 AE2 时，物品可能还没有任何汇总。 */
    @Inject(method = "setItemDirect", at = @At("HEAD"))
    private void sophisticatedCells$enter(int slot, ItemStack stack, CallbackInfo ci) {
        if (stack.getCount() == 1 && CellWrapperHelper.isContainer(stack)
                && (sophisticatedCells$isCellInventory() || getHost() instanceof DriveBlockEntity)
                && CellSummaryTicker.onServerThread()) {
            CellSummaryTicker.flush(stack);
            CellSummaryHelper.refresh(stack);
            // 只有输出槽实际接收副本才恢复空箱。输出区塞满或模拟插入都不会到这里。
            if (sophisticatedCells$isPortOutput()) EmptyStorageReset.tryReset(stack);
        }
    }

    @Inject(method = "extractItem", at = @At("RETURN"))
    private void sophisticatedCells$exit(int slot, int amount, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        if (!simulate && !cir.getReturnValue().isEmpty()
                && (sophisticatedCells$isCellInventory() || getHost() instanceof DriveBlockEntity)) {
            CellSummaryTicker.detached(cir.getReturnValue());
        }
    }

    @Unique
    private boolean sophisticatedCells$isPortOutput() {
        return getHost() instanceof IOPortBlockEntity && ((IOPortInput) this).sophisticatedCells$inputSlots() == 0;
    }

    @Unique
    private boolean sophisticatedCells$isCellInventory() {
        var host = getHost();
        return host instanceof CellWorkbenchBlockEntity || host instanceof IOPortBlockEntity
                || (host instanceof MEChestCellAccessor chest && chest.sophisticatedCells$cellInventory() == (Object) this);
    }

    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true)
    private void sophisticatedCells$rejectStack(int slot, ItemStack input, CallbackInfoReturnable<Boolean> cir) {
        if (sophisticatedCells$isCellInventory() && CellWrapperHelper.isContainer(input)
                && !CellSlotRules.canPlace(input, getStackInSlot(slot))) {
            cir.setReturnValue(false);
        }
    }

    /** 自动化也只尝试单件，模拟和实际写入返回相同的余量，不修改调用方的栈。 */
    @Override
    public ItemStack insertItem(int slot, ItemStack input, boolean simulate) {
        if (input.getCount() <= 1 || !sophisticatedCells$isCellInventory() || !CellWrapperHelper.isContainer(input)) {
            return super.insertItem(slot, input, simulate);
        }
        // IO 内部搬运只有整件成功才清空来源，输出区绝不能部分接收异常整叠。
        if (sophisticatedCells$isPortOutput() || !getStackInSlot(slot).isEmpty()) {
            return input;
        }
        return super.insertItem(slot, input.copyWithCount(1), simulate).isEmpty()
                ? CellSlotRules.remainder(input) : input;
    }
}
