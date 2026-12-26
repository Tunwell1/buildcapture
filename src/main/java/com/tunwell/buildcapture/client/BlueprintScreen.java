package com.tunwell.buildcapture.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.tunwell.buildcapture.core.LayerProgress.State;
import com.tunwell.buildcapture.core.PreviewPacking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.item.ItemStack;
import net.minecraft.state.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TranslationTextComponent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A live block checklist. Counts are positions, not crafting ingredients. */
public final class BlueprintScreen extends Screen {
    private static final int CYAN = 0xFF5DE8FF;
    private static final int MINT = 0xFF6BF5B0;
    private static final int RED = 0xFFFF756F;
    private static final int AMBER = 0xFFFFC257;
    private static final int MUTED = 0xFFADC2CD;
    private static final int PANEL = 0xE5111D29;
    @Nullable private final CaptureScreen parent;
    private final LiveBlueprint plan;
    private int rows;
    private int scroll;
    private int top;
    private int left;

    BlueprintScreen(@Nullable CaptureScreen parent, LiveBlueprint plan) {
        super(text("materials"));
        this.parent = parent;
        this.plan = plan;
    }

    private static TranslationTextComponent text(String key, Object... args) {
        return new TranslationTextComponent("buildcapture.plan." + key, args);
    }

    @Override
    protected void init() {
        rows = Math.min(9, Math.max(1, (height - 130) / 20));
        left = width / 2 - 148;
        top = (height - 112 - rows * 20) / 2;
        int y = top + 62 + rows * 20;
        addButton(new Button(left + 8, y, 90, 18, text("below"), b -> plan.step(-1)));
        addButton(new Button(left + 102, y, 92, 18, text("auto"), b -> plan.step(0)));
        addButton(new Button(left + 198, y, 90, 18, text("above"), b -> plan.step(1)));
        addButton(new Button(left + 8, y + 22, 138, 18, text("stop"), b -> {
            LiveBlueprint.stop();
            onClose();
        }));
        addButton(new Button(left + 150, y + 22, 138, 18, text("back"), b -> onClose()));
    }

    @Override
    public void tick() {
        if (LiveBlueprint.current() != plan) {
            minecraft.setScreen(null);
        }
    }

    @Override
    public void render(MatrixStack stack, int x, int y, float partial) {
        renderBackground(stack);
        fill(stack, left, top, left + 296, top + 112 + rows * 20, PANEL);
        fill(stack, left, top, left + 296, top + 2, CYAN);
        font.drawShadow(stack, title, left + 10, top + 10, CYAN);
        right(stack, layerText(plan), top + 10, 0xFFFFFF);
        bar(stack, plan, left + 10, top + 25, 276);
        font.drawShadow(stack, text("counts"), left + 10, top + 36, MUTED);
        right(stack, text("map").getString(), top + 36, MUTED);
        drawMap(stack);
        List<Block> blocks = new ArrayList<>(plan.remaining.keySet());
        blocks.sort(Comparator.<Block>comparingInt(plan.remaining::get).reversed()
                .thenComparing(Block::getDescriptionId));
        scroll = Math.min(scroll, Math.max(0, blocks.size() - rows));
        for (int i = 0; i < rows && i + scroll < blocks.size(); i++) {
            Block block = blocks.get(scroll + i);
            int row = top + 48 + i * 20;
            fill(stack, left + 8, row, left + 182, row + 19, 0x322F5269);
            ItemStack icon = new ItemStack(block);
            if (!icon.isEmpty()) {
                itemRenderer.renderAndDecorateFakeItem(icon, left + 10, row + 1);
            }
            int have = icon.isEmpty() ? 0 : minecraft.player.inventory.countItem(icon.getItem());
            int need = plan.remaining.get(block);
            String value = (icon.isEmpty() ? "-" : have) + " / " + need;
            int end = left + 178 - font.width(value);
            font.drawShadow(stack, font.plainSubstrByWidth(block.getName().getString(), end - left - 36),
                    left + 32, row + 6, 0xFFFFFF);
            font.drawShadow(stack, value, end, row + 6, have >= need ? MINT : CYAN);
        }
        if (blocks.isEmpty()) {
            drawCenteredString(stack, font, text(plan.progress.complete() ? "done" : "no_blocks"),
                    left + 95, top + 48 + rows * 10, MINT);
        } else if (blocks.size() > rows) {
            int barTop = top + 48 + rows * 20 * scroll / blocks.size();
            fill(stack, left + 183, barTop, left + 185, barTop + Math.max(2, rows * rows * 20 / blocks.size()), CYAN);
        }
        int unknown = plan.progress.total(State.UNKNOWN);
        font.drawShadow(stack, unknown > 0 ? text("unknown", unknown) : text("checklist"),
                left + 10, top + 50 + rows * 20, MUTED);
        super.render(stack, x, y, partial);
        int hovered = (y - top - 48) / 20;
        if (x >= left + 8 && x < left + 182 && y >= top + 48 && hovered < rows && hovered + scroll < blocks.size()) {
            renderTooltip(stack, blocks.get(hovered + scroll).getName(), x, y);
        }
    }

