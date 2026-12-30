package com.tunwell.buildcapture.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Browser ordering and recursive folder filters, independent of Minecraft. */
public final class LibraryView {
    public interface Item {
        String name();
        long modified();
        long bytes();
    }

    public enum Sort {
        NAME, NAME_REVERSE, NEWEST, OLDEST, LARGEST;

        public Sort next() { return values()[(ordinal() + 1) % values().length]; }
    }

    private LibraryView() { }

    public static <T extends Item> List<T> filter(Collection<T> source, String query, String folder,
                                                  Set<String> favorites, boolean favoritesOnly, Sort sort) {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        List<T> result = new ArrayList<>();
        for (T item : source) {
            if (item.name().startsWith(folder) && item.name().toLowerCase(Locale.ROOT).contains(needle)
                    && (!favoritesOnly || favorites.contains(item.name()))) result.add(item);
        }
        Comparator<T> name = Comparator.comparing(Item::name);
        Comparator<T> order;
        switch (sort) {
            case NAME_REVERSE: order = name.reversed(); break;
            case NEWEST: order = Comparator.<T>comparingLong(Item::modified).reversed(); break;
            case OLDEST: order = Comparator.comparingLong(Item::modified); break;
            case LARGEST: order = Comparator.<T>comparingLong(Item::bytes).reversed(); break;
            default: order = name;
        }
        result.sort(order.thenComparing(name));
        return result;
    }

    /** Includes namespace roots; every path ends at a segment boundary. */
    public static List<String> folders(Collection<String> names) {
        Set<String> folders = new TreeSet<>();
        for (String name : names) {
            int colon = name.indexOf(':');
            if (colon < 1) continue;
            folders.add(name.substring(0, colon + 1));
            for (int slash = name.indexOf('/', colon); slash >= 0; slash = name.indexOf('/', slash + 1)) {
                folders.add(name.substring(0, slash + 1));
            }
        }
        return new ArrayList<>(folders);
    }
}
