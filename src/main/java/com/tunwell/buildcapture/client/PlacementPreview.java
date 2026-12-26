package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.capture.MaterialPalette;
import com.tunwell.buildcapture.capture.PlacementLayout;
import com.tunwell.buildcapture.capture.PlacementMode;
import com.tunwell.buildcapture.capture.PlacementRequest;
import com.tunwell.buildcapture.capture.PlacementTransform;
import com.tunwell.buildcapture.capture.StructureCatalog;
import com.tunwell.buildcapture.core.FaceAnchor;
import com.tunwell.buildcapture.core.TileGrid;
import com.tunwell.buildcapture.network.ModNetwork;
import com.tunwell.buildcapture.network.PreviewRequestPacket;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Direction;
import net.minecraft.util.Mirror;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * "Ghost" placement: the structure is not placed until the player confirms, so
 * the exact spot can be adjusted first. The server sends the block list once
 * the preview starts, and the client draws it as translucent block models; the
 * server still validates the position and the id.
 */
@OnlyIn(Dist.CLIENT)
public final class PlacementPreview {
    @Nullable
    private static String id;
    @Nullable
    private static BlockPos origin;
    @Nullable
    private static GhostStructure ghost;
    private static int sizeX;
    private static int sizeY;
    private static int sizeZ;
    private static PlacementTransform transform = PlacementTransform.IDENTITY;
    @Nullable private static Direction snappedFace;
    private static FaceAnchor anchor = FaceAnchor.CENTER;
    private static PlacementMode mode = PlacementMode.INCLUDE_AIR;
    private static TileGrid grid = TileGrid.SINGLE;
    @Nullable private static PlacementLayout layout;
    @Nullable private static Direction repeat;
    private static boolean tiling;
    private static boolean blueprint;
    private static Map<Block, Block> changes = Collections.emptyMap();

    private PlacementPreview() {
    }

    public static boolean active() {
        return id != null && origin != null;
    }

    @Nullable
    public static String id() {
        return id;
    }

    @Nullable
    public static BlockPos origin() {
        return origin;
    }

    static PlacementTransform transform() {
        return transform;
    }

    static PlacementMode mode() {
        return mode;
    }

    static PlacementRequest request(boolean allowOverflow) {
        return new PlacementRequest(transform, origin, mode, changes, false, allowOverflow, grid);
    }

    static PlacementLayout layout() {
        if (layout == null) layout = new PlacementLayout(origin, size(), grid);
        return layout;
    }

    private static void moved() {
        layout = null;
        PreviewSurvey.changed();
    }

    static TileGrid grid() { return grid; }
    static boolean tiling() { return tiling; }
    @Nullable static Direction repeat() { return repeat; }

    static void toggleTiling() {
        if (active() && !blueprint) tiling = !tiling;
    }

