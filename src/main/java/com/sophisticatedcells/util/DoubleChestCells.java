package com.sophisticatedcells.util;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import org.jetbrains.annotations.Nullable;

/** 双箱不共享 AE2 卡槽。仅在整箱掉落时，允许取回另一侧的唯一配置。 */
public final class DoubleChestCells {
    private DoubleChestCells() {
    }

    /** 只挂在即将移除的方块实体上，不进存档、不按坐标缓存。 */
    public interface PendingDrop {
        void sophisticatedCells$rememberOtherSide(CompoundTag data);
        CompoundTag sophisticatedCells$otherSide();
    }

    public static CompoundTag cellData(net.minecraft.world.level.block.entity.BlockEntity entity) {
        return entity.getPersistentData().getCompound(CellData.KEY);
    }

    public static boolean configured(net.minecraft.world.level.block.entity.BlockEntity entity) {
        return !cellData(entity).isEmpty();
    }

    public static boolean configured(net.minecraft.world.item.ItemStack stack) {
        var config = CellData.read(stack);
        return config != null && !config.isEmpty();
    }

    /** 核对方块、朝向和左右关系，避免把相邻的独立箱子当成另一半。 */
    @Nullable
    public static ChestBlockEntity partner(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
            return null;
        }
        BlockPos otherPos = pos.relative(ChestBlock.getConnectedDirection(state));
        BlockState other = level.getBlockState(otherPos);
        if (!other.is(state.getBlock()) || other.getValue(ChestBlock.FACING) != state.getValue(ChestBlock.FACING)
                || other.getValue(ChestBlock.TYPE) != state.getValue(ChestBlock.TYPE).getOpposite()) {
            return null;
        }
        return level.getBlockEntity(otherPos) instanceof ChestBlockEntity chest ? chest : null;
    }

    public static boolean conflict(ChestBlockEntity chest, @Nullable ChestBlockEntity other) {
        return other != null && configured(chest) && configured(other);
    }

    public static CompoundTag forWholeDrop(ChestBlockEntity chest) {
        if (configured(chest)) {
            return cellData(chest);
        }
        var snapshot = ((PendingDrop) chest).sophisticatedCells$otherSide();
        if (!snapshot.isEmpty()) {
            return snapshot;
        }
        // Level.destroyBlock 等路径会先生成掉落物，后移除方块，另一半此时仍在世界中。
        Level level = chest.getLevel();
        if (level != null && level.getBlockEntity(chest.getBlockPos()) == chest) {
            var other = partner(level, chest.getBlockPos(), chest.getBlockState());
            if (other != null && configured(other)) {
                return cellData(other);
            }
        }
        return new CompoundTag();
    }
}