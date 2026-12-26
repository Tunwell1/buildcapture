package com.tunwell.buildcapture.core;

import java.util.Arrays;

/** Small, order-independent voxel projection. No world, model renderer or graphics context needed. */
public final class IsometricImage {
    public static final int SIDE = 112;
    private final int[] rgb = new int[SIDE * SIDE];
    private final int[] depth = new int[SIDE * SIDE];
    private final double scale, originX, originY;

    public IsometricImage(int width, int height, int length) {
        double span = (double) width + length;
        scale = (SIDE - 4) / Math.max(span, height + span / 2);
        originX = SIDE / 2.0 - scale * (width - length) / 2;
        originY = SIDE / 2.0 - scale * (span / 2 - height) / 2;
        Arrays.fill(depth, -1);
    }

    public int[] pixels() { return rgb; }

    public void block(int x, int y, int z, int color) {
        double cx = originX + (x - z) * scale;
        double cy = originY + ((x + z) * 0.5 - y) * scale;
        int d = x + y + z;
        int light = 96 + Math.floorMod(x * 13 + y * 17 + z * 7, 9);
        int top = shade(color, light + 12);
        int left = shade(color, light - 13);
        int right = shade(color, light - 34);
        // Pixel centres inside the projected hexagon. Depth along the (1,1,1) view ray
        // increases monotonically, independent of the order of entries in a vanilla NBT.
        for (int u = Math.max(0, (int) (cx - scale)); u < SIDE && u < cx + scale; u++) {
            double offset = u + 0.5 - cx;
            if (Math.abs(offset) > scale) continue;
            double half = Math.abs(offset) * 0.5;
            int first = Math.max(0, (int) Math.ceil(cy - scale + half - 0.5));
            for (int v = first; v < SIDE && v + 0.5 <= cy + scale - half; v++) {
                int at = v * SIDE + u;
                if (depth[at] >= d) continue;
                depth[at] = d;
                rgb[at] = v + 0.5 < cy - half ? top : offset < 0 ? left : right;
            }
        }
    }

    private static int shade(int rgb, int percent) {
        int r = Math.min(255, (rgb >> 16 & 255) * percent / 100);
        int g = Math.min(255, (rgb >> 8 & 255) * percent / 100);
        int b = Math.min(255, (rgb & 255) * percent / 100);
        return Math.max(1, r << 16 | g << 8 | b); // zero is transparent
    }
}
