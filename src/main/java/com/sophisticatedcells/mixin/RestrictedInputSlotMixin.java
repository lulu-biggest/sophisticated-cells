package com.sophisticatedcells.mixin;

import appeng.menu.slot.RestrictedInputSlot;
import com.sophisticatedcells.util.CellSlotRules;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让元件工作台的 {@code WORKBENCH_CELL} 槽接受精妙容器物品。
 *
 * <p>UPGRADES 槽的精妙升级放行改由 {@link UpgradesMixin} 处理，
 * 这样精妙自身的 {@code isItemValid} 校验（含数量限制）能完整走通。</p>
 */
@Mixin(RestrictedInputSlot.class)
public abstract class RestrictedInputSlotMixin {

    @Accessor(value = "which", remap = false)
    abstract RestrictedInputSlot.PlacableItemType soph$getWhich();

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void soph$mayPlace(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (soph$getWhich() == RestrictedInputSlot.PlacableItemType.WORKBENCH_CELL && CellWrapperHelper.isContainer(stack)) {
            // 菜单先拆出单件；直接插入、拖拽也不能整叠放入或向已有元件追加。
            var slot = (RestrictedInputSlot) (Object) this;
            cir.setReturnValue(slot.isSlotEnabled() && CellSlotRules.canPlace(stack, slot.getItem()));
        }
    }
}
