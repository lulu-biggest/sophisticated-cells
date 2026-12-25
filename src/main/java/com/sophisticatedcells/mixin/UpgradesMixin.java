package com.sophisticatedcells.mixin;

import appeng.api.upgrades.Upgrades;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让 AE2 的「升级卡」判断对精妙升级返回 true，
 * 从而使工作台的 UPGRADES 槽能接受精妙升级（精妙自身的 isItemValid 校验仍会执行）。
 */
@Mixin(value = Upgrades.class, remap = false)
public abstract class UpgradesMixin {

    @Inject(method = "isUpgradeCardItem(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private static void soph$isUpgradeCardItem(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof UpgradeItemBase) {
            cir.setReturnValue(true);
        }
    }
}