    /** North is up. Crop very wide plans around the next block, never the player
     * outside the footprint. Only the visible cells are looked up per frame. */
    private void drawMap(MatrixStack stack) {
        int x = left + 189;
        int y = top + 48;
        int side = Math.min(98, rows * 20 - 2);
        int cx = x + 49;
        fill(stack, x, y, x + 98, y + side, 0xFF0B1620);
        int layer = plan.layer;
        if (layer < 0) {
            drawCenteredString(stack, font, "100%", cx, y + side / 2 - 4, MINT);
            return;
        }
        int sizeX = plan.source.sizeX();
        int sizeZ = plan.source.sizeZ();
        int cell = Math.max(3, Math.min(18, (side - 6) / Math.max(sizeX, sizeZ)));
        int cols = Math.min(sizeX, (side - 6) / cell);
        int lines = Math.min(sizeZ, (side - 6) / cell);
        int focus = plan.target < 0 ? 0 : plan.source.position(plan.target);
        int minX = Math.min(sizeX - cols, Math.max(0, PreviewPacking.x(focus) - cols / 2));
        int minZ = Math.min(sizeZ - lines, Math.max(0, PreviewPacking.z(focus) - lines / 2));
        for (int row = 0; row < lines; row++) {
            for (int col = 0; col < cols; col++) {
                int i = plan.at(col + minX, layer, row + minZ);
                if (i < 0) {
                    continue;
                }
                State state = plan.progress.state(i);
                int color = state == State.MATCH ? MINT : state == State.MISSING ? CYAN
                        : state == State.WRONG ? RED : state == State.TURN ? AMBER : 0xFF45525D;
                int u = cx - cols * cell / 2 + col * cell;
                int v = y + (side - lines * cell) / 2 + row * cell;
                fill(stack, u, v, u + cell - 1, v + cell - 1, color);
                if (i == plan.target && cell > 5) {
                    fill(stack, u + 2, v + 2, u + cell - 3, v + cell - 3, 0xFFFFFFFF);
                }
            }
        }
        int line = y + side + 6;
        for (State state : new State[]{State.MATCH, State.MISSING, State.WRONG, State.TURN}) {
            if (line + 9 > y + rows * 20) {
                break;
            }
            int color = state == State.MATCH ? MINT : state == State.MISSING ? CYAN : state == State.WRONG ? RED : AMBER;
            fill(stack, x + 2, line + 1, x + 8, line + 7, color);
            font.drawShadow(stack, text("legend." + state.name().toLowerCase(java.util.Locale.ROOT)), x + 12, line, MUTED);
            right(stack, String.valueOf(plan.progress.count(layer, state)), line, color);
            line += 13;
        }
    }

    private void right(MatrixStack stack, String value, int y, int color) {
        font.drawShadow(stack, value, left + 284 - font.width(value), y, color);
    }

