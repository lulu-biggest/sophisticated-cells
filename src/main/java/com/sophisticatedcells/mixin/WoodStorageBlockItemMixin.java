package com.sophisticatedcells.mixin;

import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageItemClient;
import net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;

/**
 * 让已有库存的未打包箱桶也能像背包一样预览内容。
 *
 * <p>精妙原本只在容器<b>已打包</b>或带有链接存储端点时才显示内容预览与
 * 「按 Shift 查看内容」提示。没有存储身份的空箱不应为预览而打开库存。</p>
 */
@Mixin(WoodStorageBlockItem.class)
public abstract class WoodStorageBlockItemMixin {

    /** 「按左Shift查看内容」的文案键，与背包完全一致。 */
    private static final String PRESS_FOR_CONTENTS = "item.sophisticatedcore.storage.tooltip.press_for_contents";
    private static final String SHIFT_KEY = "item.sophisticatedcore.storage.tooltip.shift";

    @Inject(method = "getTooltipImage(Lnet/minecraft/world/item/ItemStack;)Ljava/util/Optional;", at = @At("HEAD"), cancellable = true)
    private void soph$getTooltipImage(ItemStack stack, CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
        if (CellWrapperHelper.isUninitializedStorage(stack)) {
            return;
        }
        // 与精妙自身逻辑一致：内部会判断 Shift 键，未按 Shift 时返回 null
        TooltipComponent component = StorageItemClient.getTooltipImage(stack);
        if (component != null) {
            cir.setReturnValue(Optional.of(component));
        }
    }

    /**
     * 补上「按左Shift查看内容」提示。
     *
     * <p>原方法只在 packed / 有链接端点时才添加该提示，普通箱子会提前返回；
     * 这里在返回点补齐，packed 的情况原逻辑已加，跳过以免重复。</p>
     */
    @Inject(method = "appendHoverText", at = @At("RETURN"))
    private void soph$appendHoverText(ItemStack stack, Level level, List<Component> tooltip,
                                      TooltipFlag flag, CallbackInfo ci) {
        // 原逻辑已在 packed / 有链接端点时添加过提示
        if (CellWrapperHelper.isUninitializedStorage(stack)
                || WoodStorageBlockItem.isPacked(stack) || StorageBlockEntity.hasLinkedStorageEndpoint(stack)) {
            return;
        }
        // 按住 Shift 时由内容预览接管，不再显示提示
        if (Screen.hasShiftDown()) {
            return;
        }
        tooltip.add(Component.translatable(PRESS_FOR_CONTENTS,
                        Component.translatable(SHIFT_KEY).withStyle(ChatFormatting.AQUA))
                .withStyle(ChatFormatting.GRAY));
    }
}