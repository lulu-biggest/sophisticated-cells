package com.sophisticatedcells;

import com.sophisticatedcells.util.CellSummaryHelper;
import com.sophisticatedcells.util.DoubleChestCells;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedstorage.Config;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.WoodStorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.item.BarrelBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;

/** 精妙重新生成箱桶掉落物时，补回原版放置流程保存在方块实体中的 AE2 元件配置。 */
@EventBusSubscriber(modid = SophisticatedCells.MODID)
public final class CellDropHandler {

    private CellDropHandler() {
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        if (!(event.getBlockEntity() instanceof WoodStorageBlockEntity storage)) {
            return;
        }
        Item container = event.getState().getBlock().asItem();
        if (!(container instanceof ChestBlockItem || container instanceof BarrelBlockItem)) {
            return;
        }

        // 只认唯一的单件容器，避免自定义掉落表把同一组升级卡复制到多个物品上。
        ItemEntity target = null;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (!stack.is(container)) {
                continue;
            }
            if (target != null || stack.getCount() != 1) {
                return;
            }
            target = drop;
        }
        if (target != null) {
            ItemStack original = target.getItem();
            // 以实际掉落物为准：普通拆分只读原侧，整箱才允许从另一侧取配置。
            var cellData = storage instanceof ChestBlockEntity chest && ChestBlockItem.isDoubleChest(original)
                    ? DoubleChestCells.forWholeDrop(chest) : DoubleChestCells.cellData(storage.components());
            if (cellData.isEmpty()) {
                return;
            }
            ItemStack restored = original.copy();
            restored.applyComponents(cellData.filter(type -> !original.has(type)));
            CellSummaryHelper.normalizeEmptyStorage(restored);
            target.setItem(restored);
        }
    }

    /** 在精妙搬运库存之前拦截旧存档中的冲突整箱掉落。普通拆分不改变精妙的行为。 */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getState().getBlock() instanceof ChestBlock)
                || !(event.getLevel().getBlockEntity(event.getPos()) instanceof ChestBlockEntity chest)) {
            return;
        }
        var player = event.getPlayer();
        var other = DoubleChestCells.partner(player.level(), event.getPos(), event.getState());
        if (other == null || !DoubleChestCells.conflict(chest, other)) {
            return;
        }
        var main = chest.isMainChest() ? chest : other;
        if (main.isPrimaryLinkedStorage() || chest.isPacked() || other.isPacked()) {
            event.setCanceled(true);
            player.displayClientMessage(Component.translatable("sophisticated_cells.chest.break_conflict"), true);
        } else if (Config.COMMON.dropPacked.get() && !main.isLinkedStorage()) {
            var wrapper = main.getStorageWrapper();
            if (!InventoryHelper.isEmpty(wrapper.getInventoryHandler())
                    || !InventoryHelper.isEmpty(wrapper.getUpgradeHandler())) {
                event.setCanceled(true);
                player.displayClientMessage(Component.translatable("sophisticated_cells.chest.empty_first"), true);
            }
        }
    }
}
