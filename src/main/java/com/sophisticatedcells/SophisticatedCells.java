package com.sophisticatedcells;

import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedstorage.item.BarrelBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Sophisticated-Cells。
 *
 * <p>让精妙存储（Sophisticated Storage / Backpacks）的箱子、木桶和背包，
 * 作为 AE2 存储元件直接放进 ME 驱动器使用，容量、类型与升级行为与原容器一致。</p>
 */
@Mod(SophisticatedCells.MODID)
public class SophisticatedCells {

    public static final String MODID = "sophisticated_cells";
    public static final Logger LOGGER = LoggerFactory.getLogger(SophisticatedCells.class);

    public SophisticatedCells(FMLJavaModLoadingContext context) {
        CellDropHandler.REGISTRY.register(context.getModEventBus());
        SophisticatedCellHandler.register();
        LOGGER.info("[Sophisticated-Cells] registered AE2 cell handler for Sophisticated containers");

        context.getModEventBus().addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(SophisticatedCells::registerUpgradeCardAssociations);
    }

    /**
     * 把「精妙容器 × 模糊卡/反向卡/溢出销毁卡」注册进 AE2 的升级关联表。
     *
     * <p>AE2 的升级仓库按「卡、容器」这个顺序查询上限，顺序颠倒会使单件的
     * {@code insertItem} 被拒绝。共用一个提示分组，避免逐行列出所有材质和等级。</p>
     */
    private static void registerUpgradeCardAssociations() {
        int registered = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof ChestBlockItem || item instanceof BarrelBlockItem || item instanceof BackpackItem) {
                Upgrades.add(AEItems.FUZZY_CARD.asItem(), item, 1, "mod.sophisticated_cells.name");
                Upgrades.add(AEItems.INVERTER_CARD.asItem(), item, 1, "mod.sophisticated_cells.name");
                Upgrades.add(AEItems.VOID_CARD.asItem(), item, 1, "mod.sophisticated_cells.name");
                registered++;
            }
        }
        LOGGER.info("[Sophisticated-Cells] linked AE2 upgrade cards to {} container items", registered);
    }
}