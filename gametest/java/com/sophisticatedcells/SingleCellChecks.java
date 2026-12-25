package com.sophisticatedcells;

import appeng.api.config.Actionable;
import appeng.api.config.FuzzyMode;
import com.sophisticatedcells.util.CellData;
import appeng.api.inventories.ISegmentedInventory;
import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.StorageCell;
import appeng.blockentity.misc.CellWorkbenchBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.blockentity.storage.IOPortBlockEntity;
import appeng.blockentity.storage.ChestBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.CellWorkbenchMenu;
import appeng.menu.implementations.DriveMenu;
import appeng.menu.implementations.IOPortMenu;
import appeng.menu.implementations.ChestMenu;
import com.sophisticatedcells.upgrade.SophisticatedCellWorkbenchItem;
import com.sophisticatedcells.util.CellCards;
import com.sophisticatedcells.util.CellSummaryHelper;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;

@GameTestHolder
@PrefixGameTestTemplate(false)
public class SingleCellChecks {
    private static void check(boolean ok, String reason) {
        if (!ok) throw new IllegalStateException(reason);
    }

    private static ItemStack storage(String id, int count) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("sophisticatedstorage", id));
        var stack = new ItemStack(item, count);
        check(!stack.isEmpty(), id);
        return stack;
    }

    private static Slot firstHotbarSlot(AEBaseMenu menu) {
        return menu.slots.stream().filter(s -> s.container == menu.getPlayerInventory() && s.getContainerSlot() == 0)
                .findFirst().orElseThrow();
    }

    private static void checkMenu(Player player, AEBaseMenu menu, Slot slot, InternalInventory cells, int index) {
        String device = menu.getClass().getSimpleName();
        var inventory = player.getInventory();
        var playerSlot = firstHotbarSlot(menu);
        var inputs = menu.getSlots(menu instanceof IOPortMenu ? SlotSemantics.MACHINE_INPUT : SlotSemantics.STORAGE_CELL);
        int expectedSlots = menu instanceof DriveMenu ? 10 : menu instanceof IOPortMenu ? 6 : 1;
        check(inputs.size() == expectedSlots, device + " 输入槽数量");
        int slotLimit = slot.getMaxStackSize();
        int invLimit = cells.getSlotLimit(index);
        check(invLimit == (menu instanceof DriveMenu ? 1 : 64), device + " 空槽上限");
        for (String id : new String[]{"diamond_chest", "diamond_barrel", "limited_diamond_barrel_1"}) {
            for (int count : new int[]{2, 64}) {
                var stack = storage(id, count);
                check(stack.isStackable() && !slot.mayPlace(stack), device + " 界面放行整叠");
                check(ItemStack.matches(slot.safeInsert(stack.copy()), stack), device + " 安全插入拆栈");
                for (int button : new int[]{0, 1}) {
                    menu.setCarried(stack.copy());
                    menu.clicked(slot.index, button, ClickType.PICKUP, player);
                    check(ItemStack.matches(slot.getItem(), storage(id, 1))
                            && ItemStack.matches(menu.getCarried(), storage(id, count - 1)), device + " 鼠标点击拆栈");
                    check(slot.getMaxStackSize() == slotLimit && cells.getSlotLimit(index) == invLimit, device + " 占用后上限变化");
                    menu.clicked(slot.index, button, ClickType.PICKUP, player);
                    check(slot.getItem().getCount() == 1 && menu.getCarried().getCount() == count - 1, device + " 鼠标追加");
                    menu.setCarried(ItemStack.EMPTY);
                    menu.clicked(slot.index, button, ClickType.PICKUP, player);
                    check(!slot.hasItem() && ItemStack.matches(menu.getCarried(), storage(id, 1)), device + " 空手取回");
                    menu.setCarried(ItemStack.EMPTY);
                }
                for (int button : new int[]{0, 8, 40}) {
                    inventory.setItem(button, stack.copy());
                    for (int click = 0; click < 2; click++) {
                        menu.clicked(slot.index, button, ClickType.SWAP, player);
                        check(ItemStack.matches(slot.getItem(), storage(id, 1))
                                && ItemStack.matches(inventory.getItem(button), storage(id, count - 1)), device + " 数字键或副手");
                    }
                    inventory.setItem(button, ItemStack.EMPTY);
                    cells.extractItem(index, 1, false);
                }
                inventory.setItem(0, stack.copy());
                for (int click = 1; click <= inputs.size() + 1; click++) {
                    menu.clicked(playerSlot.index, 0, ClickType.QUICK_MOVE, player);
                    int filled = Math.min(count, Math.min(click, inputs.size()));
                    check(inventory.getItem(0).getCount() == count - filled, device + " 第 " + click + " 次快移余量错误");
                    for (int i = 0; i < inputs.size(); i++) {
                        var expected = i < filled ? storage(id, 1) : ItemStack.EMPTY;
                        check(ItemStack.matches(inputs.get(i).getItem(), expected), device + " 快移槽位顺序或数量错误 " + i);
                    }
                    if (menu instanceof IOPortMenu) {
                        check(menu.getSlots(SlotSemantics.MACHINE_OUTPUT).stream().noneMatch(Slot::hasItem), "快移进入输出区");
                    }
                }
                if (count == 64) {
                    int hole = inputs.size() / 2;
                    menu.clicked(inputs.get(hole).index, 0, ClickType.QUICK_MOVE, player);
                    check(!inputs.get(hole).hasItem() && inventory.getItem(0).getCount() == count - inputs.size() + 1,
                            device + " Shift 取回未正常堆叠");
                    menu.clicked(playerSlot.index, 0, ClickType.QUICK_MOVE, player);
                    check(inputs.get(hole).getItem().getCount() == 1 && inventory.getItem(0).getCount() == count - inputs.size(),
                            device + " 未填回空槽");
                }
                for (int i = 0; i < inputs.size(); i++) cells.extractItem(index + i, 1, false);
                inventory.setItem(0, ItemStack.EMPTY);
                for (boolean simulate : new boolean[]{true, false}) {
                    var remainder = cells.insertItem(index, stack, simulate);
                    check(stack.getCount() == count && ItemStack.matches(remainder, storage(id, count - 1))
                            && slot.getItem().getCount() == (simulate ? 0 : 1), device + " 自动化单件拆分");
                }
                check(ItemStack.matches(cells.insertItem(index, stack, false), stack), device + " 自动化整叠追加");
                cells.extractItem(index, 1, false);
            }
            var single = storage(id, 1);
            menu.setCarried(single.copy());
            menu.clicked(slot.index, 0, ClickType.PICKUP, player);
            check(slot.getItem().getCount() == 1 && menu.getCarried().isEmpty(), device + " 拒绝单件");
            check(cells.insertItem(index, single.copy(), false).getCount() == 1, device + " 自动化追加");
            check(!slot.safeInsert(single.copy()).isEmpty(), device + " 直接追加");
            menu.setCarried(single.copy());
            menu.clicked(slot.index, 0, ClickType.PICKUP, player);
            check(slot.getItem().getCount() == 1 && menu.getCarried().getCount() == 1, device + " 同槽追加");
            menu.setCarried(storage(id, 2));
            menu.clicked(slot.index, 0, ClickType.PICKUP, player);
            check(slot.getItem().getCount() == 1 && menu.getCarried().getCount() == 2, device + " 已占用槽位对整叠未原样拒绝");
            menu.setCarried(ItemStack.EMPTY);
            check(cells.extractItem(index, 1, false).getCount() == 1, device + " 取回单件");
        }
        check(slot.mayPlace(AEItems.ITEM_CELL_1K.stack()), device + " 原生元件");
        var packed = storage("diamond_chest", 1);
        ChestBlockItem.setDoubleChest(packed, true);
        check(slot.mayPlace(packed), device + " 打包双箱");
        System.out.println("SC_CHECK PASS " + device);
    }

    private static void drive(Player player, DriveBlockEntity drive) {
        var menu = new DriveMenu(4, player.getInventory(), drive);
        var cells = drive.getInternalInventory();
        var slots = menu.getSlots(SlotSemantics.STORAGE_CELL);
        checkMenu(player, menu, slots.get(0), cells, 0);

        // 混装时跳过已有的 AE2 元件，模拟与实际插入均只接受一件。
        var handler = drive.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, drive.getTop()).resolve().orElseThrow();
        var nativeCell = AEItems.ITEM_CELL_1K.stack();
        check(handler.insertItem(0, nativeCell.copy(), false).isEmpty(), "驱动器无法装入原生元件");
        var boxes = storage("chest", 64);
        check(ItemStack.matches(handler.insertItem(0, boxes, false), boxes)
                && ItemStack.matches(slots.get(0).getItem(), nativeCell), "整叠覆盖了原生元件");
        check(handler.insertItem(1, boxes, true).getCount() == 63 && !slots.get(1).hasItem(), "驱动器对外模拟");
        check(handler.insertItem(1, boxes, false).getCount() == 63 && boxes.getCount() == 64
                && slots.get(1).getItem().getCount() == 1, "驱动器对外拆分");
        var source = firstHotbarSlot(menu);
        source.set(boxes.copy());
        menu.clicked(source.index, 0, ClickType.QUICK_MOVE, player);
        check(ItemStack.matches(slots.get(0).getItem(), nativeCell)
                && ItemStack.matches(slots.get(1).getItem(), storage("chest", 1))
                && ItemStack.matches(slots.get(2).getItem(), storage("chest", 1))
                && ItemStack.matches(source.getItem(), storage("chest", 63)), "驱动器混装快移");
        source.set(ItemStack.EMPTY);
        handler.extractItem(2, 1, false);
        handler.extractItem(1, 1, false);
        handler.extractItem(0, 1, false);
    }

    private static void workbench(Player player, CellWorkbenchBlockEntity bench) {
        var menu = new CellWorkbenchMenu(1, player.getInventory(), bench);
        var cells = bench.getSubInventory(ISegmentedInventory.CELLS);
        var slot = menu.getSlots(SlotSemantics.STORAGE_CELL).get(0);
        checkMenu(player, menu, slot, cells, 0);
        check(bench.getConfig().isEmpty(), "拒绝快移后不应添加白名单");
        var pair = storage("diamond_chest", 2);
        var card = AEItems.INVERTER_CARD.stack();
        var upgrade = storage("stack_upgrade_tier_1", 1);
        // 模拟外部模组绕过正常输入，使用直接赋值 API 强塞整叠。
        cells.setItemDirect(0, pair);
        check(bench.getCell() == null && bench.getUpgrades().size() == 0, "整叠可编辑");
        check(StorageCells.getCellInventory(pair, null) == null, "整叠可作为库存");
        check(!slot.mayPlace(pair), "槽位意外放行");
        var adapter = new SophisticatedCellWorkbenchItem(pair);
        adapter.setFuzzyMode(pair, FuzzyMode.PERCENT_75);
        check(CellData.read(pair) == null && adapter.getConfigInventory(pair).size() == 0,
                "仍可编辑整叠的分区或模糊模式");
        check(pair.getCount() == 2 && !CellData.hasCards(pair), "箱子或卡片数量错误");
        // 实际通过菜单拆出一件，只在该件上安装和回收一张反向卡。
        cells.setItemDirect(0, ItemStack.EMPTY);
        menu.setCarried(pair);
        menu.clicked(slot.index, 0, ClickType.PICKUP, player);
        pair = menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        var single = slot.getItem();
        check(single.getCount() == 1 && pair.getCount() == 1, "菜单拆分数量错误");
        var upgrades = bench.getUpgrades();
        for (var testCard : new ItemStack[]{card, AEItems.FUZZY_CARD.stack(), AEItems.VOID_CARD.stack()}) {
            check(upgrades.insertItem(0, testCard.copy(), false).isEmpty(), "单件升级接口拒绝装卡");
            check(!upgrades.insertItem(1, testCard.copy(), false).isEmpty(), "允许安装同种卡两次");
            check(ItemStack.matches(upgrades.extractItem(0, 1, false), testCard), "升级接口未能取回原卡");
        }
        var cardSlot = menu.getSlots(SlotSemantics.UPGRADE).get(0);
        menu.setCarried(card.copy());
        menu.clicked(cardSlot.index, 0, ClickType.PICKUP, player);
        check(menu.getCarried().isEmpty() && ItemStack.matches(upgrades.getStackInSlot(0), card), "无法安装反向卡");
        check(!CellData.hasCards(pair), "另一箱意外带卡");
        var opened = StorageCells.getCellInventory(single, null);
        check(opened != null, "无法打开单件库存");
        // 已创建的适配器或升级仓库也不能在数量异常时继续操作。
        single.grow(1);
        check(upgrades.extractItem(0, 1, false).isEmpty(), "缓存仍可拔卡");
        check(!upgrades.insertItem(3, upgrade.copy(), false).isEmpty(), "缓存仍可装精妙升级");
        check(!upgrades.insertItem(1, AEItems.FUZZY_CARD.stack(), false).isEmpty(), "缓存仍可装 AE2 卡");
        upgrades.setItemDirect(0, ItemStack.EMPTY);
        var iron = AEItemKey.of(Items.IRON_INGOT);
        for (var mode : Actionable.values()) {
            check(opened.insert(iron, 1, mode, null) == 0 && opened.extract(iron, 1, mode, null) == 0, "缓存仍可存取");
        }
        single.shrink(1);
        check(upgrades.insertItem(3, upgrade.copy(), false).isEmpty(), "单件无法装精妙升级");
        check(!upgrades.extractItem(3, 1, false).isEmpty(), "单件无法取回精妙升级");
        check(ItemStack.matches(upgrades.extractItem(0, 1, false), card), "单件未能取回反向卡");
        cells.setItemDirect(0, pair);
        check(bench.getUpgrades().extractItem(0, 1, false).isEmpty(), "反向卡被复制");
        System.out.println("SC_CHECK PASS card conservation and cached guards");
    }

    private static void checkOverflow(StorageCell cell, AEKey key, long amount, long accepted, String reason) {
        check(cell.insert(key, amount, Actionable.SIMULATE, null) == accepted, reason + "（模拟）");
        check(cell.insert(key, amount, Actionable.MODULATE, null) == accepted, reason + "（实际）");
    }

    @GameTest(template = "village/plains/houses/plains_small_house_1", batch = "cell_io")
    public static void cellTransfers(GameTestHelper h) {
        var iron = AEItemKey.of(Items.IRON_INGOT);
        var gold = AEItemKey.of(Items.GOLD_INGOT);
        var box = storage("diamond_chest", 1);
        box.getOrCreateTag().putString("other_mod", "keep");
        int[] saves = {0};
        var cell = StorageCells.getCellInventory(box, () -> saves[0]++);
        var original = box.copy();
        check(cell != null && cell.getStatus() == CellState.EMPTY, "空箱状态灯");
        check(cell.insert(iron, 65, Actionable.SIMULATE, null) == 65, "空箱模拟写入");
        check(ItemStack.matches(original, box) && saves[0] == 0, "模拟写入改变了物品");
        check(cell.insert(iron, 65, Actionable.MODULATE, null) == 65 && saves[0] == 1, "跨槽写入");
        check(cell.getStatus() == CellState.NOT_EMPTY, "部分填充状态灯");
        cell.persist();
        var wrapper = CellWrapperHelper.getWrapperForRead(box);
        var summary = CellSummaryHelper.forTooltip(box, wrapper);
        check(summary.usedSlots() == 2 && summary.totalCount() == 65 && summary.maxPerSlot() == 64, "容量汇总");
        // 模拟客户端的背包缓存仍停留在按 Shift 前，服务端汇总才是本次转移的最终结果。
        var bag = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("sophisticatedbackpacks", "backpack")));
        check(!bag.isEmpty(), "无法创建精妙背包");
        bag.addTagElement(CellSummaryHelper.ROOT_TAG, CellSummaryHelper.read(box).copy());
        var bagWrapper = CellWrapperHelper.getWrapperForRead(bag);
        check(CellSummaryHelper.forTooltip(bag, bagWrapper).totalCount() == 65, "背包缺少汇总回退");
        bagWrapper.getInventoryHandler().setStackInSlot(0, new ItemStack(Items.GOLD_INGOT, 3));
        check(CellSummaryHelper.forTooltip(bag, bagWrapper).totalCount() == 65, "旧缓存覆盖了服务端汇总");
        CellSummaryHelper.refresh(bag, bagWrapper);
        var live = CellSummaryHelper.forTooltip(bag, bagWrapper);
        check(live.totalCount() == 3 && live.usedSlots() == 1, "服务端更新未生效");
        System.out.println("SC_CHECK PASS backpack authoritative summary");
        check(box.getTag().contains("other_mod"), "覆盖了无关组件");
        check(!CellSummaryHelper.refresh(box, wrapper), "重复刷新写入了相同汇总");
        check(cell.extract(iron, 65, Actionable.SIMULATE, null) == 65 && saves[0] == 1, "模拟取出");
        long capacity = (long) wrapper.getInventoryHandler().getSlots() * summary.maxPerSlot();
        check(cell.insert(iron, capacity, Actionable.MODULATE, null) == capacity - 65, "合并后填满空槽");
        check(cell.getStatus() == CellState.FULL, "满箱状态灯");
        check(cell.extract(iron, 1, Actionable.MODULATE, null) == 1
                && cell.getStatus() == CellState.TYPES_FULL, "类型满状态灯");
        checkOverflow(cell, gold, 7, 0, "无卡时吞掉了新种类");

        var work = new SophisticatedCellWorkbenchItem(box);
        var upgrades = work.getUpgrades(box);
        check(upgrades.insertItem(0, AEItems.VOID_CARD.stack(), false).isEmpty(), "安装溢出销毁卡");
        // 每格都有铁锭，尚能放一个铁锭，但没有空格放金锭。
        int beforeVoid = saves[0];
        checkOverflow(cell, gold, 7, 7, "未分区且无空槽时未销毁新种类");
        checkOverflow(cell, AEFluidKey.of(Fluids.WATER), 1000, 0, "满槽箱子吞掉了新流体");
        check(cell.extract(gold, 7, Actionable.SIMULATE, null) == 0 && saves[0] == beforeVoid
                && cell.getStatus() == CellState.TYPES_FULL, "纯销毁改动了库存");
        check(cell.insert(iron, 7, Actionable.SIMULATE, null) == 7 && cell.getStatus() == CellState.TYPES_FULL
                && cell.insert(iron, 7, Actionable.MODULATE, null) == 7 && cell.getStatus() == CellState.FULL,
                "未先填满最后一格再销毁溢出部分");
        checkOverflow(cell, gold, 7, 7, "未分区且全满时未销毁新种类");
        var config = work.getConfigInventory(box);
        config.setStack(0, new GenericStack(gold, 1));
        checkOverflow(cell, iron, 7, 0, "销毁了白名单拒收的已有种类");
        checkOverflow(cell, AEItemKey.of(Items.DIAMOND), 7, 0, "销毁了白名单拒收的新种类");
        checkOverflow(cell, gold, 7, 7, "未销毁白名单允许的新种类");
        check(upgrades.insertItem(1, AEItems.INVERTER_CARD.stack(), false).isEmpty(), "安装反向卡");
        checkOverflow(cell, iron, 7, 7, "未销毁黑名单允许的已有种类");
        checkOverflow(cell, gold, 7, 0, "销毁了黑名单拒收的新种类");
        System.out.println("SC_CHECK PASS item overflow, partitions and fluid guard");
        check(upgrades.insertItem(2, AEItems.FUZZY_CARD.stack(), false).isEmpty(), "安装模糊卡");
        work.setFuzzyMode(box, FuzzyMode.PERCENT_75);
        check(CellCards.read(box).equals(new CellCards(true, true, true)), "升级卡读取");
        check(cell.insert(gold, 7, Actionable.SIMULATE, null) == 0, "模糊黑名单未生效");
        check(!upgrades.extractItem(0, 1, false).isEmpty()
                && cell.insert(iron, 7, Actionable.SIMULATE, null) == 0, "拔卡后仍然销毁");
        check(cell.extract(iron, capacity, Actionable.MODULATE, null) == capacity, "满箱取回数量错误");
        cell.persist();
        check(cell.getStatus() == CellState.EMPTY && CellSummaryHelper.forTooltip(box, wrapper).totalCount() == 0,
                "清空后状态或汇总错误");
        System.out.println("SC_CHECK PASS transfers, summaries, indicators, partition and card changes");
        h.succeed();
    }

    @GameTest(template = "village/plains/houses/plains_small_house_1", batch = "cell_slots")
    public static void singleCells(GameTestHelper h) {
        var player = new net.minecraftforge.common.util.FakePlayer(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "cell-tester"));
        var pos = new BlockPos(2, 2, 2);
        try {
            h.setBlock(pos, AEBlocks.DRIVE.block());
            drive(player, (DriveBlockEntity) h.getBlockEntity(pos));
            h.setBlock(pos, AEBlocks.CHEST.block());
            var chest = (ChestBlockEntity) h.getBlockEntity(pos);
            var menu = new ChestMenu(2, player.getInventory(), chest);
            checkMenu(player, menu, menu.getSlots(SlotSemantics.STORAGE_CELL).get(0), chest.getInternalInventory(), 1);
            check(chest.getInternalInventory().getSlotLimit(0) > 1, "普通输入槽被限制");
            h.setBlock(pos, AEBlocks.IO_PORT.block());
            var port = (IOPortBlockEntity) h.getBlockEntity(pos);
            var ioMenu = new IOPortMenu(3, player.getInventory(), port);
            var io = port.getInternalInventory();
            checkMenu(player, ioMenu, ioMenu.getSlots(SlotSemantics.MACHINE_INPUT).get(0), io, 0);
            var handler = port.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, port.getTop()).resolve().orElseThrow();
            var full = storage("diamond_chest", 64);
            check(handler.insertItem(0, full, true).getCount() == 63 && io.isEmpty(), "端口对外模拟");
            check(handler.insertItem(0, full, false).getCount() == 63 && full.getCount() == 64, "端口对外输入");
            check(handler.insertItem(0, full, false).getCount() == 64, "端口对外输入追加");
            io.extractItem(0, 1, false);
            for (int click = 1; click <= 7; click++) {
                int expected = click <= 6 ? 63 : 64;
                check(io.simulateAdd(full).getCount() == expected, "端口批量模拟");
                check(io.addItems(full).getCount() == expected && full.getCount() == 64, "端口批量插入");
                for (int i = 0; i < io.size(); i++) {
                    check(io.getStackInSlot(i).getCount() == (i < Math.min(6, click) ? 1 : 0), "端口批量插入越界");
                }
            }
            for (int i = 0; i < 6; i++) io.extractItem(i, 1, false);
            for (int i = 0; i < io.size(); ++i) {
                if (i >= 6) check(io.insertItem(i, full, false).getCount() == 64, "输出区接收了异常整叠");
                check(io.insertItem(i, storage("diamond_chest", 1), false).isEmpty(), "端口无法接收单件");
                check(!io.insertItem(i, storage("diamond_chest", 1), false).isEmpty(), "端口合并了两件元件");
                check(io.getStackInSlot(i).getCount() == 1 && io.getSlotLimit(i) == 64, "端口槽位上限变化");
            }
            h.setBlock(pos, AEBlocks.CELL_WORKBENCH.block());
            workbench(player, (CellWorkbenchBlockEntity) h.getBlockEntity(pos));
            h.succeed();
        } catch (Throwable error) {
            System.out.println("SC_CHECK ERROR " + error);
            error.printStackTrace();
            h.fail(error.toString());
        }
    }
}