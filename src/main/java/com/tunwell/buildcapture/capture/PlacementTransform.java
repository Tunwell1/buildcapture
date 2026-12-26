package com.tunwell.buildcapture.capture;

import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.feature.template.Template;

/** Vanilla reflects the original template first, then turns it around local zero. */
public final class PlacementTransform {
    public static final PlacementTransform IDENTITY = new PlacementTransform(0, Mirror.NONE);
    private static final Rotation[] TURNS = {Rotation.NONE, Rotation.CLOCKWISE_90,
            Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};

    public final int steps;
    public final Mirror mirror;

    public PlacementTransform(int steps, Mirror mirror) {
        this.steps = Math.floorMod(steps, 4);
        this.mirror = mirror;
    }

    public Rotation rotation() {
        return TURNS[steps];
    }

    public PlacementTransform nextMirror() {
        return new PlacementTransform(steps, mirror == Mirror.NONE ? Mirror.FRONT_BACK
                : mirror == Mirror.FRONT_BACK ? Mirror.LEFT_RIGHT : Mirror.NONE);
    }

    public String mirrorAxis() {
        return mirror == Mirror.FRONT_BACK ? "X" : mirror == Mirror.LEFT_RIGHT ? "Z" : "—";
    }

    public int[] size(int x, int y, int z) {
        return steps % 2 == 0 ? new int[]{x, y, z} : new int[]{z, y, x};
    }

    /** Keep the minimum corner of the footprint fixed for both the ghost and the paste. */
    public BlockPos origin(BlockPos corner, int sizeX, int sizeZ) {
        return Template.getZeroPositionWithTransform(corner, mirror, rotation(), sizeX, sizeZ);
    }
}
