package com.tunwell.buildcapture.core;

import java.util.Arrays;

/** Local contact point on the face of a preview that touches the targeted block. */
public enum FaceAnchor {
    CENTER(0, 0), FIRST(-1, -1), SECOND(1, -1), THIRD(1, 1), FOURTH(-1, 1);

    private final int u;
    private final int v;

    FaceAnchor(int u, int v) {
        this.u = u;
        this.v = v;
    }

    /** Axis and sign describe the outward normal of the block the player hit.
     * The preview touches it with its opposite face. Even sizes use the lower middle cell. */
    public int[] offset(int[] size, int axis, int sign) {
        int across = axis == 0 ? 2 : 0;
        int along = axis == 1 ? 2 : 1;
        int[] result = new int[3];
        result[axis] = sign > 0 ? 0 : size[axis] - 1;
        result[across] = cell(u, size[across]);
        result[along] = cell(v, size[along]);
        return result;
    }

    private static int cell(int side, int length) {
        return side == 0 ? (length - 1) / 2 : side < 0 ? 0 : length - 1;
    }

    /** A thin face can have coincident corners, or a corner at the center. */
    public FaceAnchor next(int[] size, int axis, int sign) {
        FaceAnchor[] points = values();
        for (int i = 1; i < points.length; i++) {
            FaceAnchor candidate = points[(ordinal() + i) % points.length];
            int[] offset = candidate.offset(size, axis, sign);
            boolean duplicate = false;
            for (int j = 0; j < candidate.ordinal(); j++) {
                if (Arrays.equals(offset, points[j].offset(size, axis, sign))) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) return candidate;
        }
        return CENTER;
    }
}
