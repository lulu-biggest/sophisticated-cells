package com.sophisticatedcells;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.StorageCell;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.blockentity.storage.IOPortBlockEntity;
import appeng.core.definitions.AEBlocks;
import com.sophisticatedcells.cell.CellItemIndex;
import com.sophisticatedcells.util.CellSummaryHelper;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static appeng.api.config.Actionable.MODULATE;
import static appeng.api.config.Actionable.SIMULATE;

@GameTestHolder
@PrefixGameTestTemplate(false)
public class IndexChecks {
    private static final AEItemKey IRON = AEItemKey.of(Items.IRON_INGOT);
    private static final AEItemKey GOLD = AEItemKey.of(Items.GOLD_INGOT);

    private static ItemStack storage(String name) {
        String mod = name.equals("backpack") ? "sophisticatedbackpacks" : "sophisticatedstorage";
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(mod, name)));
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    /** 对照实现不依赖索引，先扫描已有同类，再从最小空槽开始填充。 */
    private static int reference(ItemStack[] slots, AEItemKey key, int amount, boolean insert) {
        int left = amount;
        for (int i = 0; i < slots.length && left > 0; i++) {
            if (!key.matches(slots[i])) continue;
            int count = slots[i].getCount();
            int delta = Math.min(left, insert ? 64 - count : count);
            slots[i] = key.toStack(insert ? count + delta : count - delta);
            left -= delta;
        }
        if (insert) {
            for (int i = 0; i < slots.length && left > 0; i++) {
                if (!slots[i].isEmpty()) continue;
                int count = Math.min(left, 64);
                slots[i] = key.toStack(count);
                left -= count;
            }
        }
        return amount - left;
    }

    private static void verify(ItemStack[] slots, StorageCell cell, InventoryHandler inv) {
        var expected = new KeyCounter();
        int used = 0;
        int count = 0;
        for (int i = 0; i < slots.length; i++) {
            check(ItemStack.matches(slots[i], inv.getStackInSlot(i)), "槽位不符：" + i);
            if (!slots[i].isEmpty()) {
                used++;
                count += slots[i].getCount();
                expected.add(AEItemKey.of(slots[i]), slots[i].getCount());
            }
        }
        var actual = cell.getAvailableStacks();
        check(actual.size() == expected.size(), "种类数不符");
        for (var entry : expected) {
            check(actual.get(entry.getKey()) == entry.getLongValue(), "网络库存不符");
            check(cell.extract(entry.getKey(), Long.MAX_VALUE, SIMULATE, null) == entry.getLongValue(), "模拟取出不符");
        }
        var state = used == 0 ? CellState.EMPTY : used < slots.length ? CellState.NOT_EMPTY
                : count == slots.length * 64 ? CellState.FULL : CellState.TYPES_FULL;
        check(cell.getStatus() == state, "指示灯状态不符");
        var index = CellItemIndex.get(inv, 1, false);
        check(index != null, "真实库存未建立索引");
        check(index.usedSlots() == used && index.totalCount() == count, "索引汇总不符");
    }

    private static void randomTransfers(String name) {
        var stack = storage(name);
        var cell = StorageCells.getCellInventory(stack, null);
        check(cell.insert(IRON, 1, MODULATE, null) == 1, "初始化失败");
        cell.persist();
        var inv = CellWrapperHelper.getWrapperForRead(stack).getInventoryHandler();
        var slots = new ItemStack[inv.getSlots()];
        Arrays.fill(slots, ItemStack.EMPTY);
        slots[0] = IRON.toStack(1);
        var named = IRON.toStack(1);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("不能与普通铁锭合并"));
        var keys = List.of(IRON, GOLD, AEItemKey.of(named), AEItemKey.of(Items.STONE));
        var random = new Random(72412);
        for (int step = 0; step < 512; step++) {
            var key = keys.get(random.nextInt(keys.size()));
            int amount = 1 + random.nextInt(640);
            boolean insert = random.nextBoolean();
            if (step % 11 == 0) {
                int slot = random.nextInt(slots.length);
                slots[slot] = key.toStack(1 + random.nextInt(64));
                inv.setStackInSlot(slot, slots[slot].copy());
            }
            if (step % 53 == 0) {
                slots[0] = GOLD.toStack(32);
                slots[2] = ItemStack.EMPTY;
                inv.setSlotStacks(Map.of(0, slots[0].copy(), 2, slots[2]), Set.of(0, 2));
            }
            long simulated = insert ? cell.insert(key, amount, SIMULATE, null) : cell.extract(key, amount, SIMULATE, null);
            verify(slots, cell, inv);
            int expected = reference(slots, key, amount, insert);
            long actual = insert ? cell.insert(key, amount, MODULATE, null) : cell.extract(key, amount, MODULATE, null);
            check(actual == expected && simulated == expected, name + " 转移量不符：" + step);
            verify(slots, cell, inv);
            if (step % 64 == 63) {
                cell.persist();
                stack = stack.copy();
                cell = StorageCells.getCellInventory(stack, null);
                // fromStack 会替换内部处理器，必须在元件打开后再获取当前实例。
                var wrapper = CellWrapperHelper.getWrapperForRead(stack);
                cell.getAvailableStacks();
                inv = wrapper.getInventoryHandler();
                verify(slots, cell, inv);
            }
        }
        System.out.println("SC_CHECK PASS 512 transfers + external edits + reload: " + name);
    }

    @GameTest(template = "village/plains/houses/plains_small_house_1", batch = "index")
    public static void index(GameTestHelper h) {
        for (var name : List.of("diamond_chest", "diamond_barrel", "backpack")) randomTransfers(name);
        var box = storage("diamond_chest");
        var cell = StorageCells.getCellInventory(box, null);
        cell.insert(IRON, 32, MODULATE, null);
        var inv = CellWrapperHelper.getWrapperForRead(box).getInventoryHandler();
        List<Integer> changed = new ArrayList<>();
        inv.addListener(changed::add);
        check(cell.insert(IRON, 160, MODULATE, null) == 160, "跨槽补入");
        check(changed.equals(List.of(0, 1, 2)), "精妙监听顺序：" + changed);
        check(cell.getAvailableStacks().get(IRON) == 192, "批量写入后统计错误");
        // 故意绕过通知，第二个候选槽检查失败前，第一个槽也不得提前写入。
        inv.getStackInSlot(1).shrink(1);
        check(cell.extract(IRON, 192, MODULATE, null) == 191 && cell.getStatus() == CellState.EMPTY, "异常回退重复扣除");
        inv.setBaseSlotLimit(128);
        check(cell.insert(GOLD, 128, MODULATE, null) == 128, "上限改动");
        cell.persist();
        var summary = CellSummaryHelper.snapshot(box);
        check(summary.usedSlots() == 1 && summary.maxPerSlot() == 128, "升级后未重算汇总");
        CellSummaryTicker.detached(box);
        check(CellItemIndex.get(inv, 1, false) == null, "取出后未清除索引");
        check(cell.extract(GOLD, 128, MODULATE, null) == 128, "取出后重用失败");
        System.out.println("SC_CHECK PASS batch listeners + fallback + resized limit");
        upgradeChecks();
        h.succeed();
    }

    private static void upgradeChecks() {
        var box = storage("diamond_chest");
        var upgrades = CellWrapperHelper.getUpgradeInventory(box);
        check(upgrades.insertItem(3, storage("stack_upgrade_omega_tier"), false).isEmpty(), "Omega 安装");
        var cell = StorageCells.getCellInventory(box, null);
        long amount = (long) Integer.MAX_VALUE + 65;
        check(cell.insert(IRON, amount, SIMULATE, null) == amount, "跨整数上限模拟");
        check(cell.insert(IRON, amount, MODULATE, null) == amount, "跨整数上限存入");
        cell.persist();
        check(CellSummaryHelper.snapshot(box).totalCount() == amount, "大容量汇总溢出");
        var reopened = StorageCells.getCellInventory(box.copy(), null);
        check(reopened.getAvailableStacks().get(IRON) == amount, "大容量重开丢失");
        check(reopened.extract(IRON, Long.MAX_VALUE, MODULATE, null) == amount, "大容量提取错误");

        var infinite = storage("diamond_chest");
        var cards = CellWrapperHelper.getUpgradeInventory(infinite);
        check(cards.insertItem(3, storage("survival_infinity_upgrade"), false).isEmpty(), "无限升级安装");
        var source = StorageCells.getCellInventory(infinite, null);
        check(source.insert(IRON, 32, MODULATE, null) == 32 && source.getStatus() == CellState.EMPTY,
                "无限槽状态");
        long before = source.getAvailableStacks().get(IRON);
        check(source.extract(IRON, 1, MODULATE, null) == 1
                && source.getAvailableStacks().get(IRON) == before, "无限槽错误扣除");
        System.out.println("SC_CHECK PASS omega + infinity");
    }

    @GameTest(template = "village/plains/houses/plains_small_house_1", batch = "powered_io", timeoutTicks = 220)
    public static void poweredPort(GameTestHelper h) {
        var portPos = new BlockPos(2, 2, 2);
        var drivePos = portPos.east();
        h.setBlock(portPos, AEBlocks.IO_PORT.block());
        h.setBlock(drivePos, AEBlocks.DRIVE.block());
        h.setBlock(portPos.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        var port = (IOPortBlockEntity) h.getBlockEntity(portPos);
        var drive = (DriveBlockEntity) h.getBlockEntity(drivePos);
        var input = port.getInternalInventory();
        drive.getInternalInventory().setItemDirect(0, storage("diamond_barrel"));
        var box = storage("diamond_chest");
        var cell = StorageCells.getCellInventory(box, null);
        check(cell.insert(IRON, 4033, MODULATE, null) == 4033, "端口初始库存");
        cell.persist();
        input.setItemDirect(0, box);
        h.succeedWhen(() -> {
            h.assertTrue(!input.getStackInSlot(6).isEmpty(), "端口尚未输出");
            var destination = drive.getOriginalCellInventory(0);
            h.assertTrue(destination != null && destination.getAvailableStacks().get(IRON) == 4033, "跨 tick 搬运数量错误");
            h.assertTrue(ItemStack.matches(input.getStackInSlot(6), storage("diamond_chest")), "端口空箱不能堆叠");
            System.out.println("SC_CHECK PASS powered IO -> drive");
        });
    }
}
