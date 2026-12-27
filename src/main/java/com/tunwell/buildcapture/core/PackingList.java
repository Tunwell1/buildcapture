package com.tunwell.buildcapture.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/** A snapshot for one scope. Subtract inventory once per item; round up slots before summing. */
public final class PackingList<T> {
    public static final class Row<T> {
        public final T material;
        public final int need;
        public final int have;
        public final int bring;
        public final int capacity;

        private Row(T material, int need, int have, int capacity) {
            this.material = material;
            this.need = need;
            this.have = have;
            this.capacity = capacity;
            bring = capacity > 0 ? Math.max(0, need - have) : 0;
        }

        public String stacks(int amount) {
            if (capacity <= 0) return "—";
            if (amount < capacity) return Integer.toString(amount);
            int loose = amount % capacity;
            return amount / capacity + "×" + capacity + (loose == 0 ? "" : " + " + loose);
        }
    }

    public final List<Row<T>> rows = new ArrayList<>();
    public final int needed;
    public final int missing;
    public final int slots;
    public final int unmapped;

    public PackingList(Map<T, Integer> demand, Map<T, Integer> inventory, ToIntFunction<T> capacity,
                       Comparator<T> tieBreaker, boolean shortagesOnly) {
        int needed = 0, missing = 0, slots = 0, unmapped = 0;
        for (Map.Entry<T, Integer> entry : demand.entrySet()) {
            T key = entry.getKey();
            Row<T> row = new Row<>(key, entry.getValue(), inventory.getOrDefault(key, 0), capacity.applyAsInt(key));
            if (row.capacity > 0) {
                needed += row.need;
                missing += row.bring;
                if (row.bring > 0) slots += 1 + (row.bring - 1) / row.capacity;
            } else {
                unmapped += row.need;
            }
            if (!shortagesOnly || row.bring > 0) rows.add(row);
        }
        this.needed = needed;
        this.missing = missing;
        this.slots = slots;
        this.unmapped = unmapped;
        rows.sort(Comparator.<Row<T>>comparingInt(r -> shortagesOnly ? r.bring : r.need).reversed()
                .thenComparing(r -> r.material, tieBreaker));
    }
}
