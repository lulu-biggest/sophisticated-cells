package com.sophisticatedcells;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.StorageCell;
import appeng.blockentity.storage.IOPortBlockEntity;
import appeng.me.storage.DriveWatcher;
import appeng.me.storage.NetworkStorage;
import com.sophisticatedcells.cell.SophisticatedStorageCell;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Locale;

import static appeng.api.config.Actionable.MODULATE;
import static appeng.api.config.Actionable.SIMULATE;

/** 用 -PscBench 在独立测试服上运行。计时包含真实网络路由，不包含建网、预热和服务器其他任务。 */
final class TransferBench {
    private static final AEItemKey IRON = AEItemKey.of(Items.IRON_INGOT);
    private static final AEItemKey GOLD = AEItemKey.of(Items.GOLD_INGOT);
    private static final AEItemKey STONE = AEItemKey.of(Items.STONE);
    private static final com.sun.management.ThreadMXBean BEAN =
            ManagementFactory.getPlatformMXBean(com.sun.management.ThreadMXBean.class);

    private static void expect(long amount, long expected) {
        if (amount != expected) throw new AssertionError("转移量错误：" + amount + " != " + expected);
    }

    private static void measure(String name, int iterations, Runnable task) {
        long[] times = new long[7];
        long[] bytes = new long[7];
        for (int round = -4; round < times.length; round++) {
            long before = BEAN.getCurrentThreadAllocatedBytes();
            long start = System.nanoTime();
            for (int i = 0; i < iterations; i++) task.run();
            long elapsed = System.nanoTime() - start;
            if (round >= 0) {
                times[round] = elapsed;
                bytes[round] = BEAN.getCurrentThreadAllocatedBytes() - before;
            }
        }
        Arrays.sort(times);
        Arrays.sort(bytes);
        System.out.printf(Locale.ROOT, "SC_BENCH %s %.3f us/op %d B/op%n",
                name, times[3] / (1000.0 * iterations), bytes[3] / iterations);
    }

    private static ItemStack box() {
        return new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("sophisticatedstorage", "diamond_chest")));
    }

    private static void pair(StorageCell cell, int amount) {
        expect(cell.insert(IRON, amount, MODULATE, null), amount);
        expect(cell.extract(IRON, amount, MODULATE, null), amount);
    }

    static void run(IOPortBlockEntity port) {
        var network = new NetworkStorage();
        int slots = CellWrapperHelper.getEmptyStorageSlots(box());
        long filler = (slots - 1L) * 64;
        System.out.println("SC_BENCH slots=" + slots);
        for (int n = 1; n <= 100; n++) {
            var cell = StorageCells.getCellInventory(box(), null);
            expect(cell.insert(STONE, filler, MODULATE, null), filler);
            expect(cell.insert(IRON, 32, MODULATE, null), 32);
            cell.persist();
            network.mount(0, new DriveWatcher(cell, () -> {}));
            if (n != 10 && n != 100) continue;

            int size = n;
            var out = new KeyCounter();
            measure("reject-" + n, 5000 / n, () -> expect(network.insert(GOLD, 1, SIMULATE, null), 0));
            measure("list-" + n, 2000 / n, () -> {
                out.reset();
                network.getAvailableStacks(out);
                expect(out.get(IRON), size * 32L);
                expect(out.get(STONE), size * filler);
            });
            measure("io-" + n, 3000 / n, () -> {
                expect(network.insert(IRON, 1, SIMULATE, null), 1);
                expect(network.insert(IRON, 1, MODULATE, null), 1);
                expect(network.extract(IRON, 1, MODULATE, null), 1);
            });
            // 固定工作量，衡量一批任务占用主线程的时间，不等同于整服 MSPT。
            measure("mix-" + n, 800 / n, () -> {
                for (int i = 0; i < 8; i++) {
                    expect(network.insert(GOLD, 1, SIMULATE, null), 0);
                    expect(network.insert(IRON, 1, MODULATE, null), 1);
                    expect(network.extract(IRON, 1, MODULATE, null), 1);
                }
                expect(network.getAvailableStacks().get(IRON), size * 32L);
            });
        }
        var bulk = StorageCells.getCellInventory(box(), null);
        expect(bulk.insert(STONE, filler - 32 * 64, MODULATE, null), filler - 32 * 64);
        measure("bulk-32", 30, () -> pair(bulk, 32 * 64));
        bulk.persist();

        var input = port.getInternalInventory();
        input.setItemDirect(0, box());
        var stack = input.getStackInSlot(0);
        var source = StorageCells.getCellInventory(stack, null);
        expect(source.insert(STONE, filler, MODULATE, null), filler);
        source.persist();
        var openedCells = new IdentityHashMap<ItemStack, SophisticatedStorageCell>();
        measure("port-reopen", 100, () -> {
            var opened = (SophisticatedStorageCell) StorageCells.getCellInventory(input.getStackInSlot(0), null);
            opened.reusePortWrapper(openedCells);
            expect(opened.getAvailableStacks().get(STONE), filler);
            pair(opened, 1);
            opened.persist();
        });
        input.extractItem(0, 1, false);
    }
}
