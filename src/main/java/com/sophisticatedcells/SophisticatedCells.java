package com.sophisticatedcells;

import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedstorage.item.BarrelBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 精妙存储元件（Sophisticated Storage Cells）。
 *
 * <p>让精妙存储（Sophisticated Storage / Backpacks）的箱子、木桶和背包，
 * 作为 AE2 存储元件直接放进 ME 驱动器使用，容量、类型与升级行为与原容器一致。</p>
 */
@Mod(SophisticatedCells.MODID)
public class SophisticatedCells {

    public static final String MODID = "sophisticated_cells";
    public static final Logger LOGGER = LoggerFactory.getLogger(SophisticatedCells.class);

    public SophisticatedCells(IEventBus modBus, ModContainer container) {
        SophisticatedCellHandler.register();
        LOGGER.info("[Sophisticated Storage Cells] registered AE2 cell handler for Sophisticated containers");

        modBus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(SophisticatedCells::registerUpgradeCardAssociations);
    }

    /**
     * 把「精妙容器 × 模糊卡/反向卡/溢出销毁卡」注册进 AE2 的升级关联表。
     *
     * <p>AE2 的 {@code Upgrades.getMaxInstallable} 对未注册的组合返回 0，
     * 不注册的话元件工作台连一张卡都装不进去。</p>
     */
    private static void registerUpgradeCardAssociations() {
        int registered = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof ChestBlockItem || item instanceof BarrelBlockItem || item instanceof BackpackItem) {
                Upgrades.add(item, AEItems.FUZZY_CARD.get(), 1);
                Upgrades.add(item, AEItems.INVERTER_CARD.get(), 1);
                Upgrades.add(item, AEItems.VOID_CARD.get(), 1);
                registered++;
            }
        }
        LOGGER.info("[Sophisticated Storage Cells] linked AE2 upgrade cards to {} container items", registered);
    }
}
