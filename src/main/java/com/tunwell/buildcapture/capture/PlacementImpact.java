package com.tunwell.buildcapture.capture;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Counts cover all inspected cells. Only the overlay samples are bounded. */
public final class PlacementImpact {
    public static final int MAX_MARKERS = 256;
    public final int limit;
    public int added;
    public int replaced;
    public int protectedCount;
    public int skipped;
    public int unknown;
    public final List<BlockPos> replacements = new ArrayList<>();
    public final List<BlockPos> protectedBlocks = new ArrayList<>();

    public PlacementImpact(int limit) {
        this.limit = limit;
    }

    public boolean overflow() {
        return (long) added + replaced > limit;
    }

    void protect(BlockPos pos) {
        protectedCount++;
        if (protectedBlocks.size() < MAX_MARKERS) protectedBlocks.add(pos.immutable());
    }

    void replace(BlockPos pos) {
        replaced++;
        if (replacements.size() < MAX_MARKERS) replacements.add(pos.immutable());
    }
}
