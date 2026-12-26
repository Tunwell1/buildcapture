package com.tunwell.buildcapture.capture;

import com.tunwell.buildcapture.core.TileGrid;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The same post-rotation footprints drive rendering, validation and the server's placement pass. */
public final class PlacementLayout {
    public final List<BlockPos> origins;
    public final BlockPos min;
    public final BlockPos max;

    public PlacementLayout(BlockPos origin, int[] size, TileGrid grid) {
        List<BlockPos> positions = new ArrayList<>(grid.copies);
        for (int i = 0; i < grid.copies; i++) {
            positions.add(origin.offset(grid.offset(i, 0, size[0]), grid.offset(i, 1, size[1]),
                    grid.offset(i, 2, size[2])));
        }
        origins = Collections.unmodifiableList(positions);
        BlockPos end = positions.get(grid.copies - 1);
        min = new BlockPos(Math.min(origin.getX(), end.getX()), Math.min(origin.getY(), end.getY()),
                Math.min(origin.getZ(), end.getZ()));
        max = min.offset(size[0] * grid.count(0) - 1, size[1] * grid.count(1) - 1, size[2] * grid.count(2) - 1);
    }

    public boolean outsideWorld(int height) {
        return min.getY() < 0 || max.getY() >= height || max.getY() < min.getY();
    }

    public boolean tooFar(BlockPos player) {
        for (BlockPos pos : origins) {
            if (player.distSqr(pos) > StructureActions.MAX_PLACE_DISTANCE * StructureActions.MAX_PLACE_DISTANCE) return true;
        }
        return false;
    }

    /** Move the first tile by the entire span, so even a negative grid abuts the previous one. */
    public BlockPos adjacent(Direction direction) {
        int span = direction.getAxis().choose(max.getX() - min.getX(), max.getY() - min.getY(), max.getZ() - min.getZ());
        return origins.get(0).relative(direction, span + 1);
    }
}
