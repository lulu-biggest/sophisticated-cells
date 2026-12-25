package com.sophisticatedcells.mixin;

import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import com.sophisticatedcells.CellSummaryTicker;
import com.sophisticatedcells.util.CellSlotRules;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AEBaseMenu.class)
public abstract class CellMenuMixin {
    /** 用独立单件走目标槽的过滤和写入逻辑；成功后才从来源扣除一件。 */
    @Unique
    private static boolean sophisticatedCells$insertOne(Slot slot, ItemStack source) {
        return slot.isActive() && !slot.hasItem() && slot.safeInsert(source.copyWithCount(1), 1).isEmpty();
    }

    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void sophisticatedCells$clickCell(int index, int button, ClickType type, Player player, CallbackInfo ci) {
        AEBaseMenu menu = (AEBaseMenu) (Object) this;
        if (index < 0 || index >= menu.slots.size()) return;
        Slot slot = menu.getSlot(index);
        if (menu.getSlotSemantic(slot) == SlotSemantics.STORAGE_CELL) {
            CellSummaryTicker.flush(slot.getItem());
        }
        boolean pickup = type == ClickType.PICKUP && (button == 0 || button == 1);
        boolean swap = type == ClickType.SWAP && (Inventory.isHotbarSlot(button) || button == Inventory.SLOT_OFFHAND);
        if (!pickup && !swap) return;

        var target = CellSlotRules.inputFor(menu);
        if (target == null || menu.getSlotSemantic(slot) != target) return;

        ItemStack source = swap ? player.getInventory().getItem(button) : menu.getCarried();
        if (!CellWrapperHelper.isContainer(source)) return;

        // 单件照常交换；同类不能追加，也不能触发原版反向取到光标的行为。
        if (CellSlotRules.canPlace(source, slot.getItem())) return;
        ci.cancel();
        if (swap && (menu.isPlayerInventorySlotLocked(Inventory.SLOT_OFFHAND)
                || menu.isPlayerInventorySlotLocked(button))) return;
        if (sophisticatedCells$insertOne(slot, source)) {
            ItemStack remainder = CellSlotRules.remainder(source);
            if (swap) player.getInventory().setItem(button, remainder);
            else menu.setCarried(remainder);
        }
    }

    /** 每次快移只找第一个空输入槽。没有空位时也不要回退到工作台的分区标记。 */
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void sophisticatedCells$moveOne(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        AEBaseMenu menu = (AEBaseMenu) (Object) this;
        if (menu.isClientSide() || index < 0 || index >= menu.slots.size()) return;
        Slot source = menu.getSlot(index);
        ItemStack stack = source.getItem();
        if (!CellSlotRules.isPlayerSlot(menu, source)) {
            CellSummaryTicker.flush(stack);
            return;
        }
        var target = CellSlotRules.inputFor(menu);
        if (target == null || !CellWrapperHelper.isContainer(stack)) return;
        // 与 AE2 一样返回空栈，避免原版循环调用快移，把整叠分散到多个槽。
        cir.setReturnValue(ItemStack.EMPTY);
        if (!source.isActive() || !source.mayPickup(player)) return;
        for (Slot slot : menu.getSlots(target)) {
            if (sophisticatedCells$insertOne(slot, stack)) {
                source.set(CellSlotRules.remainder(stack));
                menu.broadcastChanges();
                return;
            }
        }
    }
}