    private static String layerText(LiveBlueprint plan) {
        if (plan.progress.complete()) {
            return text("done").getString();
        }
        return text(plan.progress.automatic() ? "layer_auto" : "layer", plan.layer + 1,
                plan.source.sizeY(), plan.origin.getY() + plan.layer).getString();
    }

    private static void bar(MatrixStack stack, LiveBlueprint plan, int x, int y, int width) {
        int done = plan.progress.total(State.MATCH);
        int filled = width * done / plan.source.blockCount();
        AbstractGui.fill(stack, x, y, x + width, y + 4, 0xFF344D60);
        AbstractGui.fill(stack, x, y, x + filled, y + 4, MINT);
    }

    static void hud(MatrixStack stack, Minecraft mc, LiveBlueprint plan) {
        int done = plan.progress.total(State.MATCH);
        int total = plan.source.blockCount();
        int width = Math.min(211, mc.getWindow().getGuiScaledWidth() - 16);
        int wrong = plan.progress.total(State.WRONG);
        int turn = plan.progress.total(State.TURN);
        boolean complete = plan.progress.complete();
        int accent = complete ? MINT : CYAN;
        fill(stack, 7, 7, width + 7, complete ? 55 : 89, PANEL);
        fill(stack, 7, 7, 9, complete ? 55 : 89, accent);
        String percent = 100 * done / total + "%";
        String id = plan.source.id().replaceFirst("^buildcapture:", "");
        mc.font.drawShadow(stack, mc.font.plainSubstrByWidth(id, width - 53), 15, 14, accent);
        mc.font.drawShadow(stack, percent, width - mc.font.width(percent), 14, accent);
        bar(stack, plan, 15, 27, width - 15);
        mc.font.drawShadow(stack, layerText(plan), 15, 36, 0xFFFFFF);
        String count = done + "/" + total;
        mc.font.drawShadow(stack, count, width - mc.font.width(count), 36, MUTED);
        if (complete) {
            return;
        }
        if (plan.target >= 0) {
            BlockPos pos = plan.position(plan.target);
            BlockState expected = plan.source.state(plan.target);
            Block block = expected.getBlock();
            State state = plan.progress.state(plan.target);
            int color = state == State.WRONG ? 0xFFFF7A72 : state == State.TURN ? 0xFFFFCA5E : CYAN;
            mc.getItemRenderer().renderAndDecorateFakeItem(new ItemStack(block), 15, 49);
            String name = text(state == State.TURN ? "turn" : state == State.WRONG ? "replace" : "next",
                    block.getName()).getString();
            mc.font.drawShadow(stack, mc.font.plainSubstrByWidth(name, width - 37), 36, 48, color);
            String coords = pos.getX() + "  " + pos.getY() + "  " + pos.getZ();
            mc.font.drawShadow(stack, coords, 36, 59, MUTED);
            if (state == State.TURN) {
                Property<?> property = LiveBlueprint.mismatch(expected, mc.level.getBlockState(pos));
                if (property != null) {
                    String value = property.getName() + "=" + expected.getValue(property);
                    if (mc.font.width(value) + mc.font.width(coords) < width - 40) {
                        mc.font.drawShadow(stack, value, width - mc.font.width(value), 59, AMBER);
                    }
                }
            }
        } else {
            int unknown = plan.progress.total(State.UNKNOWN);
            mc.font.drawShadow(stack, unknown > 0 ? text("unknown", unknown) : text("layer_done"), 15, 52, MINT);
        }
        String keys = text("controls", CaptureKeys.BLUEPRINT.getTranslatedKeyMessage()).getString();
        mc.font.drawShadow(stack, keys, 15, 74, MUTED);
        if (wrong + turn > 0) {
            String errors = text("errors", wrong + turn).getString();
            mc.font.drawShadow(stack, errors, width - mc.font.width(errors), 74, 0xFFFF9280);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        scroll = Math.max(0, scroll - (int) Math.signum(delta));
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
