package com.sophisticatedcells.util;

import appeng.api.ids.AEComponents;
import appeng.core.definitions.AEItems;
import net.minecraft.world.item.ItemStack;

/** 一次读取 AE2 升级组件，不打开精妙库存，也不触发预览写回。 */
public record CellCards(boolean fuzzy, boolean inverted, boolean voiding) {
    private static final CellCards NONE = new CellCards(false, false, false);

    public static CellCards read(ItemStack stack) {
        var upgrades = stack.get(AEComponents.UPGRADES);
        if (upgrades == null) return NONE;

        boolean fuzzy = false;
        boolean inverted = false;
        boolean voiding = false;
        for (ItemStack card : upgrades.nonEmptyItems()) {
            if (card.is(AEItems.FUZZY_CARD.get())) fuzzy = true;
            else if (card.is(AEItems.INVERTER_CARD.get())) inverted = true;
            else if (card.is(AEItems.VOID_CARD.get())) voiding = true;
        }
        return new CellCards(fuzzy, inverted, voiding);
    }
}
