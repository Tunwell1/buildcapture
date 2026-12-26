package com.tunwell.buildcapture.core;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class IsometricImageTest {
    @Test
    void frontVoxelHidesRearVoxelEvenIfRearComesLastInTheTemplate() {
        IsometricImage image = new IsometricImage(2, 2, 2);
        image.block(1, 1, 1, 0x008800);
        int[] front = image.pixels().clone();
        image.block(0, 0, 0, 0x880000);
        assertArrayEquals(front, image.pixels());
        assertEquals(0, front[0]);
        assertTrue(Arrays.stream(front).filter(c -> c != 0).distinct().count() >= 3);
    }

    @Test
    void bothEndsOfAnElongatedBuildFitInTheCard() {
        IsometricImage image = new IsometricImage(40, 2, 1);
        image.block(0, 0, 0, 0x990000);
        image.block(39, 1, 0, 0x000099);
        assertTrue(Arrays.stream(image.pixels()).anyMatch(c -> (c & 0xFF0000) != 0));
        assertTrue(Arrays.stream(image.pixels()).anyMatch(c -> (c & 255) != 0));
    }
}
