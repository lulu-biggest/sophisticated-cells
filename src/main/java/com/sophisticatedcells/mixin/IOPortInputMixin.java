package com.sophisticatedcells.mixin;

import appeng.api.inventories.BaseInternalInventory;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.CombinedInternalInventory;
import appeng.util.inv.FilteredInternalInventory;
import com.sophisticatedcells.util.CellSlotRules;
import com.sophisticatedcells.util.CellWrapperHelper;
import com.sophisticatedcells.util.IOPortInput;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** AE2 的批量插入会遍历所有槽；只为 IO 端口标记的输入视图限制一次调用的总量。 */
@Mixin(value = {AppEngInternalInventory.class, CombinedInternalInventory.class, FilteredInternalInventory.class},
        remap = false)
public abstract class IOPortInputMixin extends BaseInternalInventory implements IOPortInput {
    @Unique private int sophisticatedCells$inputs;

    @Override
    public void sophisticatedCells$setInputSlots(int count) {
        sophisticatedCells$inputs = count;
    }

    @Override
    public int sophisticatedCells$inputSlots() {
        return sophisticatedCells$inputs;
    }

    @Override
    public ItemStack addItems(ItemStack stack, boolean simulate) {
        if (sophisticatedCells$inputs == 0 || !CellWrapperHelper.isContainer(stack)) {
            return super.addItems(stack, simulate);
        }
        // 组合视图后半段为输出，输入已满时也不应尝试它们。
        for (int i = 0; i < sophisticatedCells$inputs; i++) {
            if (getStackInSlot(i).isEmpty() && insertItem(i, stack.copyWithCount(1), simulate).isEmpty()) {
                return CellSlotRules.remainder(stack);
            }
        }
        return stack;
    }
}