    static void extend(Direction direction) {
        if (!active() || !tiling) return;
        TileGrid next = grid.extend(direction.getAxis().ordinal(), direction.getAxisDirection().getStep());
        if (next == null || !next.fits(size())) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) mc.player.displayClientMessage(next == null
                    ? new TranslationTextComponent("buildcapture.preview.grid_limit", TileGrid.MAX_COPIES)
                    : new TranslationTextComponent("buildcapture.capture.grid_limit", TileGrid.MAX_CELLS), true);
            return;
        }
        grid = next;
        moved();
    }

    static void toggleRepeat() {
        Minecraft mc = Minecraft.getInstance();
        if (active() && !blueprint && mc.player != null) {
            repeat = repeat == null ? Direction.orderedByNearest(mc.player)[0] : null;
        }
    }

    static void adjacent() {
        Minecraft mc = Minecraft.getInstance();
        if (active() && !blueprint && mc.player != null) step(Direction.orderedByNearest(mc.player)[0]);
    }

    private static void step(Direction direction) {
        // Don't clamp this to the world ceiling: that would overlap the previous paste.
        origin = layout().adjacent(direction);
        moved();
    }

    static void placed() {
        if (repeat == null) stop();
        else step(repeat);
    }

    static void toggleAir() {
        if (active() && !blueprint) {
            mode = mode.next();
            PreviewSurvey.changed();
        }
    }

    @Nullable
    static FaceAnchor anchor() {
        return snappedFace == null ? null : anchor;
    }

    private static BlockPos anchorOffset() {
        if (snappedFace == null) return BlockPos.ZERO;
        int[] offset = anchor.offset(size(), snappedFace.getAxis().ordinal(), snappedFace.getAxisDirection().getStep());
        return new BlockPos(offset[0], offset[1], offset[2]);
    }

    /** Preserve this world cell when the rotated footprint or contact point changes. */
    @Nullable
    static BlockPos contact() {
        return origin == null ? null : origin.offset(anchorOffset());
    }

    static void snap() {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mc.player == null) return;
        RayTraceResult hit = mc.player.pick(64.0D, 1.0F, false);
        if (hit.getType() != RayTraceResult.Type.BLOCK) {
            mc.player.displayClientMessage(new TranslationTextComponent("buildcapture.preview.aim"), true);
            return;
        }
        BlockRayTraceResult block = (BlockRayTraceResult) hit;
        snappedFace = block.getDirection();
        anchor = FaceAnchor.CENTER;
        origin = block.getBlockPos().relative(snappedFace).subtract(anchorOffset());
        moved();
    }

    static void cycleAnchor() {
        if (snappedFace == null || !active()) return;
        BlockPos fixed = contact();
        anchor = anchor.next(size(), snappedFace.getAxis().ordinal(), snappedFace.getAxisDirection().getStep());
        origin = fixed.subtract(anchorOffset());
        moved();
    }

    /** Block list from the server, or {@code null} while loading or when it is too large. */
    @Nullable
    public static GhostStructure ghost() {
        return ghost;
    }

    /** Footprint after rotation, as {x, y, z}. */
    public static int[] size() {
        return transform.size(sizeX, sizeY, sizeZ);
    }

    public static boolean blueprint() {
        return blueprint;
    }

    public static void start(StructureCatalog.Entry entry, int rotation, PlacementMode placementMode, boolean plan,
                             Map<Block, Block> replacements) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        BlockPos size = entry.size();
        id = entry.id().toString();
        ghost = null;
        sizeX = Math.max(1, size.getX());
        sizeY = Math.max(1, size.getY());
        sizeZ = Math.max(1, size.getZ());
        transform = new PlacementTransform(rotation, Mirror.NONE);
        mode = placementMode;
        blueprint = plan;
        changes = new HashMap<>(replacements);
        reset();
        ModNetwork.CHANNEL.sendToServer(new PreviewRequestPacket(id));
    }

    /** Two blocks in front of the player, at the level of the ground. */
    private static BlockPos defaultOrigin(Minecraft minecraft) {
        if (minecraft.player == null) {
            return BlockPos.ZERO;
        }
        Direction facing = minecraft.player.getDirection();
        return minecraft.player.blockPosition().relative(facing, 2).below();
    }

    public static void reset() {
        Minecraft minecraft = Minecraft.getInstance();
        if (id == null || minecraft.player == null) {
            return;
        }
        snappedFace = null;
        anchor = FaceAnchor.CENTER;
        grid = TileGrid.SINGLE;
        repeat = null;
        tiling = false;
        origin = defaultOrigin(minecraft);
        clamp();
        moved();
    }

    public static void move(int dx, int dy, int dz) {
        if (!active() || origin == null) {
            return;
        }
        origin = origin.offset(dx, dy, dz);
        if (dy != 0) clamp();
        moved();
    }

    /** Moves along the player's horizontal facing. */
    public static void moveForward(int blocks) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        Direction facing = minecraft.player.getDirection();
        move(facing.getStepX() * blocks, 0, facing.getStepZ() * blocks);
    }

    /** Moves to the player's right, relative to where they look. */
    public static void moveSideways(int blocks) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        Direction facing = minecraft.player.getDirection();
        move(-facing.getStepZ() * blocks, 0, facing.getStepX() * blocks);
    }

    /**
     * Turns the preview by a number of quarter turns. Positive is the same
     * direction as the {@code R} key; negative comes from scrolling the other
     * way, so the wheel can be used as a dial instead of only paging forward.
     */
    public static void rotate(int steps) {
        if (!active() || steps == 0) {
            return;
        }
        applyTransform(new PlacementTransform(transform.steps + steps, transform.mirror));
    }

    /** One quarter turn, as used by {@code R}. */
    public static void rotate() {
        rotate(1);
    }

    public static void mirror() {
        if (active()) applyTransform(transform.nextMirror());
    }

    private static void applyTransform(PlacementTransform next) {
        BlockPos fixed = contact();
        transform = next;
        origin = fixed.subtract(anchorOffset());
        if (ghost != null) ghost.rebuild(transform);
        moved();
    }

    public static void confirm() {
        if (!active() || id == null || origin == null) {
            return;
        }
        // Keep an invalid preview editable, rather than losing it on a rejected paste.
        if (outsideWorld() || tooFar()) return;
        if ((blueprint || !changes.isEmpty()) && ghost == null) {
            planMessage("loading");
            return;
        }
        if (blueprint) {
            LiveBlueprint.pin(ghost, origin);
            stop();
            return;
        }
        PreviewSurvey.confirm();
    }

    public static void stop() {
        id = null;
        origin = null;
        ghost = null;
        transform = PlacementTransform.IDENTITY;
        snappedFace = null;
        mode = PlacementMode.INCLUDE_AIR;
        grid = TileGrid.SINGLE;
        tiling = false;
        repeat = null;
        moved();
        blueprint = false;
        changes = Collections.emptyMap();
    }

    /**
     * Called from the network thread's scheduled client task. A reply for an id
     * that is no longer being previewed is ignored, which also covers a fast
     * switch from one structure to another.
     */
    public static void setGhost(String ghostId, int sizeX, int sizeY, int sizeZ, int total,
                                boolean limited, BlockState[] palette, int[] positions,
                                int[] indexes) {
        if (Minecraft.getInstance().screen instanceof PaletteScreen) {
            ((PaletteScreen) Minecraft.getInstance().screen).receive(ghostId, limited, palette, indexes);
            return;
        }
        if (id == null || !id.equals(ghostId)) {
            return;
        }
        BlockPos fixed = contact();
        PlacementPreview.sizeX = sizeX;
        PlacementPreview.sizeY = sizeY;
        PlacementPreview.sizeZ = sizeZ;
        if (!grid.fits(size())) grid = TileGrid.SINGLE;
        if (snappedFace != null) origin = fixed.subtract(anchorOffset());
        else clamp();
        moved();
        if ((blueprint || !changes.isEmpty()) && (limited || positions.length == 0 || palette.length == 0
                || positions.length != indexes.length)) {
            planMessage(limited ? "large" : "empty");
            stop();
            return;
        }
        if (limited) {
            ghost = null;
            showLimited(total);
            return;
        }
        if (positions.length == 0 || palette.length == 0
                || positions.length != indexes.length) {
            ghost = null;
            return;
        }
        if (!changes.isEmpty()) {
            for (int i = 0; i < palette.length; i++) palette[i] = MaterialPalette.apply(palette[i], changes);
        }
        ghost = new GhostStructure(ghostId, sizeX, sizeY, sizeZ, total,
                palette, positions, indexes, transform);
    }

    private static void planMessage(String key) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(new TranslationTextComponent("buildcapture.plan." + key), false);
        }
    }

    private static void showLimited(int total) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        String count = total > 0 ? Integer.toString(total) : "?";
        minecraft.player.displayClientMessage(new TranslationTextComponent(
                "buildcapture.preview.limited", count), false);
    }

    /** True when the footprint would leave the build height. */
    public static boolean outsideWorld() {
        return origin != null && layout().outsideWorld(buildHeight());
    }

    static boolean tooFar() {
        Minecraft mc = Minecraft.getInstance();
        return !blueprint && origin != null && mc.player != null && layout().tooFar(mc.player.blockPosition());
    }

    private static void clamp() {
        if (origin == null) {
            return;
        }
        int height = buildHeight();
        int top = height - sizeY;
        int y = Math.max(0, Math.min(origin.getY(), Math.max(0, top)));
        origin = new BlockPos(origin.getX(), y, origin.getZ());
    }

    private static int buildHeight() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 256 : minecraft.level.dimensionType().logicalHeight();
    }
}
