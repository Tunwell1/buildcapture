package com.tunwell.buildcapture.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.capture.PlacementImpact;
import com.tunwell.buildcapture.capture.PlacementTransform;
import com.tunwell.buildcapture.core.FaceAnchor;
import com.tunwell.buildcapture.core.TileGrid;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TranslationTextComponent;

/** Coordinates refer to the amber contact cell when snapped, otherwise the minimum corner. */
final class PreviewHud {
    private static final String PREFIX = BuildCapture.MOD_ID + ":";
    private static final int WHITE = 0xFFFFFFFF;
    private static final int MUTED = 0xFFB7CDDB;
    private static final int GOLD = 0xFFFFCC56;
    private static final int ERROR = 0xFFFF756F;
    private static final int PROTECTED = 0xFFC5A2FF;

    private PreviewHud() { }

    static void draw(MatrixStack stack, Minecraft mc) {
        String id = PlacementPreview.id();
        BlockPos pos = PlacementPreview.contact();
        if (id == null || pos == null) return;
        boolean plan = PlacementPreview.blueprint();
        boolean height = PlacementPreview.outsideWorld();
        boolean invalid = height || PlacementPreview.tooFar();
        int accent = invalid ? ERROR : plan ? 0xFF5DE8FF : 0xFF6BF5B0;
        FontRenderer font = mc.font;
        PlacementTransform transform = PlacementPreview.transform();
        String turn = key(CaptureKeys.PREVIEW_ROTATE) + " " + transform.steps * 90 + "°   "
                + key(CaptureKeys.PREVIEW_MIRROR) + " " + text("mirror", transform.mirrorAxis());
        String air = plan ? text("guide") : key(CaptureKeys.PREVIEW_AIR) + " "
                + new TranslationTextComponent(PlacementPreview.mode().key).getString();
        // Keep the mirror axis visible next to longer localized mode names.
        int width = Math.max(226, Math.min(266, 21 + font.width(turn) + font.width(air)));
        int right = Math.min(width, mc.getWindow().getGuiScaledWidth() - 14);
        PlacementImpact report = PreviewSurvey.impact();
        boolean showReport = !plan && !invalid && report != null;
        int reportY = plan ? 81 : PlacementPreview.tiling() ? 120 : 107;
        int bottom = reportY + (showReport ? 26 : 0);
        if (showReport && (report.overflow() || report.unknown > 0)) bottom += 13;
        AbstractGui.fill(stack, 7, 7, right + 7, bottom + 20, 0xE5111D29);
        AbstractGui.fill(stack, 7, 7, 9, bottom + 20, accent);
        AbstractGui.fill(stack, 15, bottom, right, bottom + 1, 0xFF344D60);

        int[] size = PlacementPreview.size();
        String dimensions = size[0] + "×" + size[1] + "×" + size[2];
        row(stack, font, right, 14, id.startsWith(PREFIX) ? id.substring(PREFIX.length()) : id,
                accent, dimensions, WHITE);
        FaceAnchor anchor = PlacementPreview.anchor();
        String point = anchor == null ? text("origin") : anchor == FaceAnchor.CENTER
                ? text("center") : text("corner", anchor.ordinal());
        row(stack, font, right, 27, "X " + pos.getX() + "   Y " + pos.getY() + "   Z " + pos.getZ(),
                WHITE, point, anchor == null ? MUTED : GOLD);
        row(stack, font, right, 41, turn, WHITE, air, accent);
        row(stack, font, right, 55, key(CaptureKeys.PREVIEW_SNAP) + " " + text("snap"), MUTED,
                key(CaptureKeys.PREVIEW_ANCHOR) + " " + text("anchor"), anchor == null ? 0xFF778997 : GOLD);
        row(stack, font, right, 68, text("wheel", key(CaptureKeys.WHEEL_VERTICAL)), MUTED,
                key(CaptureKeys.AUTO_LAYER) + " " + text("reset"), MUTED);
        if (!plan) {
            Direction repeat = PlacementPreview.repeat();
            String direction = repeat == null ? "—" : text(repeat.getName());
            row(stack, font, right, 81, key(CaptureKeys.PREVIEW_REPEAT) + " " + text("repeat", direction),
                    repeat == null ? MUTED : GOLD, key(CaptureKeys.PREVIEW_ADJACENT) + " " + text("step"), MUTED);
            TileGrid grid = PlacementPreview.grid();
            row(stack, font, right, 94, key(CaptureKeys.PREVIEW_TILE) + " " + text("tiles", grid.copies),
                    PlacementPreview.tiling() ? GOLD : MUTED, axes(grid), grid.copies > 1 ? WHITE : MUTED);
            if (PlacementPreview.tiling()) font.drawShadow(stack, text("resize"), 15, 107, GOLD);
        }
        if (showReport) {
            row(stack, font, right, reportY, text("added", report.added), accent,
                    text("replaced", report.replaced), report.replaced > 0 ? ERROR : MUTED);
            row(stack, font, right, reportY + 13, text("protected", report.protectedCount),
                    report.protectedCount > 0 ? PROTECTED : MUTED, text("skipped", report.skipped), MUTED);
            if (report.overflow() || report.unknown > 0) {
                String warning = report.overflow() ? text("overflow", report.limit) : text("unknown", report.unknown);
                font.drawShadow(stack, warning, 15, reportY + 26, report.overflow() ? ERROR : GOLD);
            }
        }
        String action;
        if (invalid) action = text(height ? "height" : "distance");
        else if (plan) action = text("pin", CaptureKeys.label(CaptureKeys.SAVE));
        else if (PreviewSurvey.placing()) action = text("placing");
        else if (report == null) action = text(PreviewSurvey.failed() ? "failed" : "checking");
        else if (report.overflow()) action = text("force");
        else action = text("place", CaptureKeys.label(CaptureKeys.SAVE));
        row(stack, font, right, bottom + 6, action, showReport && report.overflow() ? ERROR : accent,
                PreviewSurvey.placing() ? "" : text("cancel"), MUTED);
    }

    private static String axes(TileGrid grid) {
        StringBuilder label = new StringBuilder();
        for (int axis = 0; axis < 3; axis++) {
            int steps = grid.steps(axis);
            if (steps == 0) continue;
            if (label.length() > 0) label.append(" × ");
            label.append(grid.count(axis)).append(steps > 0 ? " +" : " -").append("XYZ".charAt(axis));
        }
        return label.toString();
    }

    private static void row(MatrixStack stack, FontRenderer font, int right, int y,
                            String left, int color, String value, int valueColor) {
        int width = right - 15;
        if (font.width(value) > width / 2) value = font.plainSubstrByWidth(value, width / 2 - 6) + "…";
        int x = right - font.width(value);
        if (font.width(left) > x - 21) left = font.plainSubstrByWidth(left, x - 27) + "…";
        font.drawShadow(stack, left, 15, y, color);
        font.drawShadow(stack, value, x, y, valueColor);
    }

    private static String text(String key, Object... args) {
        return new TranslationTextComponent("buildcapture.preview." + key, args).getString();
    }

    private static String key(KeyBinding binding) {
        return "[" + CaptureKeys.label(binding).getString() + "]";
    }
}
