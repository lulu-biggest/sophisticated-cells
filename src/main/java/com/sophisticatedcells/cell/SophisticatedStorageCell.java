package com.sophisticatedcells.cell;

import appeng.api.config.Actionable;
import appeng.api.config.FuzzyMode;
import appeng.api.config.IncludeExclude;
import appeng.api.ids.AEComponents;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import appeng.items.contents.CellConfig;
import appeng.util.prioritylist.IPartitionList;
import com.sophisticatedcells.CellSummaryTicker;
import com.sophisticatedcells.SophisticatedCells;
import com.sophisticatedcells.util.CellCards;
import com.sophisticatedcells.util.CellSummaryHelper;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.fluids.FluidStack;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.IInventoryPartHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.StorageWrapperRepository;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.infinity.InfinityUpgradeItem;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.item.StackStorageWrapper;

import java.util.List;
import java.util.Map;

/**
 * 把精妙容器物品（箱子/木桶/背包）包装成 AE2 的 {@link StorageCell}。
 *
 * <p>普通物品直接读写槽位，堆叠倍率由槽位上限决定；无限槽提取和流体交给精妙处理。</p>
 *
 * <p>容量映射：类型上限 = 槽位数；总容量 = Σ 每槽上限（每槽上限已含堆叠倍率）。</p>
 */
public class SophisticatedStorageCell implements StorageCell {

    private final ItemStack stack;
    private final ISaveProvider saveProvider;

    /** 真实库存和模拟库存分开，预览副本不能接收真实写入。 */
    private IStorageWrapper wrapper;
    private IStorageWrapper preview;

    /** 基础堆叠倍率（限类木桶 > 1），-1 表示尚未计算。 */
    private int baseStackMultiplier = -1;

    /** 更换库存或重新划分无限槽位时，不能继续使用上一次的升级判断。 */
    private IInventoryPartHandler checkedPart;
    private boolean infiniteSlots;

    public SophisticatedStorageCell(ItemStack stack, ISaveProvider saveProvider) {
        this.stack = stack;
        this.saveProvider = saveProvider;
    }

    /**
     * IO 端口每轮都重新打开元件。箱桶重复 fromStack 会触发 load 并重建库存。
     * 仅借用同一端口、同一输入物品仍有效的真实包装器，不缓存过滤结果或预览副本。
     */
    public void reusePortWrapper(Map<ItemStack, SophisticatedStorageCell> inputs) {
        if (!CellWrapperHelper.isStorageBlock(stack) || StorageBlockEntity.hasLinkedStorageEndpoint(stack)) return;
        var previous = inputs.put(stack, this);
        var id = stack.get(ModCoreDataComponents.STORAGE_UUID);
        if (id != null && previous != null && previous.wrapper instanceof StackStorageWrapper existing
                && id.equals(existing.getContentsUuid().orElse(null))
                && StorageWrapperRepository.getExistingStorageWrapper(stack, StackStorageWrapper.class)
                        .orElse(null) == existing) {
            wrapper = existing;
        }
    }

    private boolean hasNoStorage() {
        return wrapper == null && CellWrapperHelper.isUninitializedStorage(stack);
    }

    private IStorageWrapper wrapper() {
        if (hasNoStorage()) {
            if (preview == null) {
                preview = CellWrapperHelper.getWrapperForRead(stack);
            }
            return preview;
        }
        if (wrapper == null) {
            wrapper = CellWrapperHelper.getWrapperForRead(stack);
        }
        return wrapper;
    }

