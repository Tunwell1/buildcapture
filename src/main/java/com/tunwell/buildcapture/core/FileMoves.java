package com.tunwell.buildcapture.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Byte-preserving, no-overwrite moves with rollback if a later move fails. */
public final class FileMoves {
    private FileMoves() { }

    public static void moveAll(Map<Path, Path> moves) throws IOException {
        Set<Path> targets = new HashSet<>();
        for (Map.Entry<Path, Path> move : moves.entrySet()) {
            Path source = move.getKey(), target = move.getValue();
            if (!Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)
                    || Files.exists(target, LinkOption.NOFOLLOW_LINKS) || moves.containsKey(target)
                    || !targets.add(target)) throw new IOException("Missing source or occupied rename target");
        }
        List<Map.Entry<Path, Path>> completed = new ArrayList<>();
        try {
            for (Map.Entry<Path, Path> move : moves.entrySet()) {
                Files.createDirectories(move.getValue().getParent());
                // Do not use REPLACE_EXISTING or ATOMIC_MOVE: either may replace a
                // destination created by an external editor after the preflight.
                Files.move(move.getKey(), move.getValue());
                completed.add(move);
            }
        } catch (IOException failure) {
            for (int i = completed.size() - 1; i >= 0; i--) {
                Map.Entry<Path, Path> move = completed.get(i);
                try {
                    Files.move(move.getValue(), move.getKey());
                } catch (IOException rollback) {
                    failure.addSuppressed(rollback);
                }
            }
            throw failure;
        }
    }
}
