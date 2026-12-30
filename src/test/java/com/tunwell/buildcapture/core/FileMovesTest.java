package com.tunwell.buildcapture.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FileMovesTest {
    @TempDir Path root;

    private Path file(String name, int value) throws IOException {
        return Files.write(root.resolve(name), new byte[]{(byte) value, 0, -1, 42});
    }

    @Test void movesDifferentCopiesByteForByteIntoNewFolders() throws Exception {
        Path a = file("world.nbt", 1), b = file("library.nbt", 2);
        Path x = root.resolve("world/castle/tower.nbt"), y = root.resolve("library/castle/tower.nbt");
        Map<Path, Path> moves = new LinkedHashMap<>();
        moves.put(a, x); moves.put(b, y);
        FileMoves.moveAll(moves);
        assertFalse(Files.exists(a)); assertFalse(Files.exists(b));
        assertArrayEquals(new byte[]{1, 0, -1, 42}, Files.readAllBytes(x));
        assertArrayEquals(new byte[]{2, 0, -1, 42}, Files.readAllBytes(y));
    }

    @Test void preflightsEveryDestinationBeforeMovingAnything() throws Exception {
        Path a = file("a.nbt", 1), b = file("b.nbt", 2), occupied = file("occupied.nbt", 3);
        Map<Path, Path> moves = new LinkedHashMap<>();
        moves.put(a, root.resolve("new.nbt")); moves.put(b, occupied);
        assertThrows(IOException.class, () -> FileMoves.moveAll(moves));
        assertTrue(Files.exists(a)); assertTrue(Files.exists(b));
        assertEquals(3, Files.readAllBytes(occupied)[0]);
        assertFalse(Files.exists(root.resolve("new.nbt")));
    }

    @Test void rollsBackFirstMoveWhenSecondParentCannotBeCreated() throws Exception {
        Path a = file("a.nbt", 1), b = file("b.nbt", 2), blocker = file("blocker", 3);
        Map<Path, Path> moves = new LinkedHashMap<>();
        Path x = root.resolve("new/a.nbt");
        moves.put(a, x); moves.put(b, blocker.resolve("b.nbt"));
        assertThrows(IOException.class, () -> FileMoves.moveAll(moves));
        assertEquals(1, Files.readAllBytes(a)[0]); assertEquals(2, Files.readAllBytes(b)[0]);
        assertFalse(Files.exists(x));
    }

    @Test void refusesMissingSourcesAndDuplicateTargets() throws Exception {
        Path a = file("a.nbt", 1), b = file("b.nbt", 2), x = root.resolve("new.nbt");
        Map<Path, Path> moves = new LinkedHashMap<>();
        moves.put(a, x); moves.put(b, x);
        assertThrows(IOException.class, () -> FileMoves.moveAll(moves));
        moves.clear(); moves.put(root.resolve("missing.nbt"), x);
        assertThrows(IOException.class, () -> FileMoves.moveAll(moves));
        assertTrue(Files.exists(a)); assertTrue(Files.exists(b));
    }

    @Test void refusesSourcesThatAreAlsoDestinations() throws Exception {
        Path a = file("a.nbt", 1), b = file("b.nbt", 2);
        Map<Path, Path> moves = new LinkedHashMap<>();
        moves.put(a, b); moves.put(b, root.resolve("new.nbt"));
        assertThrows(IOException.class, () -> FileMoves.moveAll(moves));
        assertEquals(1, Files.readAllBytes(a)[0]); assertEquals(2, Files.readAllBytes(b)[0]);
    }
}
