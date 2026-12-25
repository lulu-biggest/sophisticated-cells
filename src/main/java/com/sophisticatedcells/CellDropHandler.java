package com.sophisticatedcells;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.sophisticatedcells.util.CellData;
import com.sophisticatedcells.util.DoubleChestCells;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedstorage.Config;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.WoodStorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.item.BarrelBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;

/** 精妙重新生成箱桶掉落物时，补回放置时保存在方块实体中的 AE2 元件配置。 */
@EventBusSubscriber(modid = SophisticatedCells.MODID)
public final class CellDropHandler extends LootModifier {
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> REGISTRY =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, SophisticatedCells.MODID);
    private static final Codec<CellDropHandler> CODEC = RecordCodecBuilder.create(instance ->
            codecStart(instance).apply(instance, CellDropHandler::new));

    static {
        REGISTRY.register("restore_config", () -> CODEC);
    }

    private CellDropHandler(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> drops, LootContext context) {
        if (!(context.getParamOrNull(LootContextParams.BLOCK_ENTITY) instanceof WoodStorageBlockEntity storage)) {
            return drops;
        }
        Item container = storage.getBlockState().getBlock().asItem();
        if (!(container instanceof ChestBlockItem || container instanceof BarrelBlockItem)) return drops;

        // 自定义掉落表产生多个箱子时不可复制卡片。
        ItemStack target = null;
        for (ItemStack drop : drops) {
            if (!drop.is(container)) continue;
            if (target != null || drop.getCount() != 1) return drops;
            target = drop;
        }
        if (target != null && CellData.read(target) == null) {
            var data = storage instanceof ChestBlockEntity chest && ChestBlockItem.isDoubleChest(target)
                    ? DoubleChestCells.forWholeDrop(chest) : DoubleChestCells.cellData(storage);
            if (!data.isEmpty()) CellData.set(target, data.copy());
        }
        return drops;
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