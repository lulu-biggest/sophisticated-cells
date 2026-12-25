package com.sophisticatedcells;

import appeng.api.config.Actionable;
import appeng.api.config.FuzzyMode;
import appeng.api.inventories.ISegmentedInventory;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageCells;
import appeng.blockentity.misc.CellWorkbenchBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.blockentity.storage.IOPortBlockEntity;
import appeng.blockentity.storage.ChestBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import com.sophisticatedcells.upgrade.SophisticatedCellWorkbenchItem;
import com.sophisticatedcells.util.CellSummaryHelper;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedstorage.block.ItemContentsStorage;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem;

@GameTestHolder
@PrefixGameTestTemplate(false)
public class TransferChecks {
    private static final AEItemKey IRON = AEItemKey.of(Items.IRON_INGOT);
    private static final AEItemKey GOLD = AEItemKey.of(Items.GOLD_INGOT);

    private static ItemStack storage(String name) {
        String mod = name.equals("backpack") ? "sophisticatedbackpacks" : "sophisticatedstorage";
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(mod, name)));
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new IllegalStateException(reason);
    }

    @GameTest(template = "village/plains/houses/plains_small_house_1", batch = "forge_nbt")
    public static void forgeNbt(GameTestHelper h) {
        for (String name : new String[]{"chest", "diamond_barrel", "limited_diamond_barrel_1"}) {
            var stack = storage(name);
            var original = stack.copy();
            var work = new SophisticatedCellWorkbenchItem(stack);
            var config = work.getConfigInventory(stack);
            check(config.size() == 63, "分区数量：" + name);
            config.setStack(62, new GenericStack(IRON, 1));
            work.setFuzzyMode(stack, FuzzyMode.PERCENT_75);
            check(work.getUpgrades(stack).insertItem(0, AEItems.FUZZY_CARD.stack(), false).isEmpty(), "装卡：" + name);
            var restored = ItemStack.of(stack.save(new net.minecraft.nbt.CompoundTag()));
            var reopened = new SophisticatedCellWorkbenchItem(restored);
            var cell = StorageCells.getCellInventory(restored, null);
            check(reopened.getFuzzyMode(restored) == FuzzyMode.PERCENT_75
                    && cell.insert(IRON, 1, Actionable.SIMULATE, null) == 1
                    && cell.insert(GOLD, 1, Actionable.SIMULATE, null) == 0, "重载后分区或模糊模式错误：" + name);
            check(AEItems.FUZZY_CARD.isSameAs(reopened.getUpgrades(restored).extractItem(0, 1, false)), "重载后卡片错误");
            reopened.getConfigInventory(restored).setStack(62, null);
            reopened.setFuzzyMode(restored, FuzzyMode.IGNORE_ALL);
            check(ItemStack.matches(restored, original), "清除配置后无法堆叠：" + name + restored.getTag());
        }
        var bagUpgrade = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("sophisticatedbackpacks", "stack_upgrade_tier_1")));
        var box = storage("diamond_chest");
        check(!bagUpgrade.isEmpty() && !CellWrapperHelper.getUpgradeInventory(box).isItemValid(3, bagUpgrade),
                "背包升级不应装进箱子");
        check(ItemStack.matches(box, storage("diamond_chest")), "校验升级改变了空箱");
        System.out.println("SC_CHECK PASS Forge NBT round trip, upgrade isolation and clean tags");
        h.succeed();
    }

    // 直接调用 AE2 的实际搬运方法，验证复制时机，而不是在测试中手动调用 persist() 代替 IO 端口。
    private static ItemStack moveSlot(IOPortBlockEntity port) throws ReflectiveOperationException {
        var move = IOPortBlockEntity.class.getDeclaredMethod("moveSlot", int.class);
        move.setAccessible(true);
        check((boolean) move.invoke(port, 0), "IO 端口搬运失败");
        return port.getInternalInventory().getStackInSlot(6);
    }

    private static void roundTrip(IOPortBlockEntity port, String name) throws ReflectiveOperationException {
        var stack = storage(name);
        var original = stack.copy();
        var cell = StorageCells.getCellInventory(stack, null);
        int gold = name.startsWith("limited") ? 0 : 13;
        check(cell.insert(IRON, 9, Actionable.MODULATE, null) == 9, name + " 存入铁锭");
        if (gold > 0) check(cell.insert(GOLD, gold, Actionable.MODULATE, null) == gold, name + " 存入金锭");
        cell.persist();
        var id = CellWrapperHelper.storageId(stack);
        var inv = port.getInternalInventory();
        check(inv.insertItem(0, stack, false).isEmpty(), name + " 进入端口");
        var input = inv.getStackInSlot(0);
        var io = StorageCells.getCellInventory(input, null);
        check(io.extract(IRON, 64, Actionable.MODULATE, null) == 9, name + " 取出铁锭");
        check(io.extract(GOLD, 64, Actionable.MODULATE, null) == gold, name + " 取出金锭");
        var out = moveSlot(port);
        if (name.equals("backpack")) {
            var summary = CellSummaryHelper.snapshot(out);
            check(summary != null && summary.totalCount() == 0 && summary.usedSlots() == 0, "背包输出汇总未清零");
            check(id != null && id.equals(CellWrapperHelper.storageId(out)), "背包身份被删除");
        } else {
            check(ItemStack.matches(original, out), name + " 清空后无法堆叠");
            check(!ItemContentsStorage.get().has(id), "未回收空记录");
            var taken = inv.extractItem(6, 1, false);
            check(taken == out, "应取出刚刚恢复的同一对象");
            var reused = StorageCells.getCellInventory(taken, null);
            check(reused.insert(IRON, 3, Actionable.MODULATE, null) == 3, "复用原对象写入失败");
            check(!id.equals(CellWrapperHelper.storageId(taken)) && !ItemContentsStorage.get().has(id),
                    "复用时旧缓存复活");
            check(reused.extract(IRON, 64, Actionable.MODULATE, null) == 3, "复用原对象时残留旧物品");
        }
        if (name.equals("backpack")) inv.extractItem(6, 1, false);
        System.out.println("SC_CHECK PASS IO " + name);
    }

    private static void blockedPort(IOPortBlockEntity port) throws ReflectiveOperationException {
        var inv = port.getInternalInventory();
        for (int i = 6; i < 12; i++) inv.setItemDirect(i, AEItems.ITEM_CELL_1K.stack());
        var box = storage("diamond_chest");
        inv.setItemDirect(0, box);
        var cell = StorageCells.getCellInventory(box, null);
        cell.insert(IRON, 1, Actionable.MODULATE, null);
        cell.extract(IRON, 1, Actionable.MODULATE, null);
        var id = CellWrapperHelper.storageId(box);
        var move = IOPortBlockEntity.class.getDeclaredMethod("moveSlot", int.class);
        move.setAccessible(true);
        check(!(boolean) move.invoke(port, 0) && inv.getStackInSlot(0) == box, "输出区已满仍移走输入");
        check(id.equals(CellWrapperHelper.storageId(box)) && ItemContentsStorage.get().has(id), "提前清理");
        check(CellSummaryHelper.snapshot(box).totalCount() == 0, "输出阻塞时提示未更新");
        for (int i = 6; i < 12; i++) inv.extractItem(i, 1, false);
        check(ItemStack.matches(moveSlot(port), storage("diamond_chest")), "解除阻塞后未恢复");
        inv.extractItem(6, 1, false);
        System.out.println("SC_CHECK PASS blocked IO output");
    }

    private static void fluids() {
        var bag = storage("backpack");
        // 未打开过的背包只有占位升级仓，先像实际使用一样初始化库存。
        CellWrapperHelper.getWrapperForRead(bag).getInventoryHandler().setStackInSlot(0, new ItemStack(Items.IRON_INGOT));
        var tank = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("sophisticatedbackpacks", "tank_upgrade")));
        check(!tank.isEmpty() && CellWrapperHelper.getUpgradeInventory(bag).insertItem(3, tank, false).isEmpty(),
                "背包安装储罐");
        var cell = StorageCells.getCellInventory(bag, null);
        var water = AEFluidKey.of(Fluids.WATER);
        check(cell.extract(IRON, 1, Actionable.MODULATE, null) == 1, "从有储罐的背包取出物品");
        check(cell.insert(water, 1000, Actionable.MODULATE, null) == 1000, "流体写入");
        check(cell.extract(water, 250, Actionable.MODULATE, null) == 250, "部分取出流体");
        cell.persist();
        var summary = CellSummaryHelper.snapshot(bag);
        check(summary.fluidAmount() == 750 && summary.totalTanks() == 1 && summary.usedFluidTanks() == 1
                && summary.fluidCapacity() >= 1000, "储罐汇总错误");
        check(cell.extract(water, 750, Actionable.MODULATE, null) == 750, "清空储罐");
        cell.persist();
        check(CellSummaryHelper.snapshot(bag).usedFluidTanks() == 0, "储罐汇总未归零");
        System.out.println("SC_CHECK PASS fluid summary");
    }

    private static void protectedStorage() {
        for (var kind : new String[]{"locked", "double", "packed", "extended", "unknown", "card", "upgrade", "other"}) {
            var box = storage("diamond_chest");
            if (kind.equals("other")) {
                // 精妙本体先创建的存储，即使其余数据相同也不能回收。
                new net.p3pp3rf1y.sophisticatedstorage.item.StackStorageWrapper(box).ensureContentsUuid();
            }
            var cell = StorageCells.getCellInventory(box, null);
            check(cell.insert(IRON, 1, Actionable.MODULATE, null) == 1, "构造受保护库存");
            check(cell.extract(IRON, 1, Actionable.MODULATE, null) == 1, "清空受保护库存");
            cell.persist();
            var id = CellWrapperHelper.storageId(box);
            var raw = ItemContentsStorage.get().getStorageContents(id).orElseThrow();
            switch (kind) {
                case "locked" -> StorageBlockItem.setLocked(box, true);
                case "double" -> ChestBlockItem.setDoubleChest(box, true);
                case "packed" -> WoodStorageBlockItem.setPacked(box, true);
                case "extended" -> StorageBlockItem.setNumberOfInventorySlots(box, 120);
                case "unknown" -> raw.getCompound("storageWrapper").putString("other_mod", "keep");
                case "card" -> check(CellWrapperHelper.getUpgradeInventory(box)
                        .insertItem(0, AEItems.INVERTER_CARD.stack(), false).isEmpty(), "安装反向卡");
                case "upgrade" -> check(CellWrapperHelper.getUpgradeInventory(box)
                        .insertItem(3, storage("stack_upgrade_tier_1"), false).isEmpty(), "安装堆叠升级");
            }
            CellSummaryTicker.detached(box);
            if (kind.equals("upgrade")) {
                check(CellSummaryHelper.snapshot(box).maxPerSlot() > 64, "堆叠升级容量没有更新");
            }
            check(id.equals(CellWrapperHelper.storageId(box)) && ItemContentsStorage.get().has(id),
                    "误清理：" + kind);
        }
        System.out.println("SC_CHECK PASS protected storage");
    }

    private static void partialTransfer(GameTestHelper h, IOPortBlockEntity port) throws ReflectiveOperationException {
        var pos = new BlockPos(3, 2, 2);
        h.setBlock(pos, AEBlocks.CELL_WORKBENCH.block());
        var bench = (CellWorkbenchBlockEntity) h.getBlockEntity(pos);
        var cells = bench.getSubInventory(ISegmentedInventory.CELLS);
        var bag = storage("backpack");
        var wrapper = CellWrapperHelper.getWrapperForRead(bag);
        wrapper.getInventoryHandler().setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 9));
        wrapper.getInventoryHandler().setStackInSlot(1, new ItemStack(Items.GOLD_INGOT, 13));
        var inv = port.getInternalInventory();
        inv.setItemDirect(0, bag);
        check(CellSummaryHelper.snapshot(bag).totalCount() == 22, "背包首次进入设备没有同步");
        var io = StorageCells.getCellInventory(bag, null);
        check(io.extract(IRON, 9, Actionable.MODULATE, null) == 9, "取出铁");
        check(io.extract(GOLD, 8, Actionable.MODULATE, null) == 8, "取出金");
        moveSlot(port);
        cells.setItemDirect(0, inv.extractItem(6, 1, false));
        var result = cells.getStackInSlot(0);
        var summary = CellSummaryHelper.snapshot(result);
        check(summary.totalCount() == 5 && summary.usedSlots() == 1 && summary.totalSlots() == 27,
                "背包部分转移进入工作台显示错误");
        inv.setItemDirect(0, cells.extractItem(0, 1, false));
        var second = StorageCells.getCellInventory(inv.getStackInSlot(0), null);
        check(second.extract(GOLD, 64, Actionable.MODULATE, null) == 5, "剩余金锭数量错误");
        moveSlot(port);
        cells.setItemDirect(0, inv.extractItem(6, 1, false));
        check(CellSummaryHelper.snapshot(cells.getStackInSlot(0)).totalCount() == 0, "工作台残留非空缓存");
        System.out.println("SC_CHECK PASS backpack GUI -> IO -> workbench");
    }

    private static void driveRoundTrip(GameTestHelper h, IOPortBlockEntity port) throws ReflectiveOperationException {
        var pos = new BlockPos(2, 2, 3);
        var drive = (DriveBlockEntity) h.getBlockEntity(pos);
        var box = storage("diamond_chest");
        box.setHoverName(Component.literal("test"));
        box.getOrCreateTag().putString("other_mod", "keep");
        new SophisticatedCellWorkbenchItem(box).getConfigInventory(box).setStack(0, new GenericStack(IRON, 1));
        var original = box.copy();
        drive.getInternalInventory().setItemDirect(0, box);
        var cell = drive.getOriginalCellInventory(0);
        check(cell != null, "驱动器尚未初始化");
        check(cell.insert(IRON, 10, Actionable.MODULATE, null) == 10, "驱动器存入");
        check(cell.insert(GOLD, 10, Actionable.MODULATE, null) == 0, "白名单未生效");
        var removed = drive.getInternalInventory().extractItem(0, 1, false);
        check(CellSummaryHelper.snapshot(removed).totalCount() == 10, "驱动器退出未同步");
        var inv = port.getInternalInventory();
        inv.setItemDirect(0, removed);
        var io = StorageCells.getCellInventory(removed, null);
        check(io.extract(IRON, 10, Actionable.MODULATE, null) == 10, "端口清空");
        moveSlot(port);
        var out = inv.extractItem(6, 1, false);
        check(ItemStack.matches(original, out), "同配置空箱不可堆叠，或自定义数据丢失");
        h.setBlock(pos, AEBlocks.CHEST.block());
        var chest = (ChestBlockEntity) h.getBlockEntity(pos);
        chest.setCell(out);
        var real = StorageCells.getCellInventory(chest.getCell(), null);
        check(real.insert(IRON, 25, Actionable.MODULATE, null) == 25, "ME 箱子复用");
        check(real.extract(IRON, 5, Actionable.MODULATE, null) == 5, "ME 箱子取出");
        var finalStack = chest.getInternalInventory().extractItem(1, 1, false);
        check(CellSummaryHelper.snapshot(finalStack).totalCount() == 20, "ME 箱子离开前未结算");
        System.out.println("SC_CHECK PASS drive -> IO -> ME chest and whitelist");
    }

    @GameTest(template = "village/plains/houses/plains_small_house_1", batch = "transfer")
    public static void transfers(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, AEBlocks.IO_PORT.block());
        var port = (IOPortBlockEntity) h.getBlockEntity(pos);
        try {
            if (Boolean.getBoolean("sc.bench")) TransferBench.run(port);
            for (var name : new String[]{"backpack", "diamond_chest", "diamond_barrel", "limited_diamond_barrel_1"}) {
                roundTrip(port, name);
            }
            protectedStorage();
            blockedPort(port);
            fluids();
            partialTransfer(h, port);
            h.setBlock(new BlockPos(2, 2, 3), AEBlocks.DRIVE.block());
            var bag = storage("backpack");
            var cell = StorageCells.getCellInventory(bag, null);
            cell.insert(IRON, 5, Actionable.MODULATE, null);
            cell.insert(GOLD, 7, Actionable.MODULATE, null);
            h.runAfterDelay(3, () -> {
                try {
                    check(CellSummaryHelper.snapshot(bag).totalCount() == 12, "tick 末未结算全部变更");
                    System.out.println("SC_CHECK PASS end of tick");
                    driveRoundTrip(h, port);
                    h.succeed();
                } catch (Throwable e) {
                    System.out.println("SC_CHECK ERROR " + e);
                    e.printStackTrace();
                    h.fail(e.toString());
                }
            });
        } catch (Throwable e) {
            System.out.println("SC_CHECK ERROR " + e);
            e.printStackTrace();
            h.fail(e.toString());
        }
    }
}