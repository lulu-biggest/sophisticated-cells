package com.sophisticatedcells.cell;

import appeng.api.config.Actionable;
import appeng.api.config.FuzzyMode;
import appeng.api.config.IncludeExclude;
import appeng.api.ids.AEComponents;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import appeng.core.definitions.AEItems;
import appeng.items.contents.CellConfig;
import appeng.util.ConfigInventory;
import appeng.util.prioritylist.IPartitionList;
import com.sophisticatedcells.SophisticatedCells;
import com.sophisticatedcells.util.CellSummaryHelper;
import com.sophisticatedcells.util.CellWrapperHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.infinity.InfinityUpgradeItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StackStorageWrapper;

/**
 * 把精妙容器物品（箱子/木桶/背包）包装成 AE2 的 {@link StorageCell}。
 *
 * <p>物品与流体的存取都直接委托给容器的 {@link IStorageWrapper} /
 * {@link InventoryHandler} / 流体处理器，因此堆叠倍率、过滤器、虚空等
 * “存取行为”升级会原样生效。</p>
 *
 * <p>容量映射：类型上限 = 槽位数；总容量 = Σ 每槽上限（每槽上限已含堆叠倍率）。</p>
 */
public class SophisticatedStorageCell implements StorageCell {

    private final ItemStack stack;
    private final ISaveProvider saveProvider;

    /** 延迟创建，避免在尚未进入真实存储操作时就需要注册表访问（RegistryAccess）。 */
    private IStorageWrapper wrapper;

    /** 基础堆叠倍率（限类木桶 > 1），-1 表示尚未计算。 */
    private int baseStackMultiplier = -1;

    /** 是否有无限槽位：-1 未计算、0 否、1 是。 */
    private int infiniteSlotsCache = -1;

    public SophisticatedStorageCell(ItemStack stack, ISaveProvider saveProvider) {
        this.stack = stack;
        this.saveProvider = saveProvider;
    }

    private IStorageWrapper wrapper() {
        if (wrapper == null) {
            wrapper = createWrapper();
        }
        return wrapper;
    }

    private IStorageWrapper createWrapper() {
        Item item = stack.getItem();
        if (item instanceof BackpackItem) {
            return BackpackWrapper.fromStack(stack);
        }

        // 箱子/木桶的 StackStorageWrapper 反序列化内容时需要注册表访问。
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            return StackStorageWrapper.fromStack(server.registryAccess(), stack);
        }
        return new StackStorageWrapper(stack);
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
        InventoryHandler inv = wrapper().getInventoryHandler();

        boolean anyItem = false;
        boolean hasEmptySlot = false;
        boolean hasSlotWithSpace = false;

        for (int slot = 0; slot < inv.getSlots(); slot++) {
            ItemStack s = inv.getStackInSlot(slot);
            if (s.isEmpty()) {
                hasEmptySlot = true;
            } else {
                anyItem = true;
                // 用真实上限（含限类木桶基础倍率），避免误判为已满
                if (s.getCount() < realSlotLimit(inv, slot)) {
                    hasSlotWithSpace = true;
                }
            }
        }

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

        // 无限升级：可无限存取，恒显示绿色。
        // AE2 的颜色映射里 EMPTY 才是绿色（NOT_EMPTY 是蓝色），且 EMPTY
        // 仅用于指示灯，不影响内容展示与存取。
        if (hasInfiniteSlots(inv)) {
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
        // 把「已用槽位/已存数量/流体量」轻量汇总写进自定义数据组件，供客户端悬浮提示读取。
        // （saveChanges 已在 insert/extract 里触发，这里只负责写汇总）
        if (wrapper != null) {
            writeCellSummary();
        }
    }

    /** 把已用槽位/物品数/流体量写入物品的 CUSTOM_DATA 组件（供客户端悬浮提示）。 */
    private void writeCellSummary() {
        CellSummaryHelper.refresh(stack, wrapper);
    }

    /** 上次写汇总的游戏时间（tick）。 */
    private long lastSummaryTick = Long.MIN_VALUE;

