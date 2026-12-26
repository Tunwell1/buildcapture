package com.tunwell.buildcapture.capture;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.template.TemplateExport;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reverts the last file operation of one player: restores a previous world or
 * library copy from its backup, or deletes a file that the operation created.
 * Shared by {@code /capture undo} and the browser button so the two cannot
 * drift apart.
 */
public final class CaptureUndo {
    public enum Status {
        NOTHING,
        RESTORED,
        REMOVED,
        CONFLICT,
        FAILED
    }

    public static final class Result {
        private final Status status;
        @Nullable
        private final String id;

        private Result(Status status, @Nullable String id) {
            this.status = status;
            this.id = id;
        }

        public Status status() {
            return status;
        }

        /** The capture id, or the raw stored text when it no longer parses. */
        @Nullable
        public String id() {
            return id;
        }
    }

    private CaptureUndo() {
    }

    public static Result undo(ServerPlayerEntity player) {
        CaptureSelection.Last last = CaptureSelection.last(player);
        if (last == null) {
            return new Result(Status.NOTHING, null);
        }

        MinecraftServer server = player.getServer();
        ResourceLocation id = ResourceLocation.tryParse(last.id());
        if (server == null || id == null) {
            CaptureSelection.forget(player);
            return new Result(Status.FAILED, last.id());
        }

        // Verify the complete pair before touching either file. In particular,
        // a pruned backup is not the same thing as a first-time save.
        if (!last.file().equals(CaptureExporter.datapackPath(server, id))
                || (last.libraryFile() != null && !last.libraryFile().equals(StructureLibrary.path(id)))
                || !last.unchanged()) {
            return new Result(Status.CONFLICT, last.id());
        }
        if (!CaptureBackups.replacePair(last.file(), last.backup(), last.libraryFile(), last.libraryBackup())) {
            return new Result(Status.FAILED, last.id());
        }

        TemplateExport.forget(server, id);
        if (last.backup() != null) {
            restoreCache(server, id, last.file());
        }
        CaptureSelection.forget(player);
        boolean restored = last.backup() != null || last.libraryBackup() != null;
        return new Result(restored ? Status.RESTORED : Status.REMOVED, id.toString());
    }

    private static void restoreCache(MinecraftServer server, ResourceLocation id, Path backup) {
        try (InputStream input = Files.newInputStream(backup)) {
            CompoundNBT nbt = CompressedStreamTools.readCompressed(input);
            TemplateExport.updateCache(server, id, nbt);
        } catch (Exception exception) {
            BuildCapture.LOGGER.warn("Failed to refresh the cached template {}", id, exception);
        }
    }
}
