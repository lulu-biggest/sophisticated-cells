package com.sophisticatedcells.upgrade;

import appeng.api.upgrades.IUpgradeInventory;
import appeng.core.definitions.AEItems;
import com.sophisticatedcells.CellSummaryTicker;
import com.sophisticatedcells.util.CellData;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.infinity.InfinityUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankUpgradeItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageBlockItem;

/**
 * 复合升级仓库：把精妙的 {@link UpgradeHandler} 与 AE2 的升级卡统一暴露给元件工作台。
 *
 * <p>槽位布局（AE2 卡槽在前，见下方说明）：</p>
 * <pre>
 *   0           模糊卡      FUZZY_CARD
 *   1           反向卡      INVERTER_CARD
 *   2           溢出销毁卡  VOID_CARD
 *   [3, 3 + N)  精妙升级（堆叠 / 储罐 / 无限）
 * </pre>
 *
 * <p><b>为什么卡槽放前面</b>：AE2 的元件工作台
 * （{@code CellWorkbenchMenu.setupUpgrades}）硬编码只创建 8 个升级槽位。
 * 若把精妙槽位排在前面，下界合金背包的 7 个精妙槽会让卡槽落在 7/8/9，
 * 只有 7 号可见，导致只能装 1 张 AE2 卡。卡槽前置后 3 张卡始终可见。</p>
 *
 * <p>精妙升级存在容器自身 NBT 的精妙升级仓里；三张 AE2 卡保存在
 * {@link CellData} 的独立 NBT 标签中，两者互不干扰。</p>
 */
public final class SophisticatedUpgradeInventory implements IUpgradeInventory {

    /** AE2 卡槽数量：模糊卡、反向卡、溢出销毁卡。 */
    public static final int CARD_SLOTS = 3;

    /** AE2 元件工作台实际显示的升级槽位上限（AE2 内部硬编码值）。 */
    public static final int AE2_WORKBENCH_SLOTS = 8;

    private final ItemStack containerStack;
    private IStorageWrapper storageWrapper;
    private boolean preview;
    private final int initialSlots;
    private final TagKey<Item> upgradeTag;
    /** 精妙真实存储类型（chest/barrel/limited_barrel/backpack），用于数量限制。 */
    private final String storageType;
    /** AE2 卡仓库（懒加载，与精妙升级分开保存）。 */
    private IUpgradeInventory cardInventory;

    public SophisticatedUpgradeInventory(ItemStack containerStack, TagKey<Item> upgradeTag, String storageType) {
        this.containerStack = containerStack;
        this.upgradeTag = upgradeTag;
        this.storageType = storageType;
        preview = CellWrapperHelper.isUninitializedStorage(containerStack);
        if (preview) {
            // 精妙读取槽数时会补写默认标签，所以只让它操作副本。
            initialSlots = StorageBlockItem.getNumberOfUpgradeSlots(containerStack.copy());
        } else {
            storageWrapper = CellWrapperHelper.getWrapper(containerStack);
            initialSlots = storageWrapper.getUpgradeHandler().getSlots();
        }
    }

    /** 校验和模拟使用临时库存，第一件精妙升级真正写入时才打开原物品。 */
    private IStorageWrapper wrapper(boolean write) {
        if (preview && write) {
            storageWrapper = CellWrapperHelper.getWrapper(containerStack);
            preview = false;
        } else if (storageWrapper == null) {
            storageWrapper = CellWrapperHelper.getWrapperForRead(containerStack);
        }
        return storageWrapper;
    }

    // ---------- 槽位路由 ----------
    //
    // 布局：[0, CARD_SLOTS)        = AE2 升级卡槽
    //       [CARD_SLOTS, CARD_SLOTS + N) = 精妙升级槽
    //
    // 为什么卡槽放前面：AE2 的元件工作台（CellWorkbenchMenu.setupUpgrades）
    // 硬编码只创建 8 个升级槽位（for i in 0..8）。原先把精妙槽位排在前面时，
    // 下界合金背包有 7 个精妙槽，卡槽落在 7/8/9，只有第 7 号可见，
    // 结果只能装 1 张 AE2 卡。把卡槽前置后，3 个卡槽始终落在前 8 个内。

    private int sophSlots() {
        return preview ? initialSlots : storageWrapper.getUpgradeHandler().getSlots();
    }

