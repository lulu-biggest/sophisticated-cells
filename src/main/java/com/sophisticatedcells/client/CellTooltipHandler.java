package com.sophisticatedcells.client;

import appeng.core.definitions.AEItems;
import appeng.core.localization.GuiText;
import com.sophisticatedcells.SophisticatedCells;
import com.sophisticatedcells.util.CellCards;
import com.sophisticatedcells.util.CellSummaryHelper;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StackStorageWrapper;

import java.util.ArrayList;
import java.util.List;

/**
 * 客户端：给精妙箱子/木桶/背包物品的悬浮提示追加元件信息（槽位 / 容量 / 流体）。
 */
@EventBusSubscriber(modid = SophisticatedCells.MODID, value = Dist.CLIENT)
public final class CellTooltipHandler {

    private CellTooltipHandler() {
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!CellWrapperHelper.isContainer(stack)) {
            return;
        }

        try {
            var tooltip = event.getToolTip();
            appendStorageInfo(tooltip, stack);
            var cards = CellCards.read(stack);
            appendPartitionLine(tooltip, stack, cards);
            appendAe2UpgradeLine(tooltip, cards);
        } catch (Exception ignored) {
            // 数据读取失败（如未初始化）时静默跳过，不影响原提示
        }
    }

    /** 直接调用预览接口，避免每次渲染都反射查找方法。 */
    private static IStorageWrapper createStoragePreviewWrapper(ItemStack stack) {
        var registries = ClientRegistryAccess.registries();
        try {
            return StackStorageWrapper.fromStackForPreview(registries, stack);
        } catch (NoSuchMethodError ignored) {
            // 精妙存储 1.6.16 尚未提供预览接口。
            return StackStorageWrapper.fromStack(registries, stack);
        } catch (RuntimeException e) {
            SophisticatedCells.LOGGER.warn("构建箱桶预览失败，回退到只读库存", e);
            return StackStorageWrapper.fromStack(registries, stack);
        }
    }

    private static void appendStorageInfo(List<Component> tooltip, ItemStack stack) {
        // 普通空箱不用构造库存，客户端仅凭方块类型和原有组件即可计算容量。
        if (CellWrapperHelper.isUninitializedStorage(stack)) {
            int slots = CellWrapperHelper.getEmptyStorageSlots(stack);
            appendCapacity(tooltip, 0, slots, 0, slots * 64L * CellWrapperHelper.getBaseStackSizeMultiplier(stack));
            return;
        }
        var saved = CellSummaryHelper.snapshot(stack);
        if (saved != null) {
            appendSummary(tooltip, saved);
            return;
        }
        IStorageWrapper wrapper = stack.getItem() instanceof BackpackItem
                ? BackpackWrapper.fromStack(stack)
                : createStoragePreviewWrapper(stack);

        var inv = wrapper.getInventoryHandler();
        // 刚进游戏时预览包装器的槽位上限可能尚未按升级算好（初始化顺序问题），
        // 这里按当前升级重算上限。
        try {
            inv.setBaseSlotLimit(StackUpgradeItem.getInventorySlotLimit(wrapper));
        } catch (Exception ignored) {
            // 重算失败时沿用原值
        }
        appendSummary(tooltip, CellSummaryHelper.forTooltip(stack, wrapper));
    }

    private static void appendSummary(List<Component> tooltip, CellSummaryHelper.Summary summary) {
        appendCapacity(tooltip, summary.usedSlots(), summary.totalSlots(), summary.totalCount(), summary.capacity());
        if (summary.totalTanks() == 0) return;
        tooltip.add(Component.translatable("sophisticated_cells.tooltip.fluid_slots", summary.usedFluidTanks(),
                summary.totalTanks()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("sophisticated_cells.tooltip.fluid_amount", summary.fluidAmount(),
                summary.fluidCapacity()).withStyle(ChatFormatting.AQUA));
    }

    private static void appendCapacity(List<Component> tooltip, int usedSlots, int totalSlots,
                                       long totalCount, long capacity) {
        tooltip.add(Component.translatable("sophisticated_cells.tooltip.slots", usedSlots, totalSlots)
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("sophisticated_cells.tooltip.capacity", totalCount, capacity)
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("sophisticated_cells.tooltip.remaining", Math.max(0, capacity - totalCount))
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    private static void appendAe2UpgradeLine(List<Component> tooltip, CellCards cards) {
        if (!cards.fuzzy() && !cards.inverted() && !cards.voiding()) return;
        List<Component> names = new ArrayList<>(3);
        if (cards.fuzzy()) {
            names.add(AEItems.FUZZY_CARD.stack().getHoverName());
        }
        if (cards.inverted()) {
            names.add(AEItems.INVERTER_CARD.stack().getHoverName());
        }
        if (cards.voiding()) {
            names.add(AEItems.VOID_CARD.stack().getHoverName());
        }
        MutableComponent line = Component.translatable("sophisticated_cells.tooltip.ae2_cards_prefix")
                .withStyle(ChatFormatting.GRAY);
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                line.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            }
            line.append(names.get(i).copy().withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(line);
    }

    /**
     * 追加 AE2 原版的「已分区」提示：{@code Partitioned - Included/Excluded Fuzzy/Precise}。
     *
     * <p>使用 AE2 的 GUI 文案键，因此中英文都会跟随原版翻译。</p>
     */
    private static void appendPartitionLine(List<Component> tooltip, ItemStack stack, CellCards cards) {
        if (!CellSummaryHelper.hasPartition(stack)) {
            return;
        }
        Component mode = cards.inverted() ? GuiText.Excluded.text() : GuiText.Included.text();
        Component precision = cards.fuzzy() ? GuiText.Fuzzy.text() : GuiText.Precise.text();
        tooltip.add(GuiText.Partitioned.withSuffix(" - ").append(mode).append(" ").append(precision));
    }
}