    /**
     * 状态灯，语义对齐 AE2 原版 {@code BasicCellInventory#getStatus}：
     * <pre>
     *   无内容            → EMPTY        （绿）
     *   能装新类型        → NOT_EMPTY    （蓝）
     *   类型满但容量还有  → TYPES_FULL   （橙）
     *   容量也满          → FULL         （红）
     * </pre>
     *
     * <p>装了无限升级时槽位可无限存取，恒返回 EMPTY 以显示绿色。</p>
     */
    @Override
    public CellState getStatus() {
        if (stack.getCount() != 1 || hasNoStorage()) {
            return CellState.EMPTY;
        }
        InventoryHandler inv = wrapper().getInventoryHandler();

        if (hasInfiniteSlots(inv)) return CellState.EMPTY;

        boolean anyItem = false;
        boolean hasEmptySlot = false;
        boolean hasSlotWithSpace = false;
        var index = index(inv);
        if (index != null) {
            anyItem = index.usedSlots() != 0;
            hasEmptySlot = index.hasEmpty();
            hasSlotWithSpace = index.hasPartial();
        } else {
            for (int slot = 0; slot < inv.getSlots(); slot++) {
                ItemStack item = inv.getStackInSlot(slot);
                if (item.isEmpty()) {
                    hasEmptySlot = true;
                } else {
                    anyItem = true;
                    if (item.getCount() < realSlotLimit(inv, slot)) hasSlotWithSpace = true;
                }
                if (anyItem && hasEmptySlot) break;
            }
        }
        if (anyItem && hasEmptySlot) return CellState.NOT_EMPTY;

        boolean anyFluid = false;
        boolean hasFluidSpace = false;
        var fluidHandler = wrapper().getFluidHandler();
        if (fluidHandler.isPresent()) {
            for (int tank = 0; tank < fluidHandler.get().getTanks(); tank++) {
                var fs = fluidHandler.get().getFluidInTank(tank);
                if (!fs.isEmpty()) {
                    anyFluid = true;
                }
                if (fs.getAmount() < fluidHandler.get().getTankCapacity(tank)) {
                    hasFluidSpace = true;
                }
            }
        }

        // 完全空
        if (!anyItem && !anyFluid) {
            return CellState.EMPTY;
        }

        // 还能接纳新类型（有空槽），或流体还有空间
        if (hasEmptySlot || hasFluidSpace) {
            return CellState.NOT_EMPTY;
        }

        // 类型已满，但仍有槽位/罐体没到上限
        if (hasSlotWithSpace) {
            return CellState.TYPES_FULL;
        }

        return CellState.FULL;
    }

    @Override
    public double getIdleDrain() {
        return 0.0;
    }

    @Override
    public boolean canFitInsideCell() {
        return true;
    }

    @Override
    public void persist() {
        // 驱动器在读取槽位时也会请求保存，只有实际变动才需要扫描。
        CellSummaryTicker.flush(stack);
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        // 设备会缓存已打开的元件，必须在任何读写（含模拟和溢出销毁）前复核数量。
        if (stack.getCount() != 1) {
            return 0;
        }
        // 白名单：配置了标记物品/流体时，只接受被标记的内容（含模糊卡/反向卡语义）
        updateFilter();
        if (!partitionList.matchesFilter(what, partitionMode)) {
            return 0;
        }
        boolean voidOverflow = cards.voiding();
        long inserted;
        if (what instanceof AEItemKey itemKey) {
            inserted = insertItems(itemKey, amount, mode);
        } else if (what instanceof AEFluidKey fluidKey) {
            // 保留流体原有的保护：未分区且没有空物品槽时，不销毁新流体的溢出部分。
            boolean newFluid = voidOverflow && partitionList.isEmpty() && !containsFluid(fluidKey);
            inserted = insertFluid(fluidKey, amount, mode);
            if (newFluid && inserted < amount && !hasFreeItemSlot()) {
                voidOverflow = false;
            }
        } else {
            return 0;
        }
        onTransfer(inserted, mode);

        // 通过分区检查的物品一律先存再销毁溢出，没空槽的新种类也一样。
        // 模拟和实际写入都要向 AE2 报告已接收的总数，库存只记录真正存入的部分。
        return voidOverflow ? amount : inserted;
    }

