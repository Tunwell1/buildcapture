package com.tunwell.buildcapture.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tunwell.buildcapture.capture.StructureCatalog;
import com.tunwell.buildcapture.network.ModNetwork;
import com.tunwell.buildcapture.network.PreviewRequestPacket;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Util;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.tunwell.buildcapture.core.IsometricImage.SIDE;

/** Render-thread LRU. Queue only visible cards, with at most one request outstanding. */
public final class Thumbnails {
    private static final Map<String, DynamicTexture> CACHE = new LinkedHashMap<>(64, 0.75F, true);
    private static int serial;
    private static String pending;
    private static long sentAt;

    private Thumbnails() { }

    static String key(StructureCatalog.Entry entry) {
        return entry.id() + "@" + entry.inWorld() + ":" + entry.bytes() + ":" + entry.modified();
    }

    static void request(StructureCatalog.Entry entry) {
        String key = key(entry);
        if (CACHE.containsKey(key) || (pending != null && Util.getMillis() - sentAt < 5000)) return;
        pending = key;
        sentAt = Util.getMillis();
        ModNetwork.CHANNEL.sendToServer(new PreviewRequestPacket(entry.id().toString(), ++serial));
    }

    public static void receive(int request, int[] rgb) {
        if (request != serial || pending == null) return;
        DynamicTexture texture = null;
        if (rgb.length == SIDE * SIDE) {
            texture = new DynamicTexture(SIDE, SIDE, true);
            for (int i = 0; i < rgb.length; i++) {
                int c = rgb[i];
                if (c != 0) texture.getPixels().setPixelRGBA(i % SIDE, i / SIDE,
                        0xFF000000 | (c & 255) << 16 | (c & 0xFF00) | (c >> 16 & 255));
            }
            texture.upload();
        }
        CACHE.put(pending, texture);
        pending = null;
        if (CACHE.size() > 64) {
            DynamicTexture old = CACHE.remove(CACHE.keySet().iterator().next());
            if (old != null) old.close();
        }
    }

    static boolean draw(MatrixStack stack, String key, int x, int y, int side) {
        DynamicTexture texture = CACHE.get(key);
        if (texture == null) return false;
        RenderSystem.color4f(1, 1, 1, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        texture.bind();
        AbstractGui.blit(stack, x, y, side, side, 0, 0, SIDE, SIDE, SIDE, SIDE);
        RenderSystem.disableBlend();
        return true;
    }

    static boolean loaded(String key) { return CACHE.containsKey(key); }

    static void clear() {
        for (DynamicTexture texture : CACHE.values()) if (texture != null) texture.close();
        CACHE.clear();
        pending = null;
    }
}
