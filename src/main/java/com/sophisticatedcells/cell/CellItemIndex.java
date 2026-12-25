package com.sophisticatedcells.cell;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import com.sophisticatedcells.CellSummaryTicker;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.inventory.IInventoryPartHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import org.jetbrains.annotations.Nullable;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 普通物品库存的派生数据，跟随实际 InventoryHandler 生存，不按 UUID 跨库存共享。
 * 精妙的槽位追踪器不提供各类型总量，也不保证原来的槽号顺序。这里按完整 AEItemKey
 * 索引，模糊匹配只用于分区过滤，不参与堆叠。只有服务端的活动元件可以创建索引。
 */
public final class CellItemIndex {
    // 每种物品用位集保持槽序。对第三方提供的超大库存限制最坏内存占用。
    private static final int MAX_INDEXED_SLOTS = 1024;
    private static final boolean SUPPORTS_BATCH = supportsBatch();

    private static boolean supportsBatch() {
        try {
            InventoryHandler.class.getMethod("setSlotStacks", Map.class, Set.class);
            return true;
        } catch (NoSuchMethodException ignored) {
            return false;
        }
    }

    public interface Owner {
        @Nullable CellItemIndex sophisticatedCells$getIndex();
        void sophisticatedCells$setIndex(@Nullable CellItemIndex index);
    }

    private static final class Group {
        final AEItemKey key;
        final BitSet occupied = new BitSet();
        final BitSet partial = new BitSet();
        long amount;
        long space;

        Group(AEItemKey key) {
            this.key = key;
        }
    }

    private final Map<AEItemKey, Group> groups = new HashMap<>();
    private final Group[] bySlot;
    private final int[] counts;
    private final BitSet empty = new BitSet();
    private final BitSet dirty = new BitSet();
    private final int limit;
    private final IInventoryPartHandler part;
    private int used;
    private int partialSlots;
    private long total;

    private CellItemIndex(InventoryHandler inv, IInventoryPartHandler part, int limit) {
        this.part = part;
        this.limit = limit;
        bySlot = new Group[inv.getSlots()];
        counts = new int[bySlot.length];
        for (int i = 0; i < bySlot.length; i++) update(i, inv.getStackInSlot(i));
    }

    /** 升级、分区、容量、槽数或库存实例变化后不能复用旧统计。特殊库存保留逐槽处理。 */
    @Nullable
    public static CellItemIndex get(InventoryHandler inv, int multiplier, boolean create) {
        if (!(inv instanceof Owner owner) || !CellSummaryTicker.onServerThread()) return null;
        var index = owner.sophisticatedCells$getIndex();
        if (index == null && !create) return null;
        int size = inv.getSlots();
        var part = inv.getInventoryPartitioner().getPartBySlot(0);
        long limit = (long) inv.getBaseSlotLimit() * multiplier;
        if (size <= 0 || size > MAX_INDEXED_SLOTS || part.getClass() != IInventoryPartHandler.Default.class
                || part.getSlots() != size || limit <= 0 || limit > Integer.MAX_VALUE) {
            if (index != null) owner.sophisticatedCells$setIndex(null);
            return null;
        }
        if (index == null || index.part != part || index.bySlot.length != size || index.limit != limit) {
            index = create ? new CellItemIndex(inv, part, (int) limit) : null;
            owner.sophisticatedCells$setIndex(index);
        } else {
            for (int slot = index.dirty.nextSetBit(0); slot >= 0; slot = index.dirty.nextSetBit(slot + 1)) {
                index.update(slot, inv.getStackInSlot(slot));
                index.dirty.clear(slot);
            }
        }
        return index;
    }

    /** 监听器只记槽号。下一次读时再取最终值，一笔操作里的多次通知只需结算一次。 */
    public void changed(int slot) {
        if (slot >= 0 && slot < bySlot.length) dirty.set(slot);
    }

