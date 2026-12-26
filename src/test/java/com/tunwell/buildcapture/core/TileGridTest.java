package com.tunwell.buildcapture.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TileGridTest {
    @Test
    void gridCoversEachCellOnceOnEitherSideOfEachPlane() {
        int[] size = {2, 3, 5};
        for (int normal = 0; normal < 3; normal++) {
            for (int u : new int[]{-2, 2}) for (int v : new int[]{-1, 1}) {
                TileGrid grid = TileGrid.SINGLE.extend((normal + 1) % 3, u).extend((normal + 2) % 3, v);
                assertEquals(6, grid.copies);
                Set<String> cells = new HashSet<>();
                for (int i = 0; i < grid.copies; i++) {
                    int x = grid.offset(i, 0, size[0]);
                    int y = grid.offset(i, 1, size[1]);
                    int z = grid.offset(i, 2, size[2]);
                    if (i == 0) assertArrayEquals(new int[3], new int[]{x, y, z});
                    assertEquals(0, grid.offset(i, normal, size[normal]));
                    for (int a = x; a < x + 2; a++) for (int b = y; b < y + 3; b++) for (int c = z; c < z + 5; c++)
                        assertTrue(cells.add(a + ":" + b + ":" + c));
                }
                assertEquals(180, cells.size());
                for (int a = 0; a < 3; a++) assertEquals(grid.steps(a) * size[a], grid.offset(5, a, size[a]));
            }
        }
    }

    @Test
    void shorteningThroughTheFirstCopyChangesDirectionAndFreesAnAxis() {
        TileGrid row = TileGrid.create(-1, 0, 3);
        assertNull(row.extend(1, 1));
        row = row.extend(0, 1);
        assertEquals(4, row.copies);
        assertEquals(8, row.extend(1, -1).copies);
        assertEquals(5, row.extend(0, 1).offset(1, 0, 5));
        assertSame(TileGrid.SINGLE, row.extend(2, -3));
    }

    @Test
    void refusesVolumesOversizedArraysAndInvalidWireCounts() {
        assertNull(TileGrid.create(1, 1, -1));
        assertNull(TileGrid.create(-64, 0, 0));
        assertNull(TileGrid.create(0, 8, -7));
        assertNull(TileGrid.create(Integer.MIN_VALUE, 0, Integer.MAX_VALUE));
        assertEquals(64, TileGrid.create(-63, 0, 0).copies);
        TileGrid grid = TileGrid.create(7, 0, -7);
        assertTrue(grid.fits(new int[]{16, 16, 16}));
        assertFalse(grid.fits(new int[]{16, 16, 17}));
        assertFalse(grid.fits(new int[]{65536, 65536, 65536}));
        assertFalse(grid.fits(new int[]{0, 4, 4}));
        assertTrue(TileGrid.SINGLE.fits(new int[]{128, 64, 128}));
    }
}
