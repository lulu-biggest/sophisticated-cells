package com.sophisticatedcells.mixin;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedstorage.item.ShulkerBoxItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StackStorageWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 精妙的 {@link StackStorageWrapper#isAllowedInStorage(ItemStack)} 对非潜影盒容器
 * （箱子/木桶）直接返回 false（因为精妙默认不支持箱子/木桶的物品形态存储）。
 * 这里让箱子/木桶作为元件使用时允许所有物品，潜影盒仍走原逻辑。
 */
@Mixin(value = StackStorageWrapper.class, remap = false)
public abstract class StackStorageWrapperMixin {

    @Accessor("storageStack")
    abstract ItemStack soph$getStorageStack();

    @Inject(method = "isAllowedInStorage", at = @At("HEAD"), cancellable = true)
    private void soph$isAllowedInStorage(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!(soph$getStorageStack().getItem() instanceof ShulkerBoxItem)) {
            cir.setReturnValue(true);
        }
    }
}