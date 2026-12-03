package com.sophisticatedcells;

import com.sophisticatedcells.util.CellSummaryHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.p3pp3rf1y.sophisticatedstorage.item.BarrelBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;

/**
 * 服务端定期刷新玩家背包里箱子/木桶的悬浮汇总。
 *
 * <p>容器从驱动器取出后，物品上的汇总会停留在旧值；玩家在背包里通过容器 GUI
 * 增删物品时也没人更新它。这里每 {@value #INTERVAL_TICKS} tick 扫描一次玩家背包，
 * 内容有变化才写回，保证悬浮提示正确。</p>
 *
 * <p>背包不在此列：其内容就在物品 NBT 中，客户端可直接读取。</p>
 */
@EventBusSubscriber(modid = SophisticatedCells.MODID)
public final class CellSummaryTicker {

    /** 刷新间隔（tick）。0.5 秒一次，兼顾实时性与开销。 */
    private static final int INTERVAL_TICKS = 10;

    private CellSummaryTicker() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        // 用全局游戏时间取模，而不是共享自增计数器：
        // 后者在多人时会被多人同 tick 累加，导致刷新节奏错乱。
        if (player.level().getGameTime() % INTERVAL_TICKS != 0) {
            return;
        }

        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && needsServerSummary(stack)) {
                CellSummaryHelper.refresh(stack);
            }
        }
    }

    /**
     * 只有箱子/木桶需要服务端刷新汇总。
     *
     * <p>背包的内容就存在物品 NBT 里，客户端可直读，无需服务端参与；
     * 箱子/木桶的内容在服务端 {@code ItemContentsStorage}，客户端读不到，必须由服务端写汇总。</p>
     */
    private static boolean needsServerSummary(ItemStack stack) {
        return stack.getItem() instanceof ChestBlockItem
                || stack.getItem() instanceof BarrelBlockItem;
    }
}
