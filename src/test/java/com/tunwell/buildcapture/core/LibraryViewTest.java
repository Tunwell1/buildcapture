package com.tunwell.buildcapture.core;

import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class LibraryViewTest {
    private static final class Row implements LibraryView.Item {
        final String name;
        final long time, bytes;
        Row(String name, long time, long bytes) { this.name = name; this.time = time; this.bytes = bytes; }
        public String name() { return name; }
        public long modified() { return time; }
        public long bytes() { return bytes; }
    }

    private final List<Row> rows = Arrays.asList(new Row("mod:castle/tower", 20, 100),
            new Row("mod:castle/wing/roof", 30, 50), new Row("mod:castles/gate", 30, 300),
            new Row("other:castle/tower", 10, 300));

    private List<String> names(String query, String folder, Set<String> favorites, boolean only, LibraryView.Sort sort) {
        return LibraryView.filter(rows, query, folder, favorites, only, sort).stream()
                .map(LibraryView.Item::name).collect(Collectors.toList());
    }

    @Test void folderFiltersAreRecursiveAndRespectSegmentBoundaries() {
        assertEquals(Arrays.asList("mod:castle/tower", "mod:castle/wing/roof"),
                names("", "mod:castle/", Collections.emptySet(), false, LibraryView.Sort.NAME));
        assertEquals(3, names("", "mod:", Collections.emptySet(), false, LibraryView.Sort.NAME).size());
    }

    @Test void combinesSearchFavoritesAndFolderFiltersWithoutMutatingTheSource() {
        Set<String> favorites = new HashSet<>(Arrays.asList("mod:castle/tower", "other:castle/tower"));
        assertEquals(Collections.singletonList("mod:castle/tower"),
                names(" TOWER ", "mod:", favorites, true, LibraryView.Sort.NAME));
        assertEquals(4, rows.size());
        assertEquals(2, favorites.size());
    }

    @Test void nameAndDateOrdersHaveDeterministicTies() {
        List<String> newest = names("", "", Collections.emptySet(), false, LibraryView.Sort.NEWEST);
        assertEquals(Arrays.asList("mod:castle/wing/roof", "mod:castles/gate", "mod:castle/tower", "other:castle/tower"), newest);
        List<String> forward = names("", "", Collections.emptySet(), false, LibraryView.Sort.NAME);
        Collections.reverse(forward);
        assertEquals(forward, names("", "", Collections.emptySet(), false, LibraryView.Sort.NAME_REVERSE));
        assertEquals("other:castle/tower", names("", "", Collections.emptySet(), false, LibraryView.Sort.OLDEST).get(0));
    }

    @Test void fileSizeOrderHasStableNameTies() {
        assertEquals(Arrays.asList("mod:castles/gate", "other:castle/tower", "mod:castle/tower", "mod:castle/wing/roof"),
                names("", "", Collections.emptySet(), false, LibraryView.Sort.LARGEST));
    }

    @Test void foldersIncludeNamespacesAndAllAncestorsWithoutDuplicates() {
        assertEquals(Arrays.asList("mod:", "mod:castle/", "mod:castle/wing/", "mod:castles/", "other:", "other:castle/"),
                LibraryView.folders(rows.stream().map(Row::name).collect(Collectors.toList())));
        assertTrue(LibraryView.folders(Collections.singletonList("bad_name")).isEmpty());
        assertTrue(names("", "missing:", Collections.emptySet(), false, LibraryView.Sort.NAME).isEmpty());
    }

    @Test void sortCyclesBackToTheDefault() {
        LibraryView.Sort sort = LibraryView.Sort.NAME;
        for (int i = 0; i < LibraryView.Sort.values().length; i++) sort = sort.next();
        assertEquals(LibraryView.Sort.NAME, sort);
    }
}
