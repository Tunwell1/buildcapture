package com.tunwell.buildcapture.capture;

import com.tunwell.buildcapture.core.TileGrid;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;

import java.util.Map;

/** All settings that must agree between the server survey and the final paste. */
public final class PlacementRequest {
    public final PlacementTransform transform;
    public final BlockPos origin;
    public final PlacementMode mode;
    public final Map<Block, Block> changes;
    public final boolean replaceContainers;
    public final boolean allowOverflow;
    public final TileGrid grid;

    public PlacementRequest(PlacementTransform transform, BlockPos origin, PlacementMode mode,
                            Map<Block, Block> changes, boolean replaceContainers, boolean allowOverflow) {
        this(transform, origin, mode, changes, replaceContainers, allowOverflow, TileGrid.SINGLE);
    }

    public PlacementRequest(PlacementTransform transform, BlockPos origin, PlacementMode mode,
                            Map<Block, Block> changes, boolean replaceContainers, boolean allowOverflow, TileGrid grid) {
        this.transform = transform;
        this.origin = origin;
        this.mode = mode;
        this.changes = changes;
        this.replaceContainers = replaceContainers;
        this.allowOverflow = allowOverflow;
        this.grid = grid;
    }
}
