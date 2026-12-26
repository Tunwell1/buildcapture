package com.tunwell.buildcapture.core;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FaceAnchorTest {
    @Test
    void allSixFacesMeetTheTargetWithoutOverlappingIt() {
        int[] size = {9, 4, 6};
        for (int axis = 0; axis < 3; axis++) {
            for (int sign : new int[]{-1, 1}) {
                for (FaceAnchor point : FaceAnchor.values()) {
                    int[] offset = point.offset(size, axis, sign);
                    for (int i = 0; i < 3; i++) assertTrue(offset[i] >= 0 && offset[i] < size[i]);
                    int min = sign - offset[axis];
                    int max = min + size[axis] - 1;
                    if (sign < 0) assertEquals(-1, max);
                    else assertEquals(1, min);
                }
            }
        }
    }

    @Test
    void centerOfFloorWallAndCeilingUsesTheLowerMiddleBlock() {
        int[] size = {8, 5, 4};
        assertArrayEquals(new int[]{3, 0, 1}, FaceAnchor.CENTER.offset(size, 1, 1));
        assertArrayEquals(new int[]{3, 4, 1}, FaceAnchor.CENTER.offset(size, 1, -1));
        assertArrayEquals(new int[]{7, 2, 1}, FaceAnchor.CENTER.offset(size, 0, -1));
        assertArrayEquals(new int[]{3, 2, 0}, FaceAnchor.CENTER.offset(size, 2, 1));
    }

    @Test
    void cyclesOnlyThroughDistinctCellsEvenOnPostsAndThinWalls() {
        for (int[] size : new int[][]{{1, 8, 1}, {1, 8, 2}, {1, 8, 7}, {2, 8, 2}, {3, 8, 6}}) {
            Set<String> cells = new HashSet<>();
            FaceAnchor point = FaceAnchor.CENTER;
            do {
                assertTrue(cells.add(Arrays.toString(point.offset(size, 1, 1))));
                point = point.next(size, 1, 1);
            } while (point != FaceAnchor.CENTER);
            assertEquals(Math.min(5, Math.min(size[0], 3) * Math.min(size[2], 3)), cells.size());
        }
    }
}
