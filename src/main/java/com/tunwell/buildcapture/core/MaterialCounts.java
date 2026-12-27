package com.tunwell.buildcapture.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Incremental quantities, keyed by the material a builder carries rather than a block state. */
public final class MaterialCounts<T> {
    public static final int ALL = -1;

    private static final class Counts<T> {
        final Map<T, Integer> design = new HashMap<>();
        final Map<T, Integer> remaining = new HashMap<>();
    }

    private final Counts<T> all = new Counts<>();
    private final List<Counts<T>> layers = new ArrayList<>();
    private int revision;

    public MaterialCounts(int height) {
        for (int i = 0; i < height; i++) layers.add(new Counts<>());
    }

    public void record(int layer, T material, int amount) {
        all.design.merge(material, amount, Integer::sum);
        layers.get(layer).design.merge(material, amount, Integer::sum);
    }

    /** The scanner supplies the old and new deficit, including partial stacks in one cell. */
    public void update(int layer, T material, int previous, int current) {
        if (previous == current) return;
        adjust(all.remaining, material, current - previous);
        adjust(layers.get(layer).remaining, material, current - previous);
        revision++;
    }

    private void adjust(Map<T, Integer> counts, T key, int delta) {
        int amount = counts.getOrDefault(key, 0) + delta;
        if (amount == 0) counts.remove(key);
        else counts.put(key, amount);
    }

    public Map<T, Integer> quantities(int layer, boolean fullDesign) {
        Counts<T> counts = layer == ALL ? all : layers.get(layer);
        return Collections.unmodifiableMap(fullDesign ? counts.design : counts.remaining);
    }

    public int revision() { return revision; }
}
