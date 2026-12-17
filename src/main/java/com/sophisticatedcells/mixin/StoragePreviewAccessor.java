package com.sophisticatedcells.mixin;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ClientStorageContentsTooltip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ClientStorageContentsTooltip.class, remap = false)
public interface StoragePreviewAccessor {
    @Accessor("storageItem")
    ItemStack sophisticatedCells$storageItem();
}
