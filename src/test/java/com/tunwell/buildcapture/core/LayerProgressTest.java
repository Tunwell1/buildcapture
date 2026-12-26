package com.tunwell.buildcapture.core;

import org.junit.jupiter.api.Test;

import static com.tunwell.buildcapture.core.LayerProgress.State.*;
import static org.junit.jupiter.api.Assertions.*;

class LayerProgressTest {
    @Test
    void resumesManualLayersButRecomputesAutoFromTheWorld() {
        LayerProgress p = new LayerProgress(5, new int[]{1, 3});
        p.restoreLayer(3);
        p.update(0, MISSING);
        assertEquals(3, p.current());
        for (int layer : new int[]{-1, 2, 5}) {
            p.restoreLayer(layer);
            assertTrue(p.automatic());
            assertEquals(1, p.current());
        }
    }

    @Test
    void followsRepairsAndReturnsWhenEarlierWorkIsBroken() {
        LayerProgress p = new LayerProgress(5, new int[]{4, 1, 1});
        p.update(0, MISSING);
        p.update(1, WRONG);
        p.update(2, MATCH);
        assertEquals(1, p.current());
        p.update(1, TURN);
        assertEquals(0, p.total(WRONG));
        assertEquals(1, p.current());
        p.update(1, MATCH);
        assertEquals(4, p.current());
        p.update(0, MATCH);
        assertTrue(p.complete());
        assertEquals(-1, p.current());
        p.update(2, MISSING);
        assertFalse(p.complete());
        assertEquals(1, p.current());
    }

    @Test
    void hiddenChunksDoNotBlockVisibleWorkOrCountAsFinished() {
        LayerProgress p = new LayerProgress(4, new int[]{0, 3});
        p.update(1, MISSING);
        assertEquals(3, p.current());
        p.update(1, MATCH);
        assertEquals(0, p.current());
        assertFalse(p.complete());
        p.update(0, MATCH);
        assertTrue(p.complete());
    }

    @Test
    void manualLayerStaysPinnedUntilAutoResumes() {
        LayerProgress p = new LayerProgress(7, new int[]{1, 5, 3});
        p.update(0, MISSING);
        p.update(1, MISSING);
        p.update(2, MISSING);
        p.step(1);
        assertEquals(3, p.current());
        p.update(2, MATCH);
        assertEquals(3, p.current());
        p.step(1);
        p.step(1);
        assertEquals(5, p.current());
        p.step(-1);
        assertEquals(3, p.current());
        p.step(0);
        assertEquals(1, p.current());
    }
}
