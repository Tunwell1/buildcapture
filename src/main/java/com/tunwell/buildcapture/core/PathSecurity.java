package com.tunwell.buildcapture.core;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

import javax.annotation.Nullable;

/**
 * Confines a resolved file to a root directory. Both sides are made absolute and
 * normalized first: a relative root (a dev server started with {@code --gameDir .})
 * still contains a {@code .} element, and normalizing only the file made a
 * legitimate path look like it escaped.
 */
public final class PathSecurity {
    private PathSecurity() {
    }

    /** The normalized absolute file, or {@code null} when it leaves the root. */
    @Nullable
    public static Path inside(Path root, Path file) {
        Path normalizedRoot = root.toAbsolutePath().normalize();
        Path normalizedFile = file.toAbsolutePath().normalize();
        if (!normalizedFile.startsWith(normalizedRoot)) return null;
        // A configured root may itself be a link, but children must not redirect
        // a server-side file operation outside that root.
        for (Path path = normalizedFile; !path.equals(normalizedRoot); path = path.getParent()) {
            if (Files.isSymbolicLink(path)) return null;
        }
        // Windows directory junctions are not always reported as symbolic links.
        // Check the real location of the nearest existing child as well.
        if (Files.exists(normalizedRoot)) {
            Path existing = normalizedFile;
            while (!Files.exists(existing) && !existing.equals(normalizedRoot)) existing = existing.getParent();
            try {
                if (!existing.toRealPath().startsWith(normalizedRoot.toRealPath())) return null;
            } catch (IOException exception) {
                return null;
            }
        }
        return normalizedFile;
    }
}
