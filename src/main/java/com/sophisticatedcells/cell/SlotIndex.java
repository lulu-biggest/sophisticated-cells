package com.sophisticatedcells.cell;

import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ObjLongConsumer;

/** A disposable index for one mounted inventory. The underlying slots own all items. */
final class SlotIndex<K> {
    interface Slots<K> {
        K key(int slot);
        int count(int slot);
        int limit(int slot);
        boolean ordinary(int slot);
        void write(int slot, K key, int count);
        void writeBatch(K key, Map<Integer, Integer> changes);
    }

    private static final class Group {
        final BitSet members = new BitSet();
        final BitSet writable = new BitSet();
        long total;
    }

    private final Slots<K> slots;
    private final Map<K, Group> groups = new LinkedHashMap<>();
    private final BitSet vacant = new BitSet();
    private final BitSet dirty = new BitSet();
    private final java.util.List<K> keys;
    private final int[] counts;
    private final int[] limits;
    private int partial;
    private boolean custom;

    SlotIndex(Slots<K> slots, int size) {
        this.slots = slots;
        keys = new java.util.ArrayList<>(java.util.Collections.nCopies(size, null));
        counts = new int[size];
        limits = new int[size];
        dirty.set(0, size);
    }

    int size() { return counts.length; }
    boolean empty() { return groups.isEmpty(); }
    boolean hasVacancy() { return !vacant.isEmpty(); }
    boolean hasPartialStack() { return partial > 0; }

    void enumerate(ObjLongConsumer<K> output) {
        groups.forEach((key, group) -> output.accept(key, group.total));
    }

    void invalidate(int slot) {
        if (slot < 0) dirty.set(0, size());
        else if (slot < size()) dirty.set(slot);
    }

    /** Custom partitions can change several logical slots in one operation. Use the native path. */
    boolean sync() {
        if (custom) return false;
        for (int i = dirty.nextSetBit(0); i >= 0; i = dirty.nextSetBit(i + 1)) {
            if (!slots.ordinary(i)) {
                custom = true;
                return false;
            }
            refresh(i);
        }
        return true;
    }

    private void refresh(int i) {
        K key = slots.key(i);
        int count = key == null ? 0 : slots.count(i);
        int limit = Math.max(0, slots.limit(i));
        K previous = keys.get(i);
        if (previous != null) {
            Group group = groups.get(previous);
            group.total -= counts[i];
            if (group.writable.get(i)) partial--;
            if (!previous.equals(key)) {
                group.members.clear(i);
                group.writable.clear(i);
                if (group.members.isEmpty()) groups.remove(previous);
            }
        }
        if (key != null) {
            Group group = groups.computeIfAbsent(key, ignored -> new Group());
            group.members.set(i);
            group.writable.set(i, count < limit);
            if (count < limit) partial++;
            group.total += count;
        }
        vacant.set(i, key == null);
        keys.set(i, key);
        counts[i] = count;
        limits[i] = limit;
        dirty.clear(i);
    }

    /** Call after sync(). Simulations never touch the backing store. */
    long move(K key, long amount, boolean insert, boolean commit) {
        if (amount <= 0) return 0;
        Group group = groups.get(key);
        if (!insert && group == null) return 0;
        if (!insert && !commit) return Math.min(amount, group.total);

        long left = amount;
        Map<Integer, Integer> batch = commit && amount >= 128 ? new LinkedHashMap<>() : null;
        // Top up matching stacks before consuming vacant slots. Keep ascending slot order.
        for (int pass = 0; pass < (insert ? 2 : 1) && left > 0; pass++) {
            if (pass == 0 && group == null) continue;
            BitSet candidates = pass == 1 ? vacant : insert ? group.writable : group.members;
            for (int i = candidates.nextSetBit(0); i >= 0 && left > 0; i = candidates.nextSetBit(i + 1)) {
                int before = counts[i];
                int delta = (int) Math.min(left, insert ? limits[i] - before : before);
                if (delta <= 0) continue;
                if (commit) {
                    // Recheck before writing so a stale slot cannot overwrite a different stack.
                    if (!slots.ordinary(i) || slots.count(i) != before
                            || !java.util.Objects.equals(keys.get(i), slots.key(i))) {
                        invalidate(i);
                        return batch == null ? amount - left : 0;
                    }
                    int after = insert ? before + delta : before - delta;
                    if (batch != null) {
                        batch.put(i, after);
                    } else {
                        invalidate(i);
                        slots.write(i, key, after);
                    }
                }
                left -= delta;
            }
        }
        if (batch != null && !batch.isEmpty()) {
            batch.keySet().forEach(this::invalidate);
            if (batch.size() == 1) batch.forEach((i, n) -> slots.write(i, key, n));
            else slots.writeBatch(key, batch);
        }
        return amount - left;
    }
}
