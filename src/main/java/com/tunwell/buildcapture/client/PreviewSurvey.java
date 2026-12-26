package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.capture.PlacementImpact;
import com.tunwell.buildcapture.network.ModNetwork;
import com.tunwell.buildcapture.network.StructureActionPacket;
import net.minecraft.client.gui.screen.Screen;

import javax.annotation.Nullable;

/** Debounce moving ghosts and ignore replies for old positions, modes or previews. */
public final class PreviewSurvey {
    private static int serial;
    private static int delay;
    private static boolean placing;
    private static boolean failed;
    @Nullable private static PlacementImpact impact;

    private PreviewSurvey() { }

    @Nullable static PlacementImpact impact() { return impact; }
    static boolean placing() { return placing; }
    static boolean failed() { return failed; }

    static void changed() {
        serial++;
        impact = null;
        placing = false;
        failed = false;
        delay = 4;
    }

    static void tick() {
        if (placing || failed || !PlacementPreview.active() || PlacementPreview.blueprint()
                || PlacementPreview.outsideWorld() || PlacementPreview.tooFar()) return;
        if (--delay > 0) return;
        delay = 200;
        ModNetwork.CHANNEL.sendToServer(StructureActionPacket.survey(
                PlacementPreview.id(), PlacementPreview.request(false), ++serial));
    }

    static void confirm() {
        if (placing || impact == null) return;
        if (impact.overflow() && !Screen.hasShiftDown()) return;
        placing = true;
        ModNetwork.CHANNEL.sendToServer(StructureActionPacket.place(
                PlacementPreview.id(), PlacementPreview.request(impact.overflow()), ++serial));
    }

    public static void receive(int reply, @Nullable PlacementImpact report, boolean placed) {
        if (reply != serial || !PlacementPreview.active() || PlacementPreview.blueprint()) return;
        if (placing) {
            if (placed) PlacementPreview.placed();
            else changed(); // The world or the server's undo limit may have changed.
            return;
        }
        impact = report;
        failed = report == null;
        int[] size = PlacementPreview.size();
        delay = (long) size[0] * size[1] * size[2] * PlacementPreview.grid().copies > 32768 ? 200 : 40;
    }
}
