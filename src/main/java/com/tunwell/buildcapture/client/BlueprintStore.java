package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.core.PreviewPacking;
import com.tunwell.buildcapture.template.TemplateExport;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.storage.FolderName;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** One local, immutable build design per player and dimension. Never cache world progress. */
final class BlueprintStore {
    private BlueprintStore() { }

    @Nullable
    static Path file(Minecraft mc) {
        Path root;
        String key = mc.player.getUUID() + "/" + mc.level.dimension().location();
        if (mc.getSingleplayerServer() != null) {
            root = mc.getSingleplayerServer().getWorldPath(FolderName.ROOT);
        } else if (mc.getCurrentServer() != null) {
            root = mc.gameDirectory.toPath();
            key += "/" + mc.getCurrentServer().ip;
        } else {
            return null;
        }
        return root.resolve("buildcapture_blueprints")
                .resolve(UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)) + ".nbt");
    }

    static void save(Path file, LiveBlueprint plan) {
        GhostStructure ghost = plan.source;
        CompoundNBT tag = new CompoundNBT();
        tag.putInt("version", 1);
        tag.putString("id", ghost.id());
        tag.putLong("origin", plan.origin.asLong());
        tag.putInt("layer", plan.progress.automatic() ? -1 : plan.progress.current());
        tag.putIntArray("size", new int[]{ghost.sizeX(), ghost.sizeY(), ghost.sizeZ()});
        ListNBT palette = new ListNBT();
        for (BlockState state : ghost.palette()) {
            palette.add(NBTUtil.writeBlockState(state));
        }
        tag.put("palette", palette);
        tag.putIntArray("positions", ghost.positions());
        tag.putIntArray("indexes", ghost.indexes());
        if (!TemplateExport.writeNbt(file, tag)) {
            notifyFailure();
        }
    }

    @Nullable
    static LiveBlueprint load(Path file, Minecraft mc) {
        if (!Files.isRegularFile(file)) return null;
        try (InputStream stream = Files.newInputStream(file)) {
            CompoundNBT tag = CompressedStreamTools.readCompressed(stream);
            int[] size = tag.getIntArray("size");
            int[] positions = tag.getIntArray("positions");
            int[] indexes = tag.getIntArray("indexes");
            ListNBT states = tag.getList("palette", 10);
            BlockPos origin = BlockPos.of(tag.getLong("origin"));
            if (tag.getInt("version") != 1 || !tag.contains("origin", 4) || tag.getString("id").isEmpty()
                    || size.length != 3 || positions.length == 0 || positions.length > 150_000
                    || positions.length != indexes.length || states.isEmpty() || states.size() > 2048) {
                throw new IOException("Invalid blueprint header");
            }
            for (int axis : size) {
                if (axis < 1 || axis > PreviewPacking.MAX_AXIS) throw new IOException("Invalid dimensions");
            }
            if (origin.getY() < 0 || origin.getY() + size[1] > mc.level.dimensionType().logicalHeight()) {
                throw new IOException("Blueprint outside build height");
            }
            BlockState[] palette = new BlockState[states.size()];
            for (int i = 0; i < palette.length; i++) palette[i] = NBTUtil.readBlockState(states.getCompound(i));
            for (int i = 0; i < positions.length; i++) {
                int pos = positions[i];
                if (indexes[i] < 0 || indexes[i] >= palette.length || palette[indexes[i]].isAir()
                        || PreviewPacking.x(pos) >= size[0] || PreviewPacking.y(pos) >= size[1]
                        || PreviewPacking.z(pos) >= size[2]) throw new IOException("Invalid or missing block");
            }
            GhostStructure ghost = new GhostStructure(tag.getString("id"), size[0], size[1], size[2],
                    positions.length, palette, positions, indexes);
            LiveBlueprint plan = new LiveBlueprint(mc.level, ghost, origin);
            plan.progress.restoreLayer(tag.getInt("layer"));
            return plan;
        } catch (IOException | RuntimeException ex) {
            BuildCapture.LOGGER.warn("Could not load blueprint {}", file, ex);
            mc.player.displayClientMessage(new TranslationTextComponent("buildcapture.plan.load_failed"), false);
            return null;
        }
    }

    static void remove(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            BuildCapture.LOGGER.warn("Could not remove blueprint {}", file, ex);
            notifyFailure();
        }
    }

    private static void notifyFailure() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(new TranslationTextComponent(
                "buildcapture.plan.save_failed"), false);
    }
}
