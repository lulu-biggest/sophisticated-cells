package com.sophisticatedcells.mixin;

import com.sophisticatedcells.cell.CellItemIndex;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.Set;

/** 不注册长期监听器；未作元件使用的精妙库存只多一个空引用。 */
@Mixin(value = InventoryHandler.class, remap = false)
public abstract class InventoryIndexMixin implements CellItemIndex.Owner {
    @Unique @Nullable private CellItemIndex sophisticatedCells$index;

    @Override
    public CellItemIndex sophisticatedCells$getIndex() {
        return sophisticatedCells$index;
    }

    @Override
    public void sophisticatedCells$setIndex(@Nullable CellItemIndex index) {
        sophisticatedCells$index = index;
    }

    @Inject(method = "onContentsChanged", at = @At("HEAD"))
    private void sophisticatedCells$changed(int slot, CallbackInfo ci) {
        if (sophisticatedCells$index != null) sophisticatedCells$index.changed(slot);
    }

    // 精妙批量写入绕过 onContentsChanged，变更以实际写入的键集为准，而非通知列表。
    @Inject(method = "setSlotStacks", at = @At("HEAD"), require = 0)
    private void sophisticatedCells$batch(Map<Integer, ItemStack> stacks, Set<Integer> slots, CallbackInfo ci) {
        if (sophisticatedCells$index != null) stacks.keySet().forEach(sophisticatedCells$index::changed);
    }

    @Inject(method = {"setSize", "changeSlots", "onInit", "onFilterItemsChanged", "setBaseSlotLimit",
            "deserializeNBT(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/CompoundTag;)V"},
            at = @At("HEAD"))
    private void sophisticatedCells$reset(CallbackInfo ci) {
        sophisticatedCells$index = null;
    }
}