    /** 该槽位是否是 AE2 卡槽（前 CARD_SLOTS 个）。 */
    private boolean isCardSlot(int slot) {
        return slot >= 0 && slot < CARD_SLOTS;
    }

    /** AE2 卡槽内的下标（等于 slot 本身）。 */
    private int cardIndex(int slot) {
        return slot;
    }

    /** 精妙升级槽在升级仓库中的下标。 */
    private int sophIndex(int slot) {
        return slot - CARD_SLOTS;
    }

    private IUpgradeInventory cards() {
        if (cardInventory == null) {
            cardInventory = CellData.cards(containerStack);
        }
        return cardInventory;
    }

    /**
     * 卡槽校验：任意一个卡槽都能装三种卡中的任意一种，
     * 但同一种卡全局最多一张（与 AE2 的升级仓库过滤一致）。
     */
    private boolean isValidCardForSlot(int index, ItemStack stack) {
        if (index < 0 || index >= CARD_SLOTS) {
            return false;
        }
        boolean isCard = AEItems.FUZZY_CARD.isSameAs(stack)
                || AEItems.INVERTER_CARD.isSameAs(stack)
                || AEItems.VOID_CARD.isSameAs(stack);
        if (!isCard) {
            return false;
        }
        // 其它卡槽里已经有同种卡 → 不允许再装
        for (int i = 0; i < CARD_SLOTS; i++) {
            if (i == index) {
                continue;
            }
            ItemStack existing = cards().getStackInSlot(i);
            if (!existing.isEmpty() && existing.is(stack.getItem())) {
                return false;
            }
        }
        return true;
    }

    // ---------- InternalInventory ----------

    @Override
    public int size() {
        // 工作台可能复用已缓存的升级仓库，实际操作时也要校验原物品栈。
        return containerStack.getCount() == 1 ? sophSlots() + CARD_SLOTS : 0;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (containerStack.getCount() != 1) {
            return ItemStack.EMPTY;
        }
        if (isCardSlot(slot)) {
            int index = cardIndex(slot);
            return index < CARD_SLOTS ? cards().getStackInSlot(index) : ItemStack.EMPTY;
        }
        int s = sophIndex(slot);
        return !preview && s >= 0 && s < sophSlots()
                ? storageWrapper.getUpgradeHandler().getStackInSlot(s) : ItemStack.EMPTY;
    }

    @Override
    public void setItemDirect(int slot, ItemStack stack) {
        if (containerStack.getCount() != 1) {
            return;
        }
        if (isCardSlot(slot)) {
            int index = cardIndex(slot);
            if (index < CARD_SLOTS) {
                cards().setItemDirect(index, stack);
                CellData.saveCards(containerStack, cards());
            }
            return;
        }
        int s = sophIndex(slot);
        if (s >= 0 && s < sophSlots() && !(preview && stack.isEmpty())) {
            wrapper(true).getUpgradeHandler().setStackInSlot(s, stack);
            CellSummaryTicker.changed(containerStack, storageWrapper);
        }
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (containerStack.getCount() != 1) {
            return stack;
        }
        if (isCardSlot(slot)) {
            int index = cardIndex(slot);
            if (index >= CARD_SLOTS || !isValidCardForSlot(index, stack)) {
                return stack;
            }
            var rest = cards().insertItem(index, stack, simulate);
            if (!simulate && rest.getCount() < stack.getCount()) CellData.saveCards(containerStack, cards());
            return rest;
        }
        int s = sophIndex(slot);
        if (s < 0 || s >= sophSlots() || stack.isEmpty()) {
            return stack;
        }
        if (!isItemValid(slot, stack)) {
            return stack;
        }
        var remainder = wrapper(!simulate).getUpgradeHandler().insertItem(s, stack, simulate);
        if (!simulate && remainder.getCount() < stack.getCount()) {
            CellSummaryTicker.changed(containerStack, storageWrapper);
        }
        return remainder;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (containerStack.getCount() != 1) {
            return ItemStack.EMPTY;
        }
        if (isCardSlot(slot)) {
            int index = cardIndex(slot);
            var card = cards().extractItem(index, amount, simulate);
            if (!simulate && !card.isEmpty()) CellData.saveCards(containerStack, cards());
            return card;
        }
        int s = sophIndex(slot);
        if (preview || s < 0 || s >= sophSlots()) return ItemStack.EMPTY;
        var taken = storageWrapper.getUpgradeHandler().extractItem(s, amount, simulate);
        if (!simulate && !taken.isEmpty()) CellSummaryTicker.changed(containerStack, storageWrapper);
        return taken;
    }

