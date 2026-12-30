package com.tunwell.buildcapture.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.ToIntFunction;

/** Newest-first history, bounded by both edit count and a shared memory budget. */
public final class UndoHistory<T> {
    private final Deque<T> entries = new ArrayDeque<>();
    private final ToIntFunction<T> weight;
    private long used;

    public UndoHistory(ToIntFunction<T> weight) {
        this.weight = weight;
    }

    public void push(T value, int maxEntries, int budget) {
        int cost = cost(value);
        if (maxEntries < 1 || cost > budget) {
            clear();
            return;
        }
        while (!entries.isEmpty() && (entries.size() >= maxEntries || used + cost > budget)) {
            used -= cost(entries.removeLast());
        }
        entries.addFirst(value);
        used += cost;
    }

    public T peek() { return entries.peekFirst(); }
    public int size() { return entries.size(); }

    public T pop() {
        T value = entries.pollFirst();
        if (value != null) used -= cost(value);
        return value;
    }

    public void clear() {
        entries.clear();
        used = 0;
    }

    private int cost(T value) { return Math.max(1, weight.applyAsInt(value)); }
}
