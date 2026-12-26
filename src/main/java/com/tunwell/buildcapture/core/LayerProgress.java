package com.tunwell.buildcapture.core;

/** A blueprint counts only template blocks. An unloaded chunk is neither air
 * nor a match, and must never cause a false completion. */
public final class LayerProgress {
    public enum State { UNKNOWN, MISSING, WRONG, TURN, MATCH }

    private final int[][] indices;
    private final int[] layers;
    private final State[] states;
    private final int[][] counts;
    private final int[] totals = new int[State.values().length];
    private int manual = -1;

    public LayerProgress(int height, int[] layers) {
        this.layers = layers;
        indices = new int[height][];
        counts = new int[height][State.values().length];
        states = new State[layers.length];
        for (int y : layers) {
            counts[y][State.UNKNOWN.ordinal()]++;
        }
        for (int y = 0; y < height; y++) {
            indices[y] = new int[count(y, State.UNKNOWN)];
        }
        int[] next = new int[height];
        for (int i = 0; i < layers.length; i++) {
            int y = layers[i];
            indices[y][next[y]++] = i;
            states[i] = State.UNKNOWN;
        }
        totals[State.UNKNOWN.ordinal()] = layers.length;
    }

    public boolean update(int index, State state) {
        State previous = states[index];
        if (previous == state) {
            return false;
        }
        int[] row = counts[layers[index]];
        row[previous.ordinal()]--;
        totals[previous.ordinal()]--;
        states[index] = state;
        row[state.ordinal()]++;
        totals[state.ordinal()]++;
        return true;
    }

    public State state(int index) { return states[index]; }
    public int total(State state) { return totals[state.ordinal()]; }
    public int count(int y, State state) { return counts[y][state.ordinal()]; }
    public int[] indices(int y) { return indices[y]; }
    public boolean automatic() { return manual < 0; }
    public boolean complete() { return total(State.MATCH) == layers.length; }

    public void restoreLayer(int y) {
        manual = y >= 0 && y < indices.length && indices[y].length != 0 ? y : -1;
    }

    /** Prefer a layer with work the player can actually see. */
    public int current() {
        if (!automatic()) {
            return manual;
        }
        int fallback = -1;
        for (int y = 0; y < indices.length; y++) {
            int remaining = indices[y].length - count(y, State.MATCH);
            if (remaining > count(y, State.UNKNOWN)) {
                return y;
            }
            if (remaining > 0 && fallback < 0) {
                fallback = y;
            }
        }
        return fallback;
    }

    /** Manual stepping skips empty levels, including gaps between floors. */
    public void step(int direction) {
        if (direction == 0) {
            manual = -1;
            return;
        }
        int from = current();
        if (from < 0 && direction < 0) {
            from = indices.length;
        }
        for (int y = from + direction; y >= 0 && y < indices.length; y += direction) {
            if (indices[y].length > 0) {
                manual = y;
                return;
            }
        }
    }
}