    private void update(int slot, ItemStack stack) {
        Group old = bySlot[slot];
        int before = counts[slot];
        int after = stack.getCount();
        total += (long) after - before;
        counts[slot] = after;
        if (old != null) {
            old.amount -= before;
            if (before < limit) {
                old.space -= limit - before;
                partialSlots--;
            }
            if (!old.key.matches(stack)) {
                old.occupied.clear(slot);
                old.partial.clear(slot);
                if (old.amount == 0) groups.remove(old.key);
                bySlot[slot] = null;
                used--;
            }
        }
        empty.set(slot, stack.isEmpty());
        if (stack.isEmpty()) return;

        Group group = bySlot[slot];
        if (group == null) {
            Group previous = slot == 0 ? null : bySlot[slot - 1];
            group = previous != null && previous.key.matches(stack) ? previous
                    : groups.computeIfAbsent(AEItemKey.of(stack), Group::new);
            group.occupied.set(slot);
            bySlot[slot] = group;
            used++;
        }
        group.amount += after;
        group.partial.set(slot, after < limit);
        if (after < limit) {
            group.space += limit - after;
            partialSlots++;
        }
    }

    public int usedSlots() { return used; }
    public long totalCount() { return total; }
    public int slotLimit() { return limit; }
    boolean hasEmpty() { return used < bySlot.length; }
    boolean hasPartial() { return partialSlots > 0; }

    void list(KeyCounter out) {
        for (var group : groups.values()) out.add(group.key, group.amount);
    }

    /**
     * 模拟只读总量；实际操作保持原有槽序，先合并后填空。仅普通分区允许批量接口，
     * 所有目标先校验后提交，单槽仍走原接口。-1 表示尚未写入，调用方应改用逐槽操作。
     */
    long transfer(InventoryHandler inv, AEItemKey key, long amount, boolean insert, boolean simulate) {
        var group = groups.get(key);
        long possible = group == null ? 0 : group.amount;
        if (insert) possible = (long) (bySlot.length - used) * limit + (group == null ? 0 : group.space);
        long target = Math.min(amount, possible);
        if (simulate || target <= 0) return target;
        Int2ObjectLinkedOpenHashMap<ItemStack> changes = null;
        long moved = 0;
        for (int pass = 0; pass < (insert ? 2 : 1) && moved < target; pass++) {
            if (pass == 0 && group == null) continue;
            BitSet slots = empty;
            if (pass == 0) slots = insert ? group.partial : group.occupied;
            for (int slot = slots.nextSetBit(0); slot >= 0 && moved < target; slot = slots.nextSetBit(slot + 1)) {
                var current = inv.getStackInSlot(slot);
                if (!verify(inv, slot, current, pass == 0 ? group : null)) return -1;
                int count = current.getCount();
                int delta = (int) Math.min(target - moved, insert ? limit - count : count);
                int next = insert ? count + delta : count - delta;
                ItemStack replacement = ItemStack.EMPTY;
                if (next > 0) replacement = current.isEmpty() ? key.toStack(next) : current.copyWithCount(next);
                if (changes == null) {
                    if (delta == target) {
                        inv.setStackInSlot(slot, replacement);
                        return delta;
                    }
                    if (!SUPPORTS_BATCH) return -1;
                    changes = new Int2ObjectLinkedOpenHashMap<>();
                }
                changes.put(slot, replacement);
                moved += delta;
            }
        }
        if (changes == null || moved != target) {
            ((Owner) inv).sophisticatedCells$setIndex(null);
            return -1;
        }
        inv.setSlotStacks(changes, changes.keySet());
        return moved;
    }

    /** 实际改写前复核目标槽。若第三方绕过精妙的变更通知，废弃整个索引，按真实库存继续操作。 */
    private boolean verify(InventoryHandler inv, int slot, ItemStack actual, @Nullable Group expected) {
        var owner = (Owner) inv;
        if (owner.sophisticatedCells$getIndex() != this) return false;
        if (bySlot[slot] == expected && counts[slot] == actual.getCount()
                && (expected == null ? actual.isEmpty() : expected.key.matches(actual))
                && inv.getInventoryPartitioner().getPartBySlot(slot) == part) return true;
        owner.sophisticatedCells$setIndex(null);
        return false;
    }
}
