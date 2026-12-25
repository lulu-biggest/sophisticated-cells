package com.sophisticatedcells;

import appeng.api.config.FuzzyMode;
import com.sophisticatedcells.util.CellData;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.core.definitions.AEItems;
import com.sophisticatedcells.upgrade.SophisticatedCellWorkbenchItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedstorage.Config;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem;

@GameTestHolder
@PrefixGameTestTemplate(false)
public class DoubleChecks {
    private ServerLevel level;
    private Player player;
    private BlockPos a, b;
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private static void check(boolean ok, String msg) {
        if (!ok) throw new IllegalStateException(msg);
    }

    private static ItemStack item(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("sophisticatedstorage", name)));
    }

    // 位标记：1 = 第 13 槽白名单，2 = 非默认模糊模式，4 = 三张 AE2 卡。
    private static ItemStack box(int flags) {
        var stack = item("diamond_chest");
        WoodStorageBlockItem.setWoodType(stack, WoodType.OAK);
        var work = new SophisticatedCellWorkbenchItem(stack);
        if ((flags & 1) != 0) {
            work.getConfigInventory(stack).setStack(12, new GenericStack(AEItemKey.of(Items.IRON_INGOT), 1));
        }
        if ((flags & 2) != 0) {
            work.setFuzzyMode(stack, FuzzyMode.PERCENT_75);
        }
        if ((flags & 4) != 0) {
            var slots = work.getUpgrades(stack);
            slots.setItemDirect(0, AEItems.FUZZY_CARD.stack());
            slots.setItemDirect(1, AEItems.INVERTER_CARD.stack());
            slots.setItemDirect(2, AEItems.VOID_CARD.stack());
        }
        return stack;
    }

    private static void expect(ItemStack stack, int flags, String stage) {
        var expected = box(flags);
        check(java.util.Objects.equals(CellData.read(expected), CellData.read(stack)), stage + " expected " + flags);
    }

    private ChestBlockEntity chest(BlockPos pos) {
        return (ChestBlockEntity)level.getBlockEntity(pos);
    }

    private void place(BlockPos pos, ItemStack stack) {
        var inHand = stack.copy();
        player.setItemInHand(HAND, inHand);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
        var context = new BlockPlaceContext(player, HAND, inHand, hit);
        check(((BlockItem)stack.getItem()).place(context).consumesAction(), "place");
    }

    private void pair(int first, int second, boolean join) {
        for (var pos : new BlockPos[]{a, b}) {
            // Forge 的箱子在检查胶带前会先检查上方是否有方块挡住开盖。
            level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        }
        place(a, box(first));
        place(b, box(second));
        for (var pos : new BlockPos[]{a, b}) {
            check((level.getBlockState(pos).getValue(ChestBlock.TYPE)!=ChestType.SINGLE) == join, "join "+first+", "+second);
        }
    }

    private void tape(BlockPos pos, boolean allowed) {
        var tape = item("packing_tape");
        player.setItemInHand(HAND, tape);
        player.setShiftKeyDown(true);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        check(level.getBlockState(pos).use(level, player, HAND, hit).consumesAction(), "packing tape interaction");
        player.setShiftKeyDown(false);
        check(chest(a).isPacked() == allowed && chest(b).isPacked() == allowed, "tape "+allowed);
        if (!allowed) check(tape.getDamageValue() == 0, "tape used on conflict");
    }

    private boolean blocked(BlockPos pos) {
        var event = new BlockEvent.BreakEvent(level, pos, level.getBlockState(pos), player);
        CellDropHandler.onBreak(event);
        return event.isCanceled();
    }

    private ItemStack mine(BlockPos pos, boolean whole, boolean early) {
        check(!blocked(pos), "unexpected block");
        var tool = new ItemStack(Items.DIAMOND_AXE);
        player.setItemInHand(HAND, tool);
        var be = chest(pos);
        var block = be.getBlockState().getBlock();
        var state = be.getBlockState();
        // 覆盖先生成掉落物的路径，以及玩家挖掘时先移除方块的路径。
        if (early) {
            level.destroyBlock(pos, true, player);
        } else {
            check(state.onDestroyedByPlayer(level, pos, player, true, level.getFluidState(pos)), "remove");
            block.destroy(level, pos, state);
            block.playerDestroy(level, player, pos, state, be, tool);
        }
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2), e->e.getItem().is(block.asItem()));
        check(drops.size() == 1, "drop count "+drops.size());
        var result = drops.get(0).getItem().copy();
        drops.get(0).discard();
        check(ChestBlockItem.isDoubleChest(result) == whole, "drop kind "+whole);
        if (whole) check(level.isEmptyBlock(a) && level.isEmptyBlock(b), "other half survived");
        return result;
    }

    private void run() {
        pair(0, 0, true);
        for (int flags : new int[]{1, 2, 4, 7}) {
            pair(flags, flags, false);
            expect(mine(a, false, false), flags, "independent A");
            expect(mine(b, false, false), flags, "independent B");
        }
        System.out.println("SC_CHECK PASS merge restrictions");
        for (int side : new int[]{0, 1}) {
            for (int first : new int[]{0, 1}) {
                var from = first == 0?a:b;
                var rest = first == 0?b:a;
                var left = side == 0?7:0;
                var right = side == 1?7:0;
                pair(left, right, true);
                expect(mine(from, false, false), first == side?7:0, "split first "+side+first);
                expect(mine(rest, false, false), first == side?0:7, "split rest "+side+first);
                for (boolean early : new boolean[]{false, true}) {
                    pair(left, right, true);
                    tape(rest, true);
                    var packed = mine(from, true, early);
                    expect(packed, 7, "packed "+side+first+" "+early);
                    place(a, packed);
                    check(chest(a).isMainChest() && !chest(b).isMainChest(), "main after place");
                    if (early) {
                        expect(mine(a, false, false), 7, "split main");
                        expect(mine(b, false, false), 0, "split secondary");
                    } else {
                        expect(mine(b, false, false), 0, "split secondary");
                        expect(mine(a, false, false), 7, "split main");
                    }
                }
            }
        }
        System.out.println("SC_CHECK PASS both sides, both orders, tape and re-placement");
        // 模拟旧存档：合并后另给第二侧加卡，检查胶带不被消耗且拆分各自保留配置。
        pair(1, 0, true);
        chest(b).getPersistentData().put(CellData.KEY, CellData.read(box(4)).copy());
        tape(a, false);
        expect(mine(a, false, false), 1, "legacy split A");
        expect(mine(b, false, false), 4, "legacy split B");
        // 只在测试服务器中临时开启自动打包，并核实普通物品库存也留在双箱中。
        Config.COMMON.dropPacked.set(true);
        for (var pos : new BlockPos[]{a, b}) {
            pair(0, 7, true);
            var main = chest(a).getMainChestBlockEntity();
            main.getStorageWrapper().getInventoryHandler().setStackInSlot(0, new ItemStack(Items.GOLD_INGOT, 3));
            var packed = mine(pos, true, false);
            expect(packed, 7, "auto");
            place(a, packed);
            check(chest(a).getStorageWrapper().getInventoryHandler().getStackInSlot(0).getCount() == 3, "lost items");
            chest(b).getPersistentData().put(CellData.KEY, CellData.read(box(1)).copy());
            check(blocked(a) && blocked(b), "legacy auto");
            chest(a).getStorageWrapper().getInventoryHandler().setStackInSlot(0, ItemStack.EMPTY);
            check(!blocked(a) && !blocked(b), "legacy empty");
            expect(mine(b, false, false), 1, "auto empty B");
            expect(mine(a, false, false), 7, "auto empty A");
        }
        System.out.println("SC_CHECK PASS automatic packing, old conflicts and inventory");
    }

    @GameTest(template="village/plains/houses/plains_small_house_1")
    public static void verifyDoubles(GameTestHelper h) {
        var t = new DoubleChecks();
        t.level = h.getLevel();
        t.a = h.absolutePos(new BlockPos(2, 2, 2));
        t.player = new net.minecraftforge.common.util.FakePlayer(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "cell-tester"));
        t.b = t.a.relative(t.player.getDirection().getClockWise());
        boolean before = Config.COMMON.dropPacked.get();
        Config.COMMON.dropPacked.set(false);
        try {
            t.run();
            h.succeed();
        } catch (Throwable error) {
            System.out.println("SC_CHECK ERROR "+error);
            error.printStackTrace();
            h.fail(error.toString());
        } finally {
            Config.COMMON.dropPacked.set(before);
        }
    }
}