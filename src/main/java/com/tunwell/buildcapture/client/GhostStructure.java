package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.capture.PlacementTransform;
import com.tunwell.buildcapture.core.PreviewPacking;
import net.minecraft.block.BlockState;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.feature.template.Template;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rebuild from the original template on each turn or reflection. Use vanilla's
 * placement transform so the ghost and the paste agree even on asymmetric builds.
 */
@OnlyIn(Dist.CLIENT)
public final class GhostStructure {
    private final String id;
    private final int baseSizeX;
    private final int baseSizeY;
    private final int baseSizeZ;
    private final int totalBlocks;
    private final BlockState[] basePalette;
    private final int[] basePositions;
    private final int[] baseIndexes;

    /** Bumped on every transform so the client can drop its cached mesh. */
    private int revision;
    private int sizeX;
    private int sizeY;
    private int sizeZ;
    private BlockState[] palette;
    private int[] positions;
    private boolean[] visible;

    public GhostStructure(String id, int sizeX, int sizeY, int sizeZ, int totalBlocks,
                          BlockState[] palette, int[] positions, int[] indexes) {
        this(id, sizeX, sizeY, sizeZ, totalBlocks, palette, positions, indexes, PlacementTransform.IDENTITY);
    }

    GhostStructure(String id, int sizeX, int sizeY, int sizeZ, int totalBlocks,
                   BlockState[] palette, int[] positions, int[] indexes, PlacementTransform transform) {
        this.id = id;
        this.baseSizeX = Math.max(1, sizeX);
        this.baseSizeY = Math.max(1, sizeY);
        this.baseSizeZ = Math.max(1, sizeZ);
        this.totalBlocks = totalBlocks;
        this.basePalette = palette;
        this.basePositions = positions;
        this.baseIndexes = indexes;
        rebuild(transform);
    }

    public String id() {
        return id;
    }

    /** Number of blocks that were sent, which may be less than the full structure. */
    public int blockCount() {
        return positions.length;
    }

    public int totalBlocks() {
        return totalBlocks;
    }

    public int sizeX() {
        return sizeX;
    }

    public int sizeY() {
        return sizeY;
    }

    public int sizeZ() {
        return sizeZ;
    }

    public BlockState state(int index) {
        int paletteIndex = baseIndexes[index];
        if (paletteIndex < 0 || paletteIndex >= palette.length) {
            return net.minecraft.block.Blocks.AIR.defaultBlockState();
        }
        return palette[paletteIndex];
    }

    /** Packed local position after mirroring and rotation. */
    public int position(int index) {
        return positions[index];
    }

    // Persist the final palette and coordinates, not a live template reference.
    BlockState[] palette() { return palette; }
    int[] positions() { return positions; }
    int[] indexes() { return baseIndexes; }

    /** A single layer is already rotated and every model has an exposed top.
     * Share the palette and avoid rebuilding the full visibility map. */
    GhostStructure slice(List<Integer> selected) {
        return new GhostStructure(this, selected);
    }

    private GhostStructure(GhostStructure source, List<Integer> selected) {
        id = source.id;
        baseSizeX = sizeX = source.sizeX;
        baseSizeY = sizeY = source.sizeY;
        baseSizeZ = sizeZ = source.sizeZ;
        totalBlocks = selected.size();
        basePalette = palette = source.palette;
        basePositions = positions = new int[totalBlocks];
        baseIndexes = new int[totalBlocks];
        visible = new boolean[totalBlocks];
        for (int i = 0; i < totalBlocks; i++) {
            int index = selected.get(i);
            positions[i] = source.positions[index];
            baseIndexes[i] = source.baseIndexes[index];
            visible[i] = true;
        }
    }

    /** Changes whenever the rotated block list is rebuilt. */
    public int revision() {
        return revision;
    }

    /**
     * False for a block that is completely enclosed by opaque ghost blocks.
     * Skipping those keeps solid builds cheap without changing what is drawn.
     */
    public boolean visible(int index) {
        return visible[index];
    }

    void rebuild(PlacementTransform transform) {
        revision++;
        Rotation rotation = transform.rotation();
        sizeX = transform.steps % 2 == 0 ? baseSizeX : baseSizeZ;
        sizeY = baseSizeY;
        sizeZ = transform.steps % 2 == 0 ? baseSizeZ : baseSizeX;

        palette = new BlockState[basePalette.length];
        for (int index = 0; index < basePalette.length; index++) {
            BlockState state = basePalette[index];
            palette[index] = state == null ? net.minecraft.block.Blocks.AIR.defaultBlockState()
                    : state.mirror(transform.mirror).rotate(rotation);
        }

        if (rotation == Rotation.NONE && transform.mirror == Mirror.NONE) {
            positions = basePositions;
            computeVisibility();
            return;
        }
        BlockPos offset = transform.origin(BlockPos.ZERO, baseSizeX, baseSizeZ);
        BlockPos.Mutable local = new BlockPos.Mutable();
        positions = new int[basePositions.length];
        for (int index = 0; index < basePositions.length; index++) {
            int packed = basePositions[index];
            local.set(PreviewPacking.x(packed), PreviewPacking.y(packed), PreviewPacking.z(packed));
            BlockPos pos = Template.transform(local, transform.mirror, rotation, BlockPos.ZERO);
            positions[index] = PreviewPacking.pack(pos.getX() + offset.getX(), pos.getY(), pos.getZ() + offset.getZ());
        }
        computeVisibility();
    }

    private void computeVisibility() {
        Map<Integer, Integer> stateByPosition = new HashMap<>(positions.length * 2);
        for (int index = 0; index < positions.length; index++) {
            stateByPosition.put(positions[index], baseIndexes[index]);
        }
        visible = new boolean[positions.length];
        for (int index = 0; index < positions.length; index++) {
            int packed = positions[index];
            int stateIndex = baseIndexes[index];
            BlockState state = stateIndex >= 0 && stateIndex < palette.length
                    ? palette[stateIndex] : null;
            if (state == null || !state.canOcclude()) {
                visible[index] = true;
                continue;
            }
            int x = PreviewPacking.x(packed);
            int y = PreviewPacking.y(packed);
            int z = PreviewPacking.z(packed);
            visible[index] = !(occludes(stateByPosition, x + 1, y, z)
                    && occludes(stateByPosition, x - 1, y, z)
                    && occludes(stateByPosition, x, y + 1, z)
                    && occludes(stateByPosition, x, y - 1, z)
                    && occludes(stateByPosition, x, y, z + 1)
                    && occludes(stateByPosition, x, y, z - 1));
        }
    }

    private boolean occludes(Map<Integer, Integer> stateByPosition, int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= sizeX || y >= sizeY || z >= sizeZ) {
            return false;
        }
        Integer stateIndex = stateByPosition.get(PreviewPacking.pack(x, y, z));
        return stateIndex != null && stateIndex >= 0 && stateIndex < palette.length
                && palette[stateIndex].canOcclude();
    }
}
