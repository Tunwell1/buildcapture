package com.tunwell.buildcapture.core;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import static com.tunwell.buildcapture.core.MaterialCounts.ALL;
import static org.junit.jupiter.api.Assertions.*;

class MaterialCountsTest {
    @Test
    void partialRepairsAndUnloadedCellsChangeOnlyOutstandingMaterials() {
        MaterialCounts<String> counts = new MaterialCounts<>(3);
        counts.record(0, "slab", 2);
        counts.record(2, "slab", 2);
        counts.update(0, "slab", 0, 1);
        counts.update(2, "slab", 0, 2);
        assertEquals(3, counts.quantities(ALL, false).get("slab"));
        counts.update(2, "slab", 2, 0);
        assertTrue(counts.quantities(2, false).isEmpty());
        assertEquals(counts.quantities(0, false), counts.quantities(ALL, false));
        counts.update(0, "slab", 1, 0);
        assertTrue(counts.quantities(ALL, false).isEmpty());
        assertEquals(4, counts.quantities(ALL, true).get("slab"));
        assertEquals(2, counts.quantities(2, true).get("slab"));
        assertTrue(counts.quantities(1, true).isEmpty());
    }

    @Test
    void subtractsInventoryOnceAcrossLayersAndDoesNotSpendItOnAnotherItem() {
        MaterialCounts<String> counts = new MaterialCounts<>(2);
        counts.record(0, "wood", 50);
        counts.record(1, "wood", 30);
        counts.record(1, "stone", 90);
        Map<String, Integer> carried = new HashMap<>();
        carried.put("wood", 64);
        carried.put("stone", 128);
        PackingList<String> all = new PackingList<>(counts.quantities(ALL, true), carried, k -> 64,
                Comparator.naturalOrder(), true);
        assertEquals(170, all.needed);
        assertEquals(16, all.missing);
        assertEquals(1, all.rows.size());
        assertEquals("wood", all.rows.get(0).material);
        assertEquals(0, new PackingList<>(counts.quantities(1, true), carried, k -> 64,
                Comparator.naturalOrder(), false).missing);
    }

    @Test
    void roundsEachItemIndependentlyAndKeepsUnmappedBlocksOutOfSlots() {
        Map<String, Integer> need = new HashMap<>();
        need.put("brick", 129);
        need.put("sign", 32);
        need.put("bed", 2);
        need.put("water", 5);
        PackingList<String> list = new PackingList<>(need, Collections.emptyMap(),
                k -> k.equals("brick") ? 64 : k.equals("sign") ? 16 : k.equals("bed") ? 1 : 0,
                Comparator.naturalOrder(), false);
        assertEquals(163, list.missing);
        assertEquals(7, list.slots);
        assertEquals(5, list.unmapped);
        assertEquals("2×64 + 1", list.rows.get(0).stacks(129));
        assertEquals("2×16", list.rows.get(1).stacks(32));
        assertEquals("—", list.rows.get(2).stacks(5));
        assertEquals("2×1", list.rows.get(3).stacks(2));
    }
}