    /**
     * 请求更新悬浮汇总，带节流。
     *
     * <p>汇总需要全量扫描容器并构造 NBT，若每次插入都做，在 IO 端口/驱动器
     * 批量传输时会成为明显热点。这里限制为每个游戏 tick 最多写一次，
     * 对悬浮提示的观感没有影响，但能显著降低高频 IO 的开销。</p>
     */
    private void requestSummaryUpdate() {
        if (wrapper == null) {
            return;
        }
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            // 无服务端（理论上不该发生）时退化为直接写
            writeCellSummary();
            return;
        }
        long now = server.overworld().getGameTime();
        if (now != lastSummaryTick) {
            lastSummaryTick = now;
            writeCellSummary();
        }
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        // 白名单：配置了标记物品/流体时，只接受被标记的内容（含模糊卡/反向卡语义）
        if (!isAllowed(what)) {
            return 0;
        }
        // 溢出销毁卡：只查一次组件，后续复用
        boolean hasVoidCard = hasCard(AEItems.VOID_CARD.get());
        // 需要知道这是不是容器里已有的类型
        boolean alreadyStored = hasVoidCard && containsKey(what);

        long inserted;
        if (what instanceof AEItemKey itemKey) {
            inserted = insertItems(itemKey, amount, mode);
        } else if (what instanceof AEFluidKey fluidKey) {
            inserted = insertFluid(fluidKey, amount, mode);
        } else {
            return 0;
        }
        if (inserted > 0 && mode == Actionable.MODULATE) {
            // 汇总写入较贵（全量扫描 + NBT 构造），批量 IO 时按节流合并
            requestSummaryUpdate();
            if (saveProvider != null) {
                saveProvider.saveChanges();
            }
        }

