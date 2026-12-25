package com.sophisticatedcells.util;

import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.CellWorkbenchMenu;
import appeng.menu.implementations.DriveMenu;
import appeng.menu.implementations.IOPortMenu;
import appeng.menu.implementations.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** 客户端、菜单和自动化共用的精妙元件转移规则，不修改槽位上限。 */
public final class CellSlotRules {
    private CellSlotRules() {
    }

    public static boolean isPlayerSlot(AEBaseMenu menu, Slot slot) {
        var semantic = menu.getSlotSemantic(slot);
        return slot.container == menu.getPlayerInventory() || semantic == SlotSemantics.PLAYER_INVENTORY
                || semantic == SlotSemantics.PLAYER_HOTBAR;
    }

    @Nullable
    public static SlotSemantic inputFor(AEBaseMenu menu) {
        if (menu instanceof IOPortMenu) return SlotSemantics.MACHINE_INPUT;
        if (menu instanceof CellWorkbenchMenu || menu instanceof ChestMenu || menu instanceof DriveMenu) {
            return SlotSemantics.STORAGE_CELL;
        }
        return null;
    }

    /** 单件可正常放入或交换，但同类不能追加。 */
    public static boolean canPlace(ItemStack input, ItemStack existing) {
        return input.getCount() == 1 && !ItemStack.isSameItemSameTags(input, existing);
    }

    /** 仅在单件被接收后调用；模拟插入也不能修改来源。 */
    public static ItemStack remainder(ItemStack source) {
        return source.getCount() == 1 ? ItemStack.EMPTY : source.copyWithCount(source.getCount() - 1);
    }
}