    private boolean hasFreeItemSlot() {
        InventoryHandler inv = wrapper().getInventoryHandler();
        var index = index(inv);
        if (index != null) return index.hasEmpty();
        for (int slot = 0; slot < inv.getSlots(); slot++) {
            if (inv.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private ItemContainerContents cachedUpgrades;
    private List<GenericStack> cachedPartition;
    private FuzzyMode cachedFuzzyMode;
    private CellCards cards;
    private IPartitionList partitionList;
    private IncludeExclude partitionMode;

    /** 只比较三个配置组件，不因库存数量或悬浮汇总变化重建 AE2 匹配器。 */
    private void updateFilter() {
        var upgrades = stack.get(AEComponents.UPGRADES);
        var partition = stack.get(AEComponents.STORAGE_CELL_CONFIG_INV);
        var mode = stack.getOrDefault(AEComponents.STORAGE_CELL_FUZZY_MODE, FuzzyMode.IGNORE_ALL);
        if (partitionList != null && cachedUpgrades == upgrades && cachedPartition == partition
                && cachedFuzzyMode == mode) return;

        cards = CellCards.read(stack);
        var builder = IPartitionList.builder();
        if (cards.fuzzy()) {
            builder.fuzzyMode(mode);
        }
        // 没有标记时不为每个空箱构造 63 格的工作台库存。
        if (CellSummaryHelper.hasPartition(stack)) {
            builder.addAll(CellConfig.create(stack).keySet());
        }
        partitionList = builder.build();
        partitionMode = cards.inverted() ? IncludeExclude.BLACKLIST : IncludeExclude.WHITELIST;
        cachedUpgrades = upgrades;
        cachedPartition = partition;
        cachedFuzzyMode = mode;
    }

    private boolean containsFluid(AEFluidKey key) {
        if (hasNoStorage()) {
            return false;
        }
        var handler = wrapper().getFluidHandler();
        if (handler.isEmpty()) {
            return false;
        }
        var tanks = handler.get();
        for (int tank = 0; tank < tanks.getTanks(); tank++) {
            var fluid = tanks.getFluidInTank(tank);
            if (!fluid.isEmpty() && key.matches(fluid)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 是否装有无限升级（此时槽位可无限存取，需按无限语义处理）。
     *
     * <p><b>不能用「槽位上限 ≥ Integer.MAX_VALUE」来判断</b>：Omega 堆叠升级的倍率本身就是
     * {@code 2147483647}，算上 ×64 后上限同样是天文数字，会被误判成无限升级，
     * 进而把每次插入都当成「吸收」，导致每种物品只存进 1 个、其余被吞掉。</p>
     *
     * <p>这里改为直接检查升级仓库里是否真的装了无限升级物品。</p>
     */
    private boolean hasInfiniteSlots(InventoryHandler inv) {
        var part = inv.getInventoryPartitioner().getPartBySlot(0);
        if (checkedPart != part) {
            infiniteSlots = hasInfinityUpgrade();
            checkedPart = part;
        }
        return infiniteSlots;
    }

    /** 升级仓库中是否存在无限升级（含生存版）。 */
    private boolean hasInfinityUpgrade() {
        try {
            UpgradeHandler handler = wrapper().getUpgradeHandler();
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack upgrade = handler.getStackInSlot(slot);
                if (!upgrade.isEmpty() && upgrade.getItem() instanceof InfinityUpgradeItem) {
                    return true;
                }
            }
        } catch (Exception e) {
            SophisticatedCells.LOGGER.warn(
                    "[Sophisticated-Cells] failed to inspect upgrades for infinity check", e);
        }
        return false;
    }

    /** 单槽位真实上限（含限类木桶的基础倍率）。 */
    private long realSlotLimit(InventoryHandler inv, int slot) {
        // 单槽数量是 int；回退逐槽时也不能让 Omega/限类木桶的长整型请求在强转后变负。
        return Math.min(Integer.MAX_VALUE, (long) inv.getSlotLimit(slot) * baseStackMultiplier());
    }

    private int baseStackMultiplier() {
        if (baseStackMultiplier < 0) {
            baseStackMultiplier = CellWrapperHelper.getBaseStackSizeMultiplier(stack);
        }
        return baseStackMultiplier;
    }

    private CellItemIndex index(InventoryHandler inv) {
        // 未初始化的预览副本和真实库存严格隔离，不能为了模拟操作分配存储身份。
        if (wrapper == null || stack.has(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT)) return null;
        return CellItemIndex.get(inv, baseStackMultiplier(), true);
    }

    private long insertItems(AEItemKey key, long amount, Actionable mode) {
        if (mode == Actionable.MODULATE && amount > 0 && hasNoStorage()) {
            wrapper = CellWrapperHelper.getWrapper(stack);
            preview = null;
            checkedPart = null;
        }
        // 用纯槽位操作（getStackInSlot/setStackInSlot/getSlotLimit），绕过 InventoryHandler.insertItem
        // 的过滤器/虚空/压缩等升级逻辑，让元件只保留「堆叠升级」（通过 getSlotLimit 生效）的效果。
        InventoryHandler inv = wrapper().getInventoryHandler();

        // 装了无限升级时：单个槽位可无限取出，因此同类物品直接吸收，不再占用新槽位
        if (hasInfiniteSlots(inv)) {
            return insertItemsIntoInfinite(inv, key, amount, mode);
        }

        var index = index(inv);
        if (index != null) {
            long inserted = index.transfer(inv, key, amount, true, mode.isSimulate());
            if (inserted >= 0) return inserted;
        }

        long remaining = amount;
        long inserted = 0;

        // 先合并到已有同类物品的槽位，顺便记下首个空槽，避免第二轮再扫满槽。
        int firstEmpty = inv.getSlots();
        for (int slot = 0; slot < inv.getSlots() && remaining > 0; slot++) {
            ItemStack existing = inv.getStackInSlot(slot);
            if (existing.isEmpty()) {
                if (slot < firstEmpty) firstEmpty = slot;
                continue;
            }
            if (!key.matches(existing)) continue;
            long space = realSlotLimit(inv, slot) - existing.getCount();
            if (space <= 0) {
                continue;
            }
            int toAdd = (int) Math.min(space, remaining);
            if (mode == Actionable.MODULATE) {
                inv.setStackInSlot(slot, existing.copyWithCount(existing.getCount() + toAdd));
            }
            remaining -= toAdd;
            inserted += toAdd;
        }

        // 再放入空槽位
        for (int slot = firstEmpty; slot < inv.getSlots() && remaining > 0; slot++) {
            if (!inv.getStackInSlot(slot).isEmpty()) {
                continue;
            }
            long slotLimit = realSlotLimit(inv, slot);
            if (slotLimit <= 0) {
                continue;
            }
            int toAdd = (int) Math.min(slotLimit, remaining);
            if (mode == Actionable.MODULATE) {
                inv.setStackInSlot(slot, key.toStack(toAdd));
            }
            remaining -= toAdd;
            inserted += toAdd;
        }

        return inserted;
    }

    /**
     * 无限升级场景下的物品插入。
     *
     * <p>无限槽位可无限取出，所以：
     * <ul>
     *   <li>槽内已有同类物品 → 直接吸收（不再占用新槽位）；</li>
     *   <li>空的无限槽 → 只放 1 个作为样板，其余吸收；</li>
     *   <li>普通槽 → 按真实上限正常填充。</li>
     * </ul></p>
     */
    private long insertItemsIntoInfinite(InventoryHandler inv, AEItemKey key, long amount, Actionable mode) {
        long remaining = amount;
        long inserted = 0;

        // 1. 已存在同类物品的无限槽 → 全部吸收
        for (int slot = 0; slot < inv.getSlots() && remaining > 0; slot++) {
            if (!inv.isInfinite(slot)) {
                continue;
            }
            ItemStack existing = inv.getStackInSlot(slot);
            if (existing.isEmpty() || !key.matches(existing)) {
                continue;
            }
            inserted += remaining;
            remaining = 0;
        }

        // 2. 普通槽合并 / 空槽填充
        for (int slot = 0; slot < inv.getSlots() && remaining > 0; slot++) {
            if (inv.isInfinite(slot)) {
                continue; // 非空无限槽已在上一步处理
            }
            ItemStack existing = inv.getStackInSlot(slot);
            if (!existing.isEmpty()) {
                if (!key.matches(existing)) {
                    continue;
                }
                long space = realSlotLimit(inv, slot) - existing.getCount();
                if (space <= 0) {
                    continue;
                }
                int toAdd = (int) Math.min(space, remaining);
                if (mode == Actionable.MODULATE) {
                    inv.setStackInSlot(slot, existing.copyWithCount(existing.getCount() + toAdd));
                }
                remaining -= toAdd;
                inserted += toAdd;
                continue;
            }

            // 空槽：若该槽被无限部件覆盖，只放 1 个样板，其余吸收
            if (inv.isInfinite(slot)) {
                if (mode == Actionable.MODULATE) {
                    inv.setStackInSlot(slot, key.toStack(1));
                }
                inserted += remaining;
                remaining = 0;
                continue;
            }

            long slotLimit = realSlotLimit(inv, slot);
            if (slotLimit <= 0) {
                continue;
            }
            int toAdd = (int) Math.min(slotLimit, remaining);
            if (mode == Actionable.MODULATE) {
                inv.setStackInSlot(slot, key.toStack(toAdd));
            }
            remaining -= toAdd;
            inserted += toAdd;
        }

        return inserted;
    }

    private long insertFluid(AEFluidKey key, long amount, Actionable mode) {
        var handler = wrapper().getFluidHandler();
        if (handler.isEmpty()) {
            return 0;
        }
        int toInsert = (int) Math.min(amount, Integer.MAX_VALUE);
        FluidStack toInsertStack = key.toStack(toInsert);
        return handler.get().fill(toInsertStack, mode.getFluidAction(), false);
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (stack.getCount() != 1 || hasNoStorage()) {
            return 0;
        }
        // 与 AE2 原版一致：白名单只限制「存入」，已存内容一律允许取出
        long extracted;
        if (what instanceof AEItemKey itemKey) {
            extracted = extractItems(itemKey, amount, mode);
        } else if (what instanceof AEFluidKey fluidKey) {
            extracted = extractFluid(fluidKey, amount, mode);
        } else {
            return 0;
        }
        onTransfer(extracted, mode);
        return extracted;
    }

    /** 模拟操作和没有实际转移的请求不能触发汇总或持久化。 */
    private void onTransfer(long transferred, Actionable mode) {
        if (transferred <= 0 || mode != Actionable.MODULATE) return;
        if (wrapper != null) CellSummaryTicker.changed(stack, wrapper);
        if (saveProvider != null) saveProvider.saveChanges();
    }

    private long extractItems(AEItemKey key, long amount, Actionable mode) {
        // 纯槽位操作，绕过 InventoryHandler.extractItem 的升级逻辑
        InventoryHandler inv = wrapper().getInventoryHandler();

        // 装了无限升级时，槽位可无限取出，交给精妙自身处理以保持一致语义
        if (hasInfiniteSlots(inv)) {
            long remaining = amount;
            long extracted = 0;
            for (int slot = 0; slot < inv.getSlots() && remaining > 0; slot++) {
                ItemStack inSlot = inv.getStackInSlot(slot);
                if (inSlot.isEmpty() || !key.matches(inSlot)) {
                    continue;
                }
                int toTake = (int) Math.min(remaining, Integer.MAX_VALUE);
                ItemStack taken = inv.extractItem(slot, toTake, mode.isSimulate());
                if (taken.isEmpty()) {
                    continue;
                }
                remaining -= taken.getCount();
                extracted += taken.getCount();
            }
            return extracted;
        }

        var index = index(inv);
        if (index != null) {
            long extracted = index.transfer(inv, key, amount, false, mode.isSimulate());
            if (extracted >= 0) return extracted;
        }

        long remaining = amount;
        long extracted = 0;

        for (int slot = 0; slot < inv.getSlots() && remaining > 0; slot++) {
            ItemStack inSlot = inv.getStackInSlot(slot);
            if (inSlot.isEmpty() || !key.matches(inSlot)) {
                continue;
            }
            int toTake = (int) Math.min(remaining, inSlot.getCount());
            if (mode == Actionable.MODULATE) {
                int newCount = inSlot.getCount() - toTake;
                inv.setStackInSlot(slot, newCount <= 0 ? ItemStack.EMPTY : inSlot.copyWithCount(newCount));
            }
            remaining -= toTake;
            extracted += toTake;
        }

        return extracted;
    }

    private long extractFluid(AEFluidKey key, long amount, Actionable mode) {
        var handler = wrapper().getFluidHandler();
        if (handler.isEmpty()) {
            return 0;
        }
        int toDrain = (int) Math.min(amount, Integer.MAX_VALUE);
        FluidStack drained = handler.get().drain(key.toStack(toDrain), mode.getFluidAction(), false);
        return drained.getAmount();
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        if (stack.getCount() != 1 || hasNoStorage()) {
            return;
        }
        InventoryHandler inv = wrapper().getInventoryHandler();
        var index = index(inv);
        // 白名单不影响已存内容的展示，流体始终按罐体实时读取。
        if (index != null) {
            index.list(out);
        } else {
            for (int slot = 0; slot < inv.getSlots(); slot++) {
                ItemStack s = inv.getStackInSlot(slot);
                if (!s.isEmpty()) out.add(AEItemKey.of(s), s.getCount());
            }
        }

        var fluidHandler = wrapper().getFluidHandler();
        if (fluidHandler.isPresent()) {
            for (int tank = 0; tank < fluidHandler.get().getTanks(); tank++) {
                FluidStack fs = fluidHandler.get().getFluidInTank(tank);
                if (!fs.isEmpty()) {
                    out.add(AEFluidKey.of(fs), fs.getAmount());
                }
            }
        }
    }

    @Override
    public Component getDescription() {
        return stack.getHoverName();
    }
}
