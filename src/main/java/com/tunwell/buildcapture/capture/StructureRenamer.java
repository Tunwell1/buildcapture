package com.tunwell.buildcapture.capture;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.core.FileMoves;
import com.tunwell.buildcapture.template.TemplateExport;
import net.minecraft.server.MinecraftServer;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Renames the current world's and library's copies without re-encoding NBT. */
public final class StructureRenamer {
    public enum Status { RENAMED, INVALID, NOT_FOUND, EXISTS, BACKUP_FAILED, FAILED }

    private StructureRenamer() { }

    public static Status rename(MinecraftServer server, @Nullable ResourceLocation from,
                                 @Nullable ResourceLocation to) {
        if (from == null || to == null || from.equals(to) || from.toString().length() > 256
                || to.toString().length() > 256 || !CaptureExporter.isSafeId(from)
                || !CaptureExporter.isSafeId(to)) return Status.INVALID;
        Path world = CaptureExporter.datapackPath(server, from);
        Path newWorld = CaptureExporter.datapackPath(server, to);
        Path library = StructureLibrary.path(from), newLibrary = StructureLibrary.path(to);
        if (world == null || newWorld == null
                || (StructureLibrary.root() != null && (library == null || newLibrary == null))) return Status.INVALID;
        if (exists(newWorld) || exists(newLibrary)) return Status.EXISTS;
        Map<Path, Path> moves = new LinkedHashMap<>();
        if (exists(world)) moves.put(world, newWorld);
        if (exists(library)) moves.put(library, newLibrary);
        if (moves.isEmpty()) return Status.NOT_FOUND;
        for (Path source : moves.keySet()) {
            if (!Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) return Status.INVALID;
            if (CaptureBackups.backup(server, from, source, source.equals(world) ? "world" : "library") == null)
                return Status.BACKUP_FAILED;
        }
        try {
            FileMoves.moveAll(moves);
        } catch (IOException exception) {
            BuildCapture.LOGGER.warn("Could not rename {} to {}; backups remain under the old name", from, to, exception);
            return Status.FAILED;
        }
        TemplateExport.forget(server, from);
        TemplateExport.forget(server, to);
        // A freshly created capture datapack may not be enabled yet. Seed the
        // new name just as save does, preserving world-over-library precedence.
        if (Files.isRegularFile(newWorld)) {
            try (InputStream input = Files.newInputStream(newWorld)) {
                TemplateExport.updateCache(server, to, CompressedStreamTools.readCompressed(input));
            } catch (IOException exception) {
                BuildCapture.LOGGER.warn("Renamed unreadable structure {} without changing its bytes", to, exception);
            }
        }
        return Status.RENAMED;
    }

    private static boolean exists(@Nullable Path file) {
        return file != null && Files.exists(file, LinkOption.NOFOLLOW_LINKS);
    }
}
