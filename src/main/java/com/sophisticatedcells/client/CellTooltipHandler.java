package com.sophisticatedcells.client;

import com.sophisticatedcells.SophisticatedCells;
import appeng.api.ids.AEComponents;
import appeng.core.definitions.AEItems;
import appeng.core.localization.GuiText;
import appeng.items.contents.CellConfig;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem;
import net.p3pp3rf1y.sophisticatedstorage.item.BarrelBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StackStorageWrapper;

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
        if (stack.isEmpty()) {
            return;
        }
        Item item = stack.getItem();
        boolean isContainer = item instanceof ChestBlockItem
                || item instanceof BarrelBlockItem
                || item instanceof BackpackItem;
        if (!isContainer) {
            return;
        }

        try {
            appendCellInfo(event.getToolTip(), stack);
        } catch (Exception ignored) {
            // 数据读取失败（如未初始化）时静默跳过，不影响原提示
        }
    }

    /**
     * 创建用于悬浮提示的只读包装器。
     *
     * <p>精妙存储 1.6.17+ 提供 {@code fromStackForPreview}（不触发 {@code onInit}，
     * 避免重置共享缓存的 slotTracker）；更早的版本只有 {@code fromStack}。</p>
     *
     * <p>这里用反射探测，避免在旧版本上因符号缺失抛 {@link NoSuchMethodError}。</p>
     */
    private static IStorageWrapper createStoragePreviewWrapper(ItemStack stack) {
        HolderLookup.Provider registries = ClientRegistryAccess.registries();
        try {
            java.lang.reflect.Method m = StackStorageWrapper.class.getMethod(
                    "fromStackForPreview", HolderLookup.Provider.class, ItemStack.class);
            return (IStorageWrapper) m.invoke(null, registries, stack);
        } catch (NoSuchMethodException e) {
            // 旧版本（1.6.16 及更早）：回退到 fromStack
            return StackStorageWrapper.fromStack(registries, stack);
        } catch (ReflectiveOperationException e) {
            SophisticatedCells.LOGGER.warn(
                    "[Sophisticated-Cells] failed to build preview wrapper, falling back to fromStack", e);
            return StackStorageWrapper.fromStack(registries, stack);
        }
    }

    private static void appendCellInfo(java.util.List<Component> tooltip, ItemStack stack) {
        boolean isBackpack = stack.getItem() instanceof BackpackItem;
        IStorageWrapper wrapper = isBackpack
                ? BackpackWrapper.fromStack(stack)
                : createStoragePreviewWrapper(stack);

        InventoryHandler inv = wrapper.getInventoryHandler();
        // 刚进游戏时预览包装器的槽位上限可能尚未按升级算好（初始化顺序问题），
        // 这里按当前升级重算上限。
        try {
            inv.setBaseSlotLimit(StackUpgradeItem.getInventorySlotLimit(wrapper));
        } catch (Exception ignored) {
            // 重算失败时沿用原值
        }
        int totalSlots = inv.getSlots();
        // 物品态包装器的 getBaseStackSizeMultiplier() 恒为 1，限类木桶的真实倍率要从方块取
        int baseMultiplier = CellWrapperHelper.getBaseStackSizeMultiplier(stack);
        long maxPerSlot = 0;
        for (int slot = 0; slot < totalSlots; slot++) {
            maxPerSlot = Math.max(maxPerSlot, (long) inv.getSlotLimit(slot) * baseMultiplier);
        }

        // 先算出物品 NBT 里的实时内容（背包的内容就在 NBT 中）
        int nbtUsedSlots = 0;
        long nbtTotalCount = 0;
        long nbtFluidAmount = 0;
        int nbtUsedFluidTanks = 0;
        for (int slot = 0; slot < totalSlots; slot++) {
            ItemStack s = inv.getStackInSlot(slot);
            if (!s.isEmpty()) {
                nbtUsedSlots++;
                nbtTotalCount += s.getCount();
            }
        }
        var fh = wrapper.getFluidHandler();
        if (fh.isPresent()) {
            for (int t = 0; t < fh.get().getTanks(); t++) {
                var fluidInTank = fh.get().getFluidInTank(t);
                if (!fluidInTank.isEmpty()) {
                    nbtUsedFluidTanks++;
                    nbtFluidAmount += fluidInTank.getAmount();
                }
            }
        }

        int usedSlots;
        long totalCount;
        long fluidAmount;
        int usedFluidTanks;
        CompoundTag summary = readCellSummary(stack);
        boolean useSummary;
        if (summary.isEmpty()) {
            useSummary = false;
        } else if (isBackpack) {
            // 背包内容就在 NBT 里且实时（在玩家背包中会随 GUI 操作更新）；
            // 只有 NBT 完全为空而汇总有内容时，才说明是在驱动器里没同步过来
            useSummary = nbtTotalCount == 0 && nbtFluidAmount == 0
                    && (summary.getLong("totalCount") > 0 || summary.getLong("fluidAmount") > 0);
        } else {
            // 箱子/木桶的真实内容在服务端，客户端读不到，只能用汇总
            useSummary = true;
        }

        // 单槽上限以服务端汇总为准（服务端包装器已完整初始化，含堆叠升级倍率），
        // 避免客户端预览包装器因初始化顺序把容量算成没装升级时的值。
        long summaryMaxPerSlot = summary.getLong("maxPerSlot");
        if (summaryMaxPerSlot > 0) {
            maxPerSlot = summaryMaxPerSlot;
        }

        if (useSummary) {
            usedSlots = summary.getInt("usedSlots");
            totalCount = summary.getLong("totalCount");
            fluidAmount = summary.getLong("fluidAmount");
            usedFluidTanks = summary.getInt("usedFluidTanks");
        } else {
            usedSlots = nbtUsedSlots;
            totalCount = nbtTotalCount;
            fluidAmount = nbtFluidAmount;
            usedFluidTanks = nbtUsedFluidTanks;
        }

        tooltip.add(Component.translatable("sophisticated_cells.tooltip.slots", usedSlots, totalSlots)
                .withStyle(ChatFormatting.GRAY));
        // 容量：已存物品数量 / 最大可存数量
        long maxCapacity = (long) totalSlots * maxPerSlot;
        tooltip.add(Component.translatable("sophisticated_cells.tooltip.capacity", totalCount, maxCapacity)
                .withStyle(ChatFormatting.GRAY));
        // 剩余可存数量 = 剩余槽位数 × 单槽位最大可存数量
        int remainingSlots = Math.max(0, totalSlots - usedSlots);
        long remainingCapacity = remainingSlots * maxPerSlot;
        tooltip.add(Component.translatable("sophisticated_cells.tooltip.remaining", remainingCapacity)
                .withStyle(ChatFormatting.DARK_GRAY));

        var fluidHandler = wrapper.getFluidHandler();
        if (fluidHandler.isPresent()) {
            int totalTanks = fluidHandler.get().getTanks();
            long fluidCapacity = 0;
            for (int t = 0; t < totalTanks; t++) {
                fluidCapacity += fluidHandler.get().getTankCapacity(t);
            }
            tooltip.add(Component.translatable("sophisticated_cells.tooltip.fluid_slots", usedFluidTanks, totalTanks)
                    .withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("sophisticated_cells.tooltip.fluid_amount", fluidAmount, fluidCapacity)
                    .withStyle(ChatFormatting.AQUA));
        }

        appendPartitionLine(tooltip, stack);
        appendAe2UpgradeLine(tooltip, stack);
    }

    /**
     * 追加已安装的 AE2 升级卡（模糊 / 反向 / 溢出销毁）。
     *
     * <p>这三张卡存在 AE2 的 {@code UPGRADES} 组件里，不在精妙的升级仓中，
     * 所以精妙的内容预览里看不到，这里单独列出。</p>
     */
    private static void appendAe2UpgradeLine(java.util.List<Component> tooltip, ItemStack stack) {
        java.util.List<Component> names = new java.util.ArrayList<>();
        if (hasCard(stack, AEItems.FUZZY_CARD.get())) {
            names.add(AEItems.FUZZY_CARD.stack().getHoverName());
        }
        if (hasCard(stack, AEItems.INVERTER_CARD.get())) {
            names.add(AEItems.INVERTER_CARD.stack().getHoverName());
        }
        if (hasCard(stack, AEItems.VOID_CARD.get())) {
            names.add(AEItems.VOID_CARD.stack().getHoverName());
        }
        if (names.isEmpty()) {
            return;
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
    private static void appendPartitionLine(java.util.List<Component> tooltip, ItemStack stack) {
        if (CellConfig.create(stack).keySet().isEmpty()) {
            return;
        }
        boolean inverted = hasCard(stack, AEItems.INVERTER_CARD.get());
        boolean fuzzy = hasCard(stack, AEItems.FUZZY_CARD.get());

        Component mode = inverted ? GuiText.Excluded.text() : GuiText.Included.text();
        Component precision = fuzzy ? GuiText.Fuzzy.text() : GuiText.Precise.text();
        tooltip.add(GuiText.Partitioned.withSuffix(" - ").append(mode).append(" ").append(precision));
    }

    /** 直接读 AE2 的升级卡组件判断某张卡是否安装。 */
    private static boolean hasCard(ItemStack stack, Item card) {
        ItemContainerContents contents = stack.get(AEComponents.UPGRADES);
        if (contents == null) {
            return false;
        }
        for (ItemStack installed : contents.nonEmptyItems()) {
            if (installed.is(card)) {
                return true;
            }
        }
        return false;
    }

    private static CompoundTag readCellSummary(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null) {
            return cd.copyTag().getCompound("sophisticated_cells");
        }
        return new CompoundTag();
    }
}
