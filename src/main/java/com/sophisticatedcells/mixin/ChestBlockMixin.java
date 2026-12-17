package com.sophisticatedcells.mixin;

import com.sophisticatedcells.util.DoubleChestCells;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.WoodStorageBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChestBlock.class)
public abstract class ChestBlockMixin {
    /** 只否决精妙原本允许的合并，不取消物品放置，也不干预打包双箱的还原。 */
    @Inject(method = "candidatePartnerFacing", at = @At("RETURN"), cancellable = true)
    private void sophisticatedCells$checkPartner(BlockPlaceContext context, Direction direction,
            int mainColor, int accentColor, WoodType woodType, boolean noUpgrades,
            CallbackInfoReturnable<Direction> cir) {
        Direction facing = cir.getReturnValue();
        if (facing == null || !DoubleChestCells.configured(context.getItemInHand().getComponents())) {
            return;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(direction);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity other
                && DoubleChestCells.configured(other.components())) {
            cir.setReturnValue(null);
            Player player = context.getPlayer();
            boolean wouldJoin = context.isSecondaryUseActive()
                    ? facing.getAxis() != direction.getAxis() : facing == context.getHorizontalDirection().getOpposite();
            if (wouldJoin && !level.isClientSide() && player != null) {
                player.displayClientMessage(Component.translatable("sophisticated_cells.chest.merge_conflict"), true);
            }
        }
    }

    /** 旧存档中两边都已配置时，先阻止打包，避免消耗胶带或覆盖配置。 */
    @Inject(method = "packStorage", at = @At("HEAD"), cancellable = true)
    private void sophisticatedCells$checkPacking(Player player, InteractionHand hand,
            WoodStorageBlockEntity storage, ItemStack tape, CallbackInfo ci) {
        if (storage instanceof ChestBlockEntity chest && DoubleChestCells.conflict(chest,
                DoubleChestCells.partner(player.level(), chest.getBlockPos(), chest.getBlockState()))) {
            if (!player.level().isClientSide()) {
                player.displayClientMessage(Component.translatable("sophisticated_cells.chest.pack_conflict"), true);
            }
            ci.cancel();
        }
    }

    /** 生存模式先移除方块再出掉落。此处只记录快照，实际掉落为单箱时绝不采用它。 */
    @Inject(method = "onRemove", at = @At("HEAD"))
    private void sophisticatedCells$rememberPartner(BlockState state, Level level, BlockPos pos,
            BlockState replacement, boolean moving, CallbackInfo ci) {
        if (level.isClientSide() || replacement.is(state.getBlock())
                || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE
                || !(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)
                || DoubleChestCells.configured(chest.components())) {
            return;
        }
        var other = DoubleChestCells.partner(level, pos, state);
        if (other != null && DoubleChestCells.configured(other.components())) {
            ((DoubleChestCells.PendingDrop) chest).sophisticatedCells$rememberOtherSide(
                    DoubleChestCells.cellData(other.components()));
        }
    }
}
