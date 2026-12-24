package com.sophisticatedcells.cell;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/** Run with plain JDK 21. No game bootstrap or production inventory required. */
public final class SlotIndexCheck implements SlotIndex.Slots<Integer> {
    private final Integer[] keys = new Integer[108];
    private final int[] counts = new int[108];
    private boolean custom;
    private int reads;
    private int batches;
    private int writes;

    public boolean ordinary(int i) { return !custom; }
    public Integer key(int i) { reads++; return keys[i]; }
    public int count(int i) { return counts[i]; }
    public int limit(int i) { return i % 8 == 0 ? Integer.MAX_VALUE : 64 << (i % 7); }
    public void write(int i, Integer key, int count) {
        writes++;
        keys[i] = count == 0 ? null : key;
        counts[i] = count;
    }

    public void writeBatch(Integer key, Map<Integer, Integer> changes) {
        batches++;
        changes.forEach((slot, n) -> write(slot, key, n));
    }

    private long reference(int key, long amount, boolean insert, boolean commit) {
        long left = amount;
        for (int pass = 0; pass < (insert ? 2 : 1); pass++) {
            for (int i = 0; i < keys.length && left > 0; i++) {
                if (pass == 0 ? !Objects.equals(key, keys[i]) : keys[i] != null) continue;
                int delta = (int) Math.min(left, insert ? limit(i) - counts[i] : counts[i]);
                if (commit && delta > 0) write(i, key, counts[i] + (insert ? delta : -delta));
                left -= delta;
            }
        }
        return amount - left;
    }

    private static void check(boolean ok, int step) {
        if (!ok) throw new AssertionError("step " + step);
    }

    public static void main(String[] args) {
        var rng = new Random(73);
        var actual = new SlotIndexCheck();
        var baseline = new SlotIndexCheck();
        var index = new SlotIndex<>(actual, actual.keys.length);
        check(index.sync() && index.empty() && index.hasVacancy(), -1);
        actual.reads = 0;
        check(index.sync() && actual.reads == 0, -2);
        var expected = new HashMap<Integer, Long>();
        var seen = new HashMap<Integer, Long>();
        for (int step = 0; step < 200_000; step++) {
            if (step % 31 == 0) {
                int slot = rng.nextInt(108), key = rng.nextInt(48), value = rng.nextInt(65);
                actual.write(slot, key, value);
                baseline.write(slot, key, value);
                index.invalidate(slot);
            }
            if (step % 977 == 0) index.invalidate(-1);
            check(index.sync(), step);
            int key = rng.nextInt(48);
            long amount = switch (step % 13) {
                case 0 -> Long.MAX_VALUE;
                case 1 -> 0;
                case 2 -> 2147483648L;
                default -> rng.nextInt(5000);
            };
            boolean put = rng.nextBoolean(), commit = rng.nextBoolean();
            int before = actual.writes;
            long result = index.move(key, amount, put, commit);
            check(result == baseline.reference(key, amount, put, commit), step);
            check(commit || actual.writes == before, step);
            check(index.sync() && Arrays.equals(actual.keys, baseline.keys)
                    && Arrays.equals(actual.counts, baseline.counts), step);
            expected.clear();
            seen.clear();
            boolean partial = false, vacant = false;
            for (int i = 0; i < 108; i++) {
                if (baseline.keys[i] == null) {
                    vacant = true;
                } else {
                    partial |= baseline.counts[i] < baseline.limit(i);
                    expected.merge(baseline.keys[i], (long) baseline.counts[i], Long::sum);
                }
            }
            index.enumerate(seen::put);
            check(seen.equals(expected) && expected.isEmpty() == index.empty()
                    && partial == index.hasPartialStack() && vacant == index.hasVacancy(), step);
        }
        actual.custom = true;
        index.invalidate(1);
        check(!index.sync() && actual.batches > 0, -3);
        System.out.println("PASS 200000 operations, " + actual.batches + " batches");
    }
}
