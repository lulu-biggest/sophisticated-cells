package com.sophisticatedcells.mixin;

import com.sophisticatedcells.util.DoubleChestCells;
import net.minecraft.nbt.CompoundTag;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** 破坏双箱到生成掉落物之间，保留已被精妙移除的另一半的元件配置。 */
@Mixin(ChestBlockEntity.class)
public abstract class ChestBlockEntityMixin implements DoubleChestCells.PendingDrop {
    @Unique
    private CompoundTag sophisticatedCells$pending = new CompoundTag();

    @Override
    public void sophisticatedCells$rememberOtherSide(CompoundTag data) {
        sophisticatedCells$pending = data;
    }

    @Override
    public CompoundTag sophisticatedCells$otherSide() {
        return sophisticatedCells$pending;
    }
}