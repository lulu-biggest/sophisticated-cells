package com.sophisticatedcells.upgrade;

import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.core.definitions.AEItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.infinity.InfinityUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankUpgradeItem;

/**
 * 复合升级仓库：把精妙的 {@link UpgradeHandler} 与 AE2 的升级卡统一暴露给元件工作台。
 *
 * <p>槽位布局：</p>
 * <pre>
 *   [0, N)      精妙升级（堆叠 / 储罐 / 无限）
 *   N           模糊卡      FUZZY_CARD
 *   N + 1       反向卡      INVERTER_CARD
 *   N + 2       溢出销毁卡  VOID_CARD
 * </pre>
 *
 * <p>精妙升级存在容器自身 NBT 的精妙升级仓里；三张 AE2 卡存在 AE2 标准的
 * {@code UPGRADES} 数据组件里，两者互不干扰。</p>
 */
public final class SophisticatedUpgradeInventory implements IUpgradeInventory {

    /** AE2 卡槽数量：模糊卡、反向卡、溢出销毁卡。 */
    public static final int CARD_SLOTS = 3;

    private final ItemStack containerStack;
    private final ItemLike upgradableItem;
    private final IStorageWrapper storageWrapper;
    private final UpgradeHandler upgradeHandler;
    private final TagKey<Item> upgradeTag;
    /** 精妙真实存储类型（chest/barrel/limited_barrel/backpack），用于数量限制。 */
    private final String storageType;
    /** AE2 卡仓库（懒加载，存在容器物品的 UPGRADES 组件里）。 */
    private IUpgradeInventory cardInventory;

    public SophisticatedUpgradeInventory(ItemStack containerStack, ItemLike upgradableItem, IStorageWrapper storageWrapper,
                                         UpgradeHandler upgradeHandler, TagKey<Item> upgradeTag, String storageType) {
        this.containerStack = containerStack;
        this.upgradableItem = upgradableItem;
        this.storageWrapper = storageWrapper;
        this.upgradeHandler = upgradeHandler;
        this.upgradeTag = upgradeTag;
        this.storageType = storageType;
    }

    // ---------- 槽位路由 ----------

    private int sophSlots() {
        return upgradeHandler.getSlots();
    }

    private boolean isCardSlot(int slot) {
        return slot >= 0 && slot >= sophSlots();
    }

    private int cardIndex(int slot) {
        return slot - sophSlots();
    }

    private IUpgradeInventory cards() {
        if (cardInventory == null) {
            cardInventory = UpgradeInventories.forItem(containerStack, CARD_SLOTS);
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
        boolean isCard = AEItems.FUZZY_CARD.is(stack)
                || AEItems.INVERTER_CARD.is(stack)
                || AEItems.VOID_CARD.is(stack);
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
        return sophSlots() + CARD_SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (isCardSlot(slot)) {
            int index = cardIndex(slot);
            return index < CARD_SLOTS ? cards().getStackInSlot(index) : ItemStack.EMPTY;
        }
        return upgradeHandler.getStackInSlot(slot);
    }

    @Override
    public void setItemDirect(int slot, ItemStack stack) {
        if (isCardSlot(slot)) {
            int index = cardIndex(slot);
            if (index < CARD_SLOTS) {
                cards().setItemDirect(index, stack);
            }
            return;
        }
        upgradeHandler.setStackInSlot(slot, stack);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (isCardSlot(slot)) {
            int index = cardIndex(slot);
            if (index >= CARD_SLOTS || !isValidCardForSlot(index, stack)) {
                return stack;
            }
            return cards().insertItem(index, stack, simulate);
        }
        return upgradeHandler.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (isCardSlot(slot)) {
            int index = cardIndex(slot);
            return index < CARD_SLOTS ? cards().extractItem(index, amount, simulate) : ItemStack.EMPTY;
        }
        return upgradeHandler.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        if (isCardSlot(slot)) {
            return 1;
        }
        return upgradeHandler.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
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
        // 箱子与背包的升级各自独立，用专属标签区分
        if (!stack.is(upgradeTag)) {
            return false;
        }
        if (item instanceof IUpgradeItem upgrade) {
            // 精妙 canAddUpgradeTo 内部用 wrapper.getStorageType()，而物品态包装器返回 "irrelevant"，
            // 会让数量限制失效，因此先用真实存储类型单独校验数量。
            if (!withinCountLimit(upgrade)) {
                return false;
            }
            return upgrade.canAddUpgradeTo(storageWrapper, stack, false, false).successful();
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
            ItemStack existing = upgradeHandler.getStackInSlot(i);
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
        return upgradableItem;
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
        return size();
    }

    @Override
    public void readFromNBT(CompoundTag tag, String key, HolderLookup.Provider registries) {
        // 精妙升级与 AE2 卡各自持久化在物品上，无需在此读写
    }

    @Override
    public void writeToNBT(CompoundTag tag, String key, HolderLookup.Provider registries) {
        // 同上
    }
}
