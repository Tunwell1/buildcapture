package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.capture.StructureCatalog;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collections;
import java.util.List;

/**
 * The structure list last received from the server. Kept outside the screen so
 * a reply that arrives while the screen is closing is not lost, and so the
 * screen can be reopened without another round trip.
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = BuildCapture.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientStructureList {
    private static List<StructureCatalog.Entry> entries = Collections.emptyList();
    private static String libraryPath = "";
    private static boolean canUndo;
    private static int undoDepth;
    private static int total;
    private static int version;

    private ClientStructureList() {
    }

    public static void set(List<StructureCatalog.Entry> list, String path, boolean undo, int unplace, int totalCount) {
        entries = Collections.unmodifiableList(list);
        libraryPath = path == null ? "" : path;
        canUndo = undo;
        undoDepth = unplace;
        total = totalCount;
        version++;
    }

    public static List<StructureCatalog.Entry> entries() {
        return entries;
    }

    public static String libraryPath() {
        return libraryPath;
    }

    /** True when the server has a capture of this player that can be reverted. */
    public static boolean canUndo() {
        return canUndo;
    }

    public static boolean canUnplace() {
        return undoDepth > 0;
    }

    public static int undoDepth() { return undoDepth; }
    public static int total() { return total; }

    /** Bumped on every server reply, so the screen knows when to rebuild. */
    public static int version() {
        return version;
    }

    /**
     * Drops the last server's list: leaving a server must not leave entries that
     * the next server never sent (and cannot place or delete).
     */
    @SubscribeEvent
    public static void onDisconnect(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        Thumbnails.clear();
        entries = Collections.emptyList();
        libraryPath = "";
        canUndo = false;
        undoDepth = 0;
        total = 0;
        BrowserPreferences.reset();
        version++;
    }
}
