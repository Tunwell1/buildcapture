package com.tunwell.buildcapture.capture;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.config.BuildCaptureConfig;
import com.tunwell.buildcapture.core.UndoHistory;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.IClearable;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorldReader;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.template.BlockIgnoreStructureProcessor;
import net.minecraft.world.gen.feature.template.PlacementSettings;
import net.minecraft.world.gen.feature.template.Template;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.server.FMLServerStoppedEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Bounded terrain history per connected player. The processor sees the actual rotated
 * palette before vanilla writes its first block, including sparse templates. */
@Mod.EventBusSubscriber(modid = BuildCapture.MOD_ID)
public final class PlacementUndo extends BlockIgnoreStructureProcessor {
    public enum Status { RESTORED, NOTHING, DIMENSION, UNLOADED, CONFLICT }

    private static final Map<UUID, UndoHistory<PlacementUndo>> LAST = new HashMap<>();
    private static final ThreadLocal<PlacementUndo> ACTIVE = new ThreadLocal<>();
    private final RegistryKey<World> dimension;
    private final PlacementRequest request;
    @Nullable private final PlacementImpact report;
    private final int limit = BuildCaptureConfig.CAPTURE_UNDO_MAX_BLOCKS.get();
    private final List<BlockSnapshot> before = new ArrayList<>();
    private final List<BlockSnapshot> after = new ArrayList<>();
    private final List<UUID> spawned = new ArrayList<>();
    private final String spawnTag = "bc_" + UUID.randomUUID();
    private boolean overflow;
    // Multi-tile pastes reserve the entire undo before the first tile can write.
    // Keep only a bit per entry. Vanilla picks its palette deterministically by origin.
    @Nullable private BitSet selected;
    private int entry;
    private boolean replay;

    private PlacementUndo(ServerWorld world, PlacementRequest request, @Nullable PlacementImpact report) {
        super(Collections.emptyList());
        this.dimension = world.dimension();
        this.request = request;
        this.report = report;
    }

    // Template processes the entire palette before it writes blocks or spawns entities.
    // Abort during that pass if a previously undoable placement grew past the limit.
    private static final class UndoLimitReached extends RuntimeException { }

    static StructureActions.PlaceStatus place(ServerPlayerEntity player, Template template,
                                              PlacementLayout layout, PlacementSettings settings,
                                              PlacementRequest request, @Nullable PlacementImpact report) {
        ServerWorld world = player.getLevel();
        PlacementUndo edit = new PlacementUndo(world, request, report);
        settings.addProcessor(edit);
        if (report != null) {
            // The survey drops every entry, ignores entities and never installs ACTIVE.
            // A template containing only entities has zero block changes as well.
            edit.visit(world, template, layout, settings);
            return StructureActions.PlaceStatus.SURVEYED;
        }
        try {
            if (layout.origins.size() > 1) {
                edit.selected = new BitSet();
                edit.visit(world, template, layout, settings.copy().setIgnoreEntities(true));
                edit.replay = true;
                edit.entry = 0;
            }
            ACTIVE.set(edit);
            if (!edit.visit(world, template, layout, settings)) {
                return StructureActions.PlaceStatus.UNREADABLE;
            }
        } catch (UndoLimitReached limit) {
            return StructureActions.PlaceStatus.UNDO_LIMIT;
        } finally {
            ACTIVE.remove();
            edit.selected = null;
        }
        if (edit.overflow) {
            LAST.remove(player.getUUID());
            return StructureActions.PlaceStatus.PLACED_NO_UNDO;
        }
        if (edit.before.isEmpty() && edit.spawned.isEmpty()) return StructureActions.PlaceStatus.UNCHANGED;
        for (BlockSnapshot block : edit.before) {
            edit.after.add(BlockSnapshot.create(edit.dimension, world, block.getPos()));
        }
        LAST.computeIfAbsent(player.getUUID(), uuid -> new UndoHistory<>(item -> item.before.size()))
                .push(edit, BuildCaptureConfig.CAPTURE_UNDO_MAX_EDITS.get(), edit.limit);
        return StructureActions.PlaceStatus.PLACED;
    }

    private boolean visit(ServerWorld world, Template template, PlacementLayout layout, PlacementSettings settings) {
        BlockPos size = template.getSize();
        for (BlockPos corner : layout.origins) {
            BlockPos pos = request.transform.origin(corner, size.getX(), size.getZ());
            if (!template.placeInWorld(world, pos, pos, settings, world.random, 2)) return false;
        }
        return true;
    }

