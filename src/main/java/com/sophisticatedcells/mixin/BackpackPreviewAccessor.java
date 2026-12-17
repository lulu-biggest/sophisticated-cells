package com.sophisticatedcells.mixin;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.client.render.ClientBackpackContentsTooltip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ClientBackpackContentsTooltip.class, remap = false)
public interface BackpackPreviewAccessor {
    @Accessor("backpack")
    ItemStack sophisticatedCells$backpack();
}
