package com.sophisticatedcells.mixin;

import appeng.client.gui.AEBaseScreen;
import com.sophisticatedcells.util.CellSlotRules;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AEBaseScreen.class)
public abstract class CellScreenMixin {
    @Shadow(remap = false) private ItemStack dbl_whichItem;

    /** AE2 在按下时、原版在松开时都可能将快速连点扩展为批量快移。只保留本次点击。 */
    @Inject(method = "slotClicked", at = @At("HEAD"))
    private void sophisticatedCells$singleShiftClick(Slot slot, int index, int button, ClickType type, CallbackInfo ci) {
        if (type != ClickType.QUICK_MOVE || button != 0 || slot == null) return;
        var menu = ((AEBaseScreen<?>) (Object) this).getMenu();
        if (CellSlotRules.inputFor(menu) != null && CellSlotRules.isPlayerSlot(menu, slot)
                && CellWrapperHelper.isContainer(slot.getItem())) {
            dbl_whichItem = ItemStack.EMPTY;
            ((ContainerScreenAccessor) this).sophisticatedCells$setDoubleClick(false);
        }
    }
}