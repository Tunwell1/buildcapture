package com.tunwell.buildcapture.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class PathSecurityTest {
    @TempDir Path temp;

    @Test void rejectsWindowsJunctionsOutsideTheConfiguredRoot() throws Exception {
        Assumptions.assumeTrue(System.getProperty("os.name").startsWith("Windows"), "Windows junction test");
        Path root = Files.createDirectory(temp.resolve("root"));
        Path outside = Files.createDirectory(temp.resolve("outside"));
        Path junction = root.resolve("junction");
        Process process = new ProcessBuilder("cmd", "/c", "mklink", "/J", junction.toString(), outside.toString())
                .redirectErrorStream(true).start();
        Assumptions.assumeTrue(process.waitFor() == 0, "Junction creation unavailable");
        try {
            assertNull(PathSecurity.inside(root, junction.resolve("new.nbt")));
            assertNotNull(PathSecurity.inside(root, root.resolve("ordinary/new.nbt")));
        } finally {
            Files.deleteIfExists(junction);
        }
    }

    @Test void rejectsLinkedChildrenEvenWhenTheDestinationDoesNotExist() throws Exception {
        Path root = Files.createDirectory(temp.resolve("root"));
        Path outside = Files.createDirectory(temp.resolve("outside"));
        try {
            Files.createSymbolicLink(root.resolve("linked"), outside);
        } catch (java.io.IOException | UnsupportedOperationException exception) {
            Assumptions.assumeTrue(false, "Symlink creation unavailable on this system");
        }
        assertNull(PathSecurity.inside(root, root.resolve("linked/new.nbt")));
        assertNotNull(PathSecurity.inside(root, root.resolve("ordinary/new.nbt")));
    }
    @Test
    void acceptsAFileUnderARelativeRootWithDotElements() {
        // A dev server started with --gameDir . produces a root like .\run\world.
        Path root = Paths.get(".").resolve("run").resolve("world").resolve("datapacks");
        Path file = root.resolve("data").resolve("buildcapture")
                .resolve("structures").resolve("test.nbt");
        Path resolved = PathSecurity.inside(root, file);
        assertNotNull(resolved);
        assertEquals(file.toAbsolutePath().normalize(), resolved);
    }

    @Test
    void rejectsEscapesAfterNormalization() {
        Path root = Paths.get(".").resolve("run").resolve("world").resolve("datapacks");
        assertNull(PathSecurity.inside(root, root.resolve("..").resolve("..").resolve("evil.nbt")));
        assertNull(PathSecurity.inside(root, root.resolve("data").resolve("..").resolve("..")
                .resolve("..").resolve("evil.nbt")));
    }

    @Test
    void worksWithAbsoluteRoots() {
        Path root = Paths.get("build").toAbsolutePath().normalize();
        assertNotNull(PathSecurity.inside(root, root.resolve("test.nbt")));
        assertNull(PathSecurity.inside(root, root.resolve("..").resolve("test.nbt")));
    }
}
