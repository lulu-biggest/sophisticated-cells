package com.sophisticatedcells.util;

import appeng.core.definitions.AEItems;
import net.minecraft.world.item.ItemStack;

/** 一次读取 AE2 升级卡，不打开精妙库存，也不触发预览写回。 */
public record CellCards(boolean fuzzy, boolean inverted, boolean voiding) {
    private static final CellCards NONE = new CellCards(false, false, false);

    public static CellCards read(ItemStack stack) {
        if (!CellData.hasCards(stack)) return NONE;
        var upgrades = CellData.cards(stack);

        boolean fuzzy = false;
        boolean inverted = false;
        boolean voiding = false;
        for (ItemStack card : upgrades) {
            if (card.is(AEItems.FUZZY_CARD.asItem())) fuzzy = true;
            else if (card.is(AEItems.INVERTER_CARD.asItem())) inverted = true;
            else if (card.is(AEItems.VOID_CARD.asItem())) voiding = true;
        }
        return new CellCards(fuzzy, inverted, voiding);
    }
}