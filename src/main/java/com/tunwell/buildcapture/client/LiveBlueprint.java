package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.core.LayerProgress;
import com.tunwell.buildcapture.core.LayerProgress.State;
import com.tunwell.buildcapture.core.PreviewPacking;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.state.Property;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A pinned ghost observes the client world. It never sends a placement request. */
@Mod.EventBusSubscriber(modid = BuildCapture.MOD_ID, value = Dist.CLIENT)
public final class LiveBlueprint {
    private static final int SCAN_BUDGET = 4096;
    private static final int RADIUS = 32;
    @Nullable private static LiveBlueprint active;
    @Nullable private static ClientWorld attached;
    @Nullable private static Path file;

    private final ClientWorld level;
    final GhostStructure source;
    final BlockPos origin;
    final LayerProgress progress;
    final List<Integer> visible = new ArrayList<>();
    final Map<Block, Integer> remaining = new HashMap<>();
    private final Int2IntOpenHashMap byPosition = new Int2IntOpenHashMap();
    @Nullable GhostStructure slice;
    int layer = -1;
    int target = -1;
    private int cursor;
    private int delay;
    private boolean dirty = true;
    private boolean announced;
    private BlockPos center;

    private int saveDelay;

    LiveBlueprint(ClientWorld level, GhostStructure source, BlockPos origin) {
        this.level = level;
        this.source = source;
        this.origin = origin;
        int[] ys = new int[source.blockCount()];
        byPosition.defaultReturnValue(-1);
        for (int i = 0; i < ys.length; i++) {
            ys[i] = PreviewPacking.y(source.position(i));
            byPosition.put(source.position(i), i);
        }
        progress = new LayerProgress(source.sizeY(), ys);
    }

    @Nullable
    public static LiveBlueprint current() {
        return active;
    }

    static void pin(GhostStructure ghost, BlockPos origin) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        attach(mc);
        active = new LiveBlueprint(mc.level, ghost, origin);
        if (file != null) BlueprintStore.save(file, active);
        active.scan(mc.player.blockPosition());
        mc.player.playSound(SoundEvents.BEACON_ACTIVATE, 0.45F, 1.6F);
    }

    static void stop() {
        if (file != null) BlueprintStore.remove(file);
        active = null;
        GhostRenderer.release();
    }

    private static void detach() {
        if (active != null && active.saveDelay > 0 && file != null) BlueprintStore.save(file, active);
        active = null;
        file = null;
        attached = null;
        GhostRenderer.release();
    }

    private static void attach(Minecraft mc) {
        if (attached == mc.level) return;
        detach();
        attached = mc.level;
        file = BlueprintStore.file(mc);
        if (file != null) active = BlueprintStore.load(file, mc);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        PlacementPreview.stop();
        detach();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            if (attached != null) detach();
            return;
        }
        attach(mc);
        if (active == null) return;
        if (active.saveDelay > 0 && --active.saveDelay == 0 && file != null) BlueprintStore.save(file, active);
        if (active.delay > 0) {
            active.delay--;
        } else {
            active.scan(mc.player.blockPosition());
        }
    }

    BlockPos position(int index) {
        int packed = source.position(index);
        return origin.offset(PreviewPacking.x(packed), PreviewPacking.y(packed), PreviewPacking.z(packed));
    }

    int at(int x, int y, int z) {
        return byPosition.get(PreviewPacking.pack(x, y, z));
    }

    private void scan(BlockPos player) {
        int end = Math.min(cursor + SCAN_BUDGET, source.blockCount());
        for (; cursor < end; cursor++) {
            BlockPos pos = position(cursor);
            BlockState expected = source.state(cursor);
            State state = level.hasChunkAt(pos) ? compare(expected, level.getBlockState(pos)) : State.UNKNOWN;
            State previous = progress.state(cursor);
            if (!progress.update(cursor, state)) {
                continue;
            }
            if (previous == State.MISSING || previous == State.WRONG) {
                remaining.compute(expected.getBlock(), (key, n) -> n == 1 ? null : n - 1);
            }
            if (state == State.MISSING || state == State.WRONG) {
                remaining.merge(expected.getBlock(), 1, Integer::sum);
            }
            dirty |= PreviewPacking.y(source.position(cursor)) == layer;
        }
        if (cursor == source.blockCount()) {
            cursor = 0;
            delay = 3;
            if (progress.complete() && !announced) {
                Minecraft.getInstance().player.playSound(SoundEvents.PLAYER_LEVELUP, 0.5F, 1.3F);
                Minecraft.getInstance().player.displayClientMessage(
                        new TranslationTextComponent("buildcapture.plan.complete", source.id()), true);
                announced = true;
            }
        }
        refresh(player);
    }

    /** Check placement choices, not time-dependent properties like powered, lit or age. */
    static State compare(BlockState expected, BlockState actual) {
        if (actual.isAir()) {
            return State.MISSING;
        }
        if (expected.getBlock() != actual.getBlock()) {
            return State.WRONG;
        }
        return expected == actual || mismatch(expected, actual) == null ? State.MATCH : State.TURN;
    }

    @Nullable
    static Property<?> mismatch(BlockState expected, BlockState actual) {
        if (expected.getBlock() != actual.getBlock()) {
            return null;
        }
        for (Property<?> property : expected.getProperties()) {
            switch (property.getName()) {
                case "axis": case "facing": case "rotation": case "half":
                case "type": case "part": case "face": case "hinge":
                    if (!expected.getValue(property).equals(actual.getValue(property))) {
                        return property;
                    }
                    break;
                default:
                    break;
            }
        }
        return null;
    }

    void step(int delta) {
        progress.step(delta);
        saveDelay = 20;
        refresh(Minecraft.getInstance().player.blockPosition());
    }

    private void refresh(BlockPos player) {
        int selected = progress.current();
        if (dirty || selected != layer || center == null || center.distSqr(player) > 64) {
            layer = selected;
            dirty = false;
            center = player;
            visible.clear();
            slice = null;
            target = -1;
            if (layer < 0) {
                return;
            }
            List<Integer> missing = new ArrayList<>();
            double nearest = Double.MAX_VALUE;
            for (int i : progress.indices(layer)) {
                State state = progress.state(i);
                if (state == State.UNKNOWN || state == State.MATCH) {
                    continue;
                }
                BlockPos pos = position(i);
                double distance = pos.distSqr(player);
                if (distance < nearest) {
                    nearest = distance;
                    target = i;
                }
                if (Math.abs(pos.getX() - player.getX()) <= RADIUS
                        && Math.abs(pos.getZ() - player.getZ()) <= RADIUS) {
                    visible.add(i);
                    if (state == State.MISSING) {
                        missing.add(i);
                    }
                }
            }
            if (!missing.isEmpty()) {
                slice = source.slice(missing);
            }
        }
        // Follow the builder within the cached patch without remeshing it.
        double best = target < 0 ? Double.MAX_VALUE : position(target).distSqr(player);
        for (int i : visible) {
            double distance = position(i).distSqr(player);
            if (distance < best) {
                best = distance;
                target = i;
            }
        }
    }
}
