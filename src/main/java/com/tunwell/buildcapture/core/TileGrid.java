package com.tunwell.buildcapture.core;

/** Signed steps from the first copy to the opposite corner, in world axes. */
public final class TileGrid {
    public static final int MAX_COPIES = 64;
    public static final int MAX_CELLS = 262_144;
    public static final TileGrid SINGLE = new TileGrid(0, 0, 0);

    private final int[] steps;
    public final int copies;

    private TileGrid(int x, int y, int z) {
        steps = new int[]{x, y, z};
        copies = count(0) * count(1) * count(2);
    }

    /** A line or plane, never a volume. Check before multiplying untrusted counts. */
    public static TileGrid create(int x, int y, int z) {
        if (x != 0 && y != 0 && z != 0) return null;
        if (x <= -MAX_COPIES || x >= MAX_COPIES || y <= -MAX_COPIES || y >= MAX_COPIES
                || z <= -MAX_COPIES || z >= MAX_COPIES) return null;
        if (x == 0 && y == 0 && z == 0) return SINGLE;
        TileGrid grid = new TileGrid(x, y, z);
        return grid.copies <= MAX_COPIES ? grid : null;
    }

    public int steps(int axis) {
        return steps[axis];
    }

    public int count(int axis) {
        return Math.abs(steps[axis]) + 1;
    }

    public TileGrid extend(int axis, int delta) {
        int[] next = steps.clone();
        next[axis] += delta;
        return create(next[0], next[1], next[2]);
    }

    /** The batch work budget includes template air. Single pastes keep their existing limits. */
    public boolean fits(int[] size) {
        if (size[0] <= 0 || size[1] <= 0 || size[2] <= 0) return false;
        return copies == 1 || size[0] <= MAX_CELLS / copies / size[1] / size[2];
    }

    /** Index zero always denotes the original preview, even when extending west, down or north. */
    public int offset(int index, int axis, int stride) {
        if (axis >= 1) index /= count(0);
        if (axis == 2) index /= count(1);
        return (index % count(axis)) * Integer.signum(steps[axis]) * stride;
    }
}
