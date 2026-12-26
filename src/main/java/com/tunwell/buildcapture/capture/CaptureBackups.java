package com.tunwell.buildcapture.capture;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.core.BackupRetention;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.FolderName;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Copies of captured structures taken before they are overwritten. Backups live
 * under {@code <world>/buildcapture_backups/<kind>/<namespace>/<path>/} and the
 * newest {@link #KEEP} copies per structure are kept. The kind separates the
 * world datapack copy from the shared library copy of the same structure.
 */
public final class CaptureBackups {
    public static final int KEEP = 20;
    private static final Pattern VERSION = Pattern.compile("[0-9]{8}-[0-9]{6}-[0-9]{3}");
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private CaptureBackups() {
    }

    @Nullable
    public static Path backup(MinecraftServer server, ResourceLocation id, Path file) {
        return backup(server, id, file, "world");
    }

    @Nullable
    public static Path backup(MinecraftServer server, ResourceLocation id, Path file,
                              String kind) {
        if (!Files.exists(file)) {
            return null;
        }
        Path dir = backupDir(server, id, kind);
        try {
            Files.createDirectories(dir);
            LocalDateTime now = LocalDateTime.now();
            Path target = dir.resolve(now.format(STAMP) + ".nbt");
            while (Files.exists(target)) {
                now = now.plusNanos(1_000_000);
                target = dir.resolve(now.format(STAMP) + ".nbt");
            }
            Files.copy(file, target);
            prune(dir);
            return target;
        } catch (IOException exception) {
            BuildCapture.LOGGER.warn("Failed to back up {} to {}", file, dir, exception);
            return null;
        }
    }

    /** Stable tokens, newest first; a later save must never shift a selection. */
    public static List<String> versions(MinecraftServer server, ResourceLocation id, boolean library) {
        if (!CaptureExporter.isSafeId(id)) {
            return Collections.emptyList();
        }
        Path dir = backupDir(server, id, library ? "library" : "world");
        if (!Files.isDirectory(dir)) {
            return Collections.emptyList();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(Files::isRegularFile).map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".nbt"))
                    .map(name -> name.substring(0, name.length() - 4))
                    .filter(name -> VERSION.matcher(name).matches())
                    .sorted(Comparator.reverseOrder()).limit(KEEP)
                    .map(name -> (library ? "l" : "w") + name).collect(Collectors.toList());
        } catch (IOException exception) {
            BuildCapture.LOGGER.warn("Failed to list backups of {}", id, exception);
            return Collections.emptyList();
        }
    }

    @Nullable
    static Path version(MinecraftServer server, ResourceLocation id, String token) {
        boolean library = token.startsWith("l");
        if (!versions(server, id, library).contains(token)) {
            return null;
        }
        return backupDir(server, id, library ? "library" : "world").resolve(token.substring(1) + ".nbt");
    }

    /** Keep both current copies until both operations have succeeded. A null
     * backup means the corresponding file should no longer exist. */
    static boolean replacePair(Path file, @Nullable Path backup,
                               @Nullable Path libraryFile, @Nullable Path libraryBackup) {
        try (UndoFile world = new UndoFile(file);
             UndoFile library = new UndoFile(libraryFile)) {
            world.apply(backup);
            if (!file.equals(libraryFile)) {
                library.apply(libraryBackup);
            }
            world.committed = library.committed = true;
            return true;
        } catch (IOException exception) {
            BuildCapture.LOGGER.warn("Failed to update capture files for {}", file, exception);
            return false;
        }
    }

    private static final class UndoFile implements AutoCloseable {
        @Nullable private final Path file;
        private Path original;
        private boolean restored;
        private boolean committed;

        UndoFile(@Nullable Path file) {
            this.file = file;
        }

        void apply(@Nullable Path backup) throws IOException {
            if (file == null) {
                return;
            }
            if (Files.exists(file)) {
                Path temp = Files.createTempFile(file.getParent(), "undo-", ".tmp");
                try {
                    original = Files.move(file, temp, StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    if (original == null) {
                        delete(temp);
                    }
                }
            }
            if (backup != null) {
                Files.createDirectories(file.getParent());
                Path temp = Files.createTempFile(file.getParent(), "restore-", ".tmp");
                try {
                    Files.copy(backup, temp, StandardCopyOption.REPLACE_EXISTING);
                    Files.move(temp, file);
                    restored = true;
                } finally {
                    if (!restored) {
                        delete(temp);
                    }
                }
            }
        }

        @Override
        public void close() throws IOException {
            if (committed) {
                if (original != null) {
                    delete(original);
                }
            } else if (original != null) {
                Files.move(original, file, StandardCopyOption.REPLACE_EXISTING);
            } else if (restored) {
                Files.delete(file);
            }
        }
    }

    public static boolean delete(Path file) {
        try {
            return Files.deleteIfExists(file);
        } catch (IOException exception) {
            BuildCapture.LOGGER.warn("Failed to delete {}", file, exception);
            return false;
        }
    }

    private static Path backupDir(MinecraftServer server, ResourceLocation id, String kind) {
        return server.getWorldPath(FolderName.ROOT)
                .resolve("buildcapture_backups")
                .resolve(kind)
                .resolve(id.getNamespace())
                .resolve(id.getPath());
    }

    private static void prune(Path dir) {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".nbt"))
                    .forEach(files::add);
        } catch (IOException exception) {
            return;
        }
        for (Path stale : BackupRetention.stale(files, KEEP)) {
            try {
                Files.deleteIfExists(stale);
            } catch (IOException ignored) {
                // A leftover backup is harmless; try again next time.
            }
        }
    }
}
