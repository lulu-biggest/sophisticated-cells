package com.sophisticatedcells.mixin;

import com.sophisticatedcells.util.CellData;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedstorage.block.WoodStorageBlockBase;
import net.p3pp3rf1y.sophisticatedstorage.block.WoodStorageBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.20.1 不会自动转移物品组件。配置只属于被放置的这一侧，不写入精妙的共享库存。 */
@Mixin(WoodStorageBlockBase.class)
public abstract class WoodStorageMixin {
    @Inject(method = "setPlacedBy", at = @At("RETURN"))
    private void sophisticatedCells$place(Level level, BlockPos pos, BlockState state, LivingEntity placer,
                                         ItemStack stack, CallbackInfo ci) {
        if (level.isClientSide || !CellWrapperHelper.isStorageBlock(stack)) return;
        var data = CellData.read(stack);
        if (data != null && !data.isEmpty() && level.getBlockEntity(pos) instanceof WoodStorageBlockEntity storage) {
            storage.getPersistentData().put(CellData.KEY, data.copy());
            storage.setChanged();
        }
    }
}