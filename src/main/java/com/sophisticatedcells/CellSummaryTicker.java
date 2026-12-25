package com.sophisticatedcells;

import com.sophisticatedcells.cell.CellItemIndex;
import com.sophisticatedcells.util.CellSummaryHelper;
import com.sophisticatedcells.util.CellWrapperHelper;
import com.sophisticatedcells.util.EmptyStorageReset;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.StorageWrapperRepository;

import java.util.IdentityHashMap;
import java.util.Map;

@EventBusSubscriber(modid = SophisticatedCells.MODID)
public final class CellSummaryTicker {
    private static final int INTERVAL_TICKS = 10;

    // 只在服务端主线程使用。按原物品对象合并，同种物品的两个独立库存绝不能串写。
    private static final Map<ItemStack, IStorageWrapper> PENDING = new IdentityHashMap<>();

    private CellSummaryTicker() {
    }

    public static boolean onServerThread() {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread();
    }

    public static void changed(ItemStack stack, IStorageWrapper wrapper) {
        if (onServerThread() && stack.getCount() == 1) PENDING.put(stack, wrapper);
    }

    /** 在 AE2 复制物品或保存前，优先用尚未释放的真实包装器结算最后一笔。 */
    public static void flush(ItemStack stack) {
        if (!onServerThread()) return;
        var wrapper = PENDING.remove(stack);
        if (wrapper != null) CellSummaryHelper.refresh(stack, wrapper);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        var batch = new IdentityHashMap<>(PENDING);
        PENDING.clear();
        batch.forEach(CellSummaryHelper::refresh);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
    }

    /** 只在离开活动元件槽后恢复空箱，避免破坏驱动器正在使用的包装器。 */
    public static void detached(ItemStack stack) {
        if (stack.getCount() != 1 || !CellWrapperHelper.isContainer(stack) || !onServerThread()) return;
        flush(stack);
        if (stack.has(ModCoreDataComponents.STORAGE_UUID)) {
            var wrapper = StorageWrapperRepository.getExistingStorageWrapper(stack, IStorageWrapper.class);
            if (wrapper.isPresent() && wrapper.get().getInventoryHandler() instanceof CellItemIndex.Owner owner) {
                owner.sophisticatedCells$setIndex(null);
            }
        }
        EmptyStorageReset.tryReset(stack);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // 按玩家错开，覆盖精妙自身 GUI 改动和菜单直接交换、快移产生的副本。
        if ((player.level().getGameTime() + player.getId()) % INTERVAL_TICKS != 0) return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            refreshPlayerStack(inventory.getItem(i));
        }
        refreshPlayerStack(player.containerMenu.getCarried());
    }

    private static void refreshPlayerStack(ItemStack stack) {
        if (!CellWrapperHelper.isContainer(stack)) return;
        if (stack.has(ModCoreDataComponents.STORAGE_UUID)) {
            flush(stack);
            if (EmptyStorageReset.tryReset(stack)) return;
        }
        CellSummaryHelper.refresh(stack);
    }
}