    @Override
    @Nullable
    public Template.BlockInfo process(IWorldReader reader, BlockPos origin, BlockPos pivot,
                                      Template.BlockInfo raw, Template.BlockInfo block,
                                      PlacementSettings settings, @Nullable Template template) {
        // Do not expand the edit if a neighboring tile changed a previously skipped cell.
        int index = entry++;
        if (replay && !selected.get(index)) return null;
        if (block.state.getBlock() == Blocks.STRUCTURE_VOID
                || (request.mode != PlacementMode.INCLUDE_AIR && block.state.isAir())) {
            return null;
        }
        ServerWorld world = (ServerWorld) reader;
        if (report != null && !world.hasChunkAt(block.pos)) {
            report.unknown++;
            return null;
        }
        BlockState current = world.getBlockState(block.pos);
        if (current.hasTileEntity() && !request.replaceContainers) {
            if (report != null) report.protect(block.pos);
            return null;
        }
        if (request.mode == PlacementMode.AIR_ONLY && !current.isAir()) {
            if (report != null) report.skipped++;
            return null;
        }
        if (!request.changes.isEmpty() && block.nbt == null) {
            BlockState replacement = MaterialPalette.apply(block.state, request.changes);
            if (replacement != block.state) block = new Template.BlockInfo(block.pos, replacement, null);
        }
        if (block.nbt == null && current == block.state.mirror(settings.getMirror()).rotate(settings.getRotation())) {
            return null;
        }
        if (report != null) {
            if (current.isAir()) report.added++;
            else report.replace(block.pos);
            return null;
        }
        if (!replay && !overflow) {
            if (before.size() >= limit) {
                if (!request.allowOverflow) throw new UndoLimitReached();
                overflow = true;
                before.clear();
            } else {
                before.add(BlockSnapshot.create(dimension, world, block.pos));
            }
        }
        if (selected != null && !replay) {
            selected.set(index);
            return null;
        }
        // Vanilla clears the old inventory before replacing it only for entries
        // carrying NBT. Otherwise the contents drop and undo duplicates them.
        if (block.nbt == null && !block.state.hasTileEntity() && world.getBlockEntity(block.pos) != null) {
            return new Template.BlockInfo(block.pos, block.state, new CompoundNBT());
        }
        return block;
    }

    @Override
    public Template.EntityInfo processEntity(IWorldReader world, BlockPos seed, Template.EntityInfo raw,
                                              Template.EntityInfo entity, PlacementSettings settings,
                                              Template template) {
        // The template loader replaces UUIDs. Mark only these entities, never
        // unrelated mobs that happen to enter the area during placement.
        CompoundNBT nbt = entity.nbt.copy();
        CompoundNBT data = nbt.getCompound("ForgeData");
        data.putBoolean(spawnTag, true);
        nbt.put("ForgeData", data);
        return new Template.EntityInfo(entity.pos, entity.blockPos, nbt);
    }

    @SubscribeEvent
    public static void onSpawn(EntityJoinWorldEvent event) {
        PlacementUndo edit = ACTIVE.get();
        if (edit != null && event.getEntity().getPersistentData().contains(edit.spawnTag)) {
            event.getEntity().getPersistentData().remove(edit.spawnTag);
            edit.spawned.add(event.getEntity().getUUID());
        }
    }

    public static boolean available(ServerPlayerEntity player) {
        return depth(player) > 0;
    }

    public static int depth(ServerPlayerEntity player) {
        UndoHistory<PlacementUndo> history = LAST.get(player.getUUID());
        return history == null ? 0 : history.size();
    }

    public static int clear(ServerPlayerEntity player) {
        int count = depth(player);
        LAST.remove(player.getUUID());
        return count;
    }

    public static Status undo(ServerPlayerEntity player) {
        UndoHistory<PlacementUndo> history = LAST.get(player.getUUID());
        PlacementUndo edit = history == null ? null : history.peek();
        if (edit == null) {
            return Status.NOTHING;
        }
        ServerWorld world = player.getLevel();
        if (!edit.dimension.equals(world.dimension())) {
            return Status.DIMENSION;
        }
        for (BlockSnapshot expected : edit.after) {
            if (!world.hasChunkAt(expected.getPos())) return Status.UNLOADED;
            if (!expected.equals(BlockSnapshot.create(edit.dimension, world, expected.getPos()))) {
                return Status.CONFLICT;
            }
        }
        for (UUID uuid : edit.spawned) {
            Entity entity = world.getEntity(uuid);
            if (entity != null) {
                entity.remove();
            }
        }
        // Place the entire old shape before reloading block entities. Suppress
        // shape updates while adjacent halves of a door/bed are still missing.
        for (BlockSnapshot old : edit.before) {
            IClearable.tryClear(world.getBlockEntity(old.getPos()));
            world.setBlock(old.getPos(), old.getReplacedBlock(), 2 | 16);
        }
        for (BlockSnapshot old : edit.before) {
            if (old.getNbt() != null) {
                old.restore(true, false);
            }
        }
        history.pop();
        if (history.size() == 0) LAST.remove(player.getUUID());
        return Status.RESTORED;
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getPlayer() instanceof ServerPlayerEntity) {
            LAST.remove(event.getPlayer().getUUID());
        }
    }

    @SubscribeEvent
    public static void stop(FMLServerStoppedEvent event) {
        LAST.clear();
    }
}