    @Override
    public int getSlotLimit(int slot) {
        if (isCardSlot(slot)) {
            return 1;
        }
        int s = sophIndex(slot);
        return !preview && s >= 0 && s < sophSlots() ? storageWrapper.getUpgradeHandler().getSlotLimit(s) : 1;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (containerStack.getCount() != 1) {
            return false;
        }
        if (stack.isEmpty()) {
            return true;
        }
        if (isCardSlot(slot)) {
            int index = cardIndex(slot);
            return index < CARD_SLOTS && isValidCardForSlot(index, stack);
        }

        Item item = stack.getItem();
        // 精妙升级白名单：堆叠 / 储罐 / 无限
        if (!(item instanceof StackUpgradeItem)
                && !(item instanceof TankUpgradeItem)
                && !(item instanceof InfinityUpgradeItem)) {
            return false;
        }
        // Forge 1.20.1 的精妙存储没有附带 upgrade 标签，背包的标签也只有睡袋。
        // 本体升级按注册命名空间归属，第三方升级仍需显式加入对应容器的标签。
        if (!stack.is(upgradeTag)
                && !BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(upgradeTag.location().getNamespace())) {
            return false;
        }
        if (item instanceof IUpgradeItem upgrade) {
            // 精妙 canAddUpgradeTo 内部用 wrapper.getStorageType()，而物品态包装器返回 "irrelevant"，
            // 会让数量限制失效，因此先用真实存储类型单独校验数量。
            if (!withinCountLimit(upgrade)) {
                return false;
            }
            return upgrade.canAddUpgradeTo(wrapper(false), stack, false, false).isSuccessful();
        }
        return false;
    }

    /**
     * 按精妙自身的规则校验「同种升级数量」与「同组升级数量」上限。
     *
     * <p>逻辑对照 {@code IUpgradeItem.checkUpgradePerStorageTypeLimit}，
     * 但使用真实存储类型而非 "irrelevant"。</p>
     */
    private boolean withinCountLimit(IUpgradeItem upgrade) {
        int maxPerStorage = upgrade.getUpgradesPerStorage(storageType);
        int maxInGroup = upgrade.getUpgradesInGroupPerStorage(storageType);
        if (maxPerStorage == Integer.MAX_VALUE && maxInGroup == Integer.MAX_VALUE) {
            return true;
        }
        if (maxPerStorage <= 0 || maxInGroup <= 0) {
            return false;
        }

        Item thisItem = (Item) upgrade;
        var thisGroup = upgrade.getUpgradeGroup();
        int sameItemSlots = 0;
        int sameGroupSlots = 0;
        for (int i = 0; i < sophSlots(); i++) {
            ItemStack existing = getStackInSlot(i + CARD_SLOTS);
            if (existing.isEmpty() || !(existing.getItem() instanceof IUpgradeItem other)) {
                continue;
            }
            if (existing.getItem() == thisItem) {
                sameItemSlots++;
            }
            if (thisGroup != null && thisGroup.equals(other.getUpgradeGroup())) {
                sameGroupSlots++;
            }
        }
        return sameItemSlots < maxPerStorage && sameGroupSlots < maxInGroup;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < size(); i++) {
            if (!getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void clear() {
        for (int i = 0; i < size(); i++) {
            setItemDirect(i, ItemStack.EMPTY);
        }
    }

    // ---------- IUpgradeInventory ----------

    @Override
    public ItemLike getUpgradableItem() {
        return containerStack.getItem();
    }

    @Override
    public int getInstalledUpgrades(ItemLike upgrade) {
        int count = 0;
        for (int i = 0; i < size(); i++) {
            ItemStack stack = getStackInSlot(i);
            if (!stack.isEmpty() && stack.is(upgrade.asItem())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    @Override
    public int getMaxInstalled(ItemLike upgrade) {
        // AE2 的元件工作台只用 8 个升级槽位（见 setupUpgrades），
        // 超出部分不会显示也装不进去，这里按可见槽位数返回，避免提示「可装 N 个」却装不上。
        return Math.min(size(), AE2_WORKBENCH_SLOTS);
    }

    @Override
    public void readFromNBT(CompoundTag tag, String key) {
        // 精妙升级与 AE2 卡各自持久化在物品上，无需在此读写
    }

    @Override
    public void writeToNBT(CompoundTag tag, String key) {
        // 同上
    }
}