        // 溢出销毁卡：装不下的部分直接销毁，并视作全部插入成功。
        // 与 AE2 一致——SIMULATE 也必须返回 amount，否则上层会认为存不下而不来做插入。
        // 唯一的例外（对齐 AE2 的 !isPreformatted() 分支）：
        //   白名单为空 + 没有空槽 + 该类型尚未存储 → 不销毁，返回实际插入量。
        // 只要配置了白名单，被标记的物品即使挤不进去也一律销毁。
        if (hasVoidCard && inserted < amount) {
            if (!isPartitioned() && !alreadyStored && !hasFreeSlotForNewType()) {
                return inserted;
            }
            return amount;
        }
        return inserted;
    }

    /** 是否配置了白名单（AE2 的 isPreformatted）。 */
    private boolean isPartitioned() {
        return !config().keySet().isEmpty();
    }

    /** 是否还有空槽位可以接纳一个新类型。 */
    private boolean hasFreeSlotForNewType() {
        InventoryHandler inv = wrapper().getInventoryHandler();
        for (int slot = 0; slot < inv.getSlots(); slot++) {
            if (inv.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** 白名单配置（来自元件工作台的标记），懒加载。 */
    private ConfigInventory config;

    /** 预构建的分区列表与匹配模式，避免每次 insert/extract 重复构建。 */
    private IPartitionList partitionList;
    private IncludeExclude partitionMode;

    /** 读取白名单配置（数据存在物品的 STORAGE_CELL_CONFIG_INV 组件里）。 */
    private ConfigInventory config() {
        if (config == null) {
            config = CellConfig.create(stack);
        }
        return config;
    }

    /**
     * 分区列表（含模糊/反向卡语义），懒加载并缓存。
     *
     * <p>AE2 原版在库存构造时构建一次；这里同样缓存，避免每次插入都重建对象。</p>
     */
    private IPartitionList partitionList() {
        if (partitionList == null) {
            IPartitionList.Builder builder = IPartitionList.builder();
            if (hasCard(AEItems.FUZZY_CARD.get())) {
                builder.fuzzyMode(fuzzyMode());
            }
            builder.addAll(config().keySet());
            partitionList = builder.build();
            partitionMode = hasCard(AEItems.INVERTER_CARD.get())
                    ? IncludeExclude.BLACKLIST
                    : IncludeExclude.WHITELIST;
        }
        return partitionList;
    }

    private IncludeExclude partitionMode() {
        partitionList();
        return partitionMode;
    }

    /** 直接读 AE2 的升级卡组件判断卡是否安装（避免为读卡创建整套存储包装器）。 */
    private boolean hasCard(Item cardItem) {
        ItemContainerContents contents = stack.get(AEComponents.UPGRADES);
        if (contents == null) {
            return false;
        }
        for (ItemStack installed : contents.nonEmptyItems()) {
            if (installed.is(cardItem)) {
                return true;
            }
        }
        return false;
    }

    /** 模糊模式（模糊卡未安装时无意义）。 */
    private FuzzyMode fuzzyMode() {
        FuzzyMode mode = stack.get(AEComponents.STORAGE_CELL_FUZZY_MODE);
        return mode != null ? mode : FuzzyMode.IGNORE_ALL;
    }

    /**
     * 白名单判断，完全沿用 AE2 的语义：
     * 模糊卡 → 按 FuzzyMode 匹配；反向卡 → 白名单变成黑名单；未标记时全允许。
     */
    private boolean isAllowed(AEKey key) {
        return partitionList().matchesFilter(key, partitionMode());
    }

    /** 容器里是否已存有该 key（用于溢出销毁的「新类型」判断）。 */
    private boolean containsKey(AEKey key) {
        IStorageWrapper w = wrapper();
        InventoryHandler inv = w.getInventoryHandler();
        if (key instanceof AEItemKey itemKey) {
            for (int slot = 0; slot < inv.getSlots(); slot++) {
                ItemStack s = inv.getStackInSlot(slot);
                if (!s.isEmpty() && itemKey.matches(s)) {
                    return true;
                }
            }
            return false;
        }
        if (key instanceof AEFluidKey fluidKey) {
            var fh = w.getFluidHandler();
            if (fh.isPresent()) {
                for (int tank = 0; tank < fh.get().getTanks(); tank++) {
                    var fs = fh.get().getFluidInTank(tank);
                    if (!fs.isEmpty() && fluidKey.matches(fs)) {
                        return true;
                    }
                }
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
        // 升级不会在 cell 生命周期内变化，缓存避免每次 IO 都全槽扫描
        if (infiniteSlotsCache < 0) {
            infiniteSlotsCache = hasInfinityUpgrade() ? 1 : 0;
        }
        return infiniteSlotsCache == 1;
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
        long limit = inv.getSlotLimit(slot);
        if (limit >= Integer.MAX_VALUE) {
            return Long.MAX_VALUE / 2;
        }
        return limit * baseStackMultiplier();
    }

    private int baseStackMultiplier() {
        if (baseStackMultiplier < 0) {
            baseStackMultiplier = CellWrapperHelper.getBaseStackSizeMultiplier(stack);
        }
        return baseStackMultiplier;
    }

    private long insertItems(AEItemKey key, long amount, Actionable mode) {
        // 用纯槽位操作（getStackInSlot/setStackInSlot/getSlotLimit），绕过 InventoryHandler.insertItem
        // 的过滤器/虚空/压缩等升级逻辑，让元件只保留「堆叠升级」（通过 getSlotLimit 生效）的效果。
        InventoryHandler inv = wrapper().getInventoryHandler();

        // 装了无限升级时：单个槽位可无限取出，因此同类物品直接吸收，不再占用新槽位
        if (hasInfiniteSlots(inv)) {
            return insertItemsIntoInfinite(inv, key, amount, mode);
        }

        long remaining = amount;
        long inserted = 0;

        // 先合并到已有同类物品的槽位
        for (int slot = 0; slot < inv.getSlots() && remaining > 0; slot++) {
            ItemStack existing = inv.getStackInSlot(slot);
            if (existing.isEmpty() || !key.matches(existing)) {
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
        }

        // 再放入空槽位
        for (int slot = 0; slot < inv.getSlots() && remaining > 0; slot++) {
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
        // 与 AE2 原版一致：白名单只限制「存入」，已存内容一律允许取出
        long extracted;
        if (what instanceof AEItemKey itemKey) {
            extracted = extractItems(itemKey, amount, mode);
        } else if (what instanceof AEFluidKey fluidKey) {
            extracted = extractFluid(fluidKey, amount, mode);
        } else {
            return 0;
        }
        if (extracted > 0 && mode == Actionable.MODULATE) {
            requestSummaryUpdate();
            if (saveProvider != null) {
                saveProvider.saveChanges();
            }
        }
        return extracted;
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
        InventoryHandler inv = wrapper().getInventoryHandler();
        for (int slot = 0; slot < inv.getSlots(); slot++) {
            ItemStack s = inv.getStackInSlot(slot);
            if (!s.isEmpty()) {
                // 与 AE2 原版一致：白名单不影响已存内容的展示
                out.add(AEItemKey.of(s), s.getCount());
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
