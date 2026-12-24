package com.sophisticatedcells.mixin;

import com.sophisticatedcells.cell.SlotChanges;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;

@Mixin(value = InventoryHandler.class, remap = false)
abstract class CellInventoryMixin implements SlotChanges {
    @Unique private ArrayList<WeakReference<IntConsumer>> sophisticatedCells$listeners;

    @Override
    public void sophisticatedCells$watch(IntConsumer listener) {
        if (sophisticatedCells$listeners == null) sophisticatedCells$listeners = new ArrayList<>();
        sophisticatedCells$listeners.removeIf(ref -> ref.get() == null);
        sophisticatedCells$listeners.add(new WeakReference<>(listener));
    }

    @Unique
    private void sophisticatedCells$mark(int slot) {
        if (sophisticatedCells$listeners == null) return;
        for (int i = sophisticatedCells$listeners.size() - 1; i >= 0; i--) {
            IntConsumer listener = sophisticatedCells$listeners.get(i).get();
            if (listener == null) sophisticatedCells$listeners.remove(i);
            else listener.accept(slot);
        }
    }

    @Inject(method = {"onContentsChanged(I)V", "triggerOnChangeListeners(I)V"}, at = @At("HEAD"))
    private void sophisticatedCells$changed(int slot, CallbackInfo ci) {
        sophisticatedCells$mark(slot);
    }

    @Inject(method = "setStackInSlot", at = @At("RETURN"))
    private void sophisticatedCells$written(int slot, ItemStack stack, CallbackInfo ci) {
        sophisticatedCells$mark(slot);
    }

    @Inject(method = "setSlotStacks", at = @At("RETURN"))
    private void sophisticatedCells$batch(Map<Integer, ItemStack> changes, Set<Integer> changed, CallbackInfo ci) {
        if (sophisticatedCells$listeners == null) return;
        for (int i : changes.keySet()) sophisticatedCells$mark(i);
        if (changed != changes.keySet()) {
            for (int i : changed) sophisticatedCells$mark(i);
        }
    }

    @Inject(method = {"deserializeNBT(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/CompoundTag;)V",
            "changeSlots(I)V", "setBaseSlotLimit(I)V"}, at = @At("RETURN"))
    private void sophisticatedCells$reset(CallbackInfo ci) {
        sophisticatedCells$mark(-1);
    }
}
