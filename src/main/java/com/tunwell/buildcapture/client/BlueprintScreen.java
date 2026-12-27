package com.tunwell.buildcapture.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.tunwell.buildcapture.core.LayerProgress.State;
import com.tunwell.buildcapture.core.MaterialCounts;
import com.tunwell.buildcapture.core.PackingList;
import com.tunwell.buildcapture.core.PreviewPacking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.state.Property;
import net.minecraft.util.IItemProvider;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Compare the design or unfinished work against the local player's inventory. */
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
    private int panelWidth;
    private int mapSize;
    private int listEnd;
    private boolean layerOnly;
    private boolean fullDesign;
    private boolean shortages;
    private int scope = MaterialCounts.ALL;
    private int revision = -1;
    private Map<IItemProvider, Integer> inventory = new HashMap<>();
    private PackingList<IItemProvider> packing;
    private Button scopeButton;
    private Button designButton;
    private Button filterButton;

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
        panelWidth = Math.min(510, width - 8);
        rows = Math.min(9, Math.max(1, (height - 164) / 20));
        left = (width - panelWidth) / 2;
        top = (height - 156 - rows * 20) / 2;
        mapSize = Math.min(106, panelWidth / 4);
        listEnd = left + panelWidth - mapSize - 18;
        int third = (panelWidth - 24) / 3;
        int end = left + panelWidth - 8;
        scopeButton = addButton(new Button(left + 8, top + 34, third, 18, text("all_layers"), b -> {
            layerOnly = !layerOnly;
            if (layerOnly && plan.layer < 0) plan.step(1);
            resetList();
        }));
        designButton = addButton(new Button(left + 12 + third, top + 34, third, 18, text("remaining"), b -> {
            fullDesign = !fullDesign;
            resetList();
        }));
        filterButton = addButton(new Button(end - third, top + 34, third, 18, text("all_items"), b -> {
            shortages = !shortages;
            resetList();
        }));
        int y = top + 108 + rows * 20;
        addButton(new Button(left + 8, y, third, 18, text("below"), b -> step(-1)));
        addButton(new Button(left + 12 + third, y, third, 18, text("auto"), b -> step(0)));
        addButton(new Button(end - third, y, third, 18, text("above"), b -> step(1)));
        int half = (panelWidth - 20) / 2;
        addButton(new Button(left + 8, y + 22, half, 18, text("stop"), b -> {
            LiveBlueprint.stop();
            onClose();
        }));
        addButton(new Button(end - half, y + 22, half, 18, text("back"), b -> onClose()));
        resetList();
    }

    private void step(int delta) {
        plan.step(delta);
        refresh();
    }

    private void resetList() {
        scroll = 0;
        revision = -1;
        refresh();
    }

    private void refresh() {
        if (plan.layer < 0) layerOnly = false;
        int layer = layerOnly ? plan.layer : MaterialCounts.ALL;
        MaterialCounts<IItemProvider> counts = plan.materials.counts;
        PlayerInventory carried = minecraft.player.inventory;
        Map<IItemProvider, Integer> items = new HashMap<>();
        for (int i = 0; i < carried.getContainerSize(); i++) {
            ItemStack stack = carried.getItem(i);
            if (!stack.isEmpty()) items.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        if (revision == counts.revision() && scope == layer && items.equals(inventory)) return;
        if (layer != scope) scroll = 0;
        scope = layer;
        revision = counts.revision();
        inventory = items;
        packing = new PackingList<>(counts.quantities(scope, fullDesign), inventory,
                key -> key instanceof Item ? new ItemStack(key).getMaxStackSize() : 0,
                Comparator.comparing(key -> key instanceof Item ? ((Item) key).getDescriptionId()
                        : ((Block) key).getDescriptionId()), shortages);
        scopeButton.setMessage(layerOnly ? text("this_layer", scope + 1) : text("all_layers"));
        designButton.setMessage(text(fullDesign ? "full" : "remaining"));
        filterButton.setMessage(text(shortages ? "shortages" : "all_items"));
        scroll = Math.min(scroll, Math.max(0, packing.rows.size() - rows));
    }

    @Override
    public void tick() {
        if (LiveBlueprint.current() != plan || minecraft.player == null) {
            minecraft.setScreen(null);
        } else refresh();
    }

    @Override
    public void render(MatrixStack stack, int x, int y, float partial) {
        renderBackground(stack);
        fill(stack, left, top, left + panelWidth, top + 156 + rows * 20, PANEL);
        fill(stack, left, top, left + panelWidth, top + 2, CYAN);
        font.drawShadow(stack, title, left + 10, top + 10, CYAN);
        String layer = layerText(plan);
        int nameX = left + 22 + font.width(title);
        String id = plan.source.id().replaceFirst("^buildcapture:", "");
        font.drawShadow(stack, font.plainSubstrByWidth(id, Math.max(0, right() - font.width(layer) - nameX - 10)),
                nameX, top + 10, MUTED);
        right(stack, layer, top + 10, 0xFFFFFF);
        bar(stack, plan, left + 10, top + 24, panelWidth - 20);
        right(stack, text("map").getString(), top + 60, MUTED);
        drawMap(stack);
        PackingList.Row<IItemProvider> hovered = drawTable(stack, x, y);
        int footer = top + 77 + rows * 20;
        String totals = text("summary", packing.needed, packing.missing, packing.slots).getString();
        String unmapped = packing.unmapped > 0 ? text("unmapped", packing.unmapped).getString() : "";
        boolean wrap = packing.unmapped > 0 && font.width(totals) + font.width(unmapped) > panelWidth - 28;
        font.drawShadow(stack, totals, left + 10, footer, packing.missing == 0 ? MINT : CYAN);
        if (packing.unmapped > 0) right(stack, unmapped, footer + (wrap ? 14 : 0), AMBER);
        int unknown = scope < 0 ? plan.progress.total(State.UNKNOWN) : plan.progress.count(scope, State.UNKNOWN);
        boolean partialCounts = !fullDesign && unknown > 0;
        if (partialCounts || !wrap) {
            ITextComponent hint = partialCounts ? text(wrap ? "unchecked" : "unknown", unknown) : text("checklist");
            font.drawShadow(stack, hint, left + 10, footer + 14, partialCounts ? AMBER : MUTED);
        }
        super.render(stack, x, y, partial);
        if (hovered != null) tooltip(stack, hovered, x, y);
        else if (scopeButton.isMouseOver(x, y)) renderTooltip(stack, text("scope_hint"), x, y);
        else if (designButton.isMouseOver(x, y)) renderTooltip(stack, text("design_hint"), x, y);
        else if (filterButton.isMouseOver(x, y)) renderTooltip(stack, text("filter_hint"), x, y);
    }

    @Nullable
    private PackingList.Row<IItemProvider> drawTable(MatrixStack stack, int x, int y) {
        boolean wide = panelWidth >= 410;
        int bring = listEnd - (wide ? 84 : 5);
        int need = bring - 52;
        int have = need - 46;
        int header = top + 60;
        font.drawShadow(stack, text("item"), left + 10, header, MUTED);
        end(stack, text("have").getString(), have, header, MUTED);
        end(stack, text("need").getString(), need, header, MUTED);
        end(stack, text("bring").getString(), bring, header, MUTED);
        if (wide) end(stack, text("stacks").getString(), listEnd - 5, header, MUTED);
        PackingList.Row<IItemProvider> hovered = null;
        int size = packing.rows.size();
        for (int i = 0; i < rows && i + scroll < size; i++) {
            PackingList.Row<IItemProvider> entry = packing.rows.get(scroll + i);
            int row = top + 73 + i * 20;
            // The mouse starts in the middle of the numbers when B opens the screen.
            // Hover the icon or name to inspect a material without obscuring the list on entry.
            boolean over = x >= left + 8 && x < have - 32 && y >= row && y < row + 20;
            if (over) hovered = entry;
            fill(stack, left + 8, row, listEnd, row + 19, over ? 0xFF344B60 : 0xB21A2C3D);
            boolean item = entry.capacity > 0;
            int color = !item ? MUTED : entry.bring == 0 ? MINT : AMBER;
            if (item) itemRenderer.renderAndDecorateFakeItem(new ItemStack(entry.material), left + 10, row + 1);
            else font.drawShadow(stack, "?", left + 15, row + 6, AMBER);
            String name = name(entry.material).getString();
            int available = have - left - 70;
            if (font.width(name) > available) name = font.plainSubstrByWidth(name, available - 6) + "…";
            font.drawShadow(stack, name, left + 32, row + 6, 0xFFFFFF);
            end(stack, item ? String.valueOf(entry.have) : "—", have, row + 6, MUTED);
            end(stack, String.valueOf(entry.need), need, row + 6, 0xFFFFFF);
            end(stack, item ? String.valueOf(entry.bring) : "—", bring, row + 6, color);
            if (wide) end(stack, packAs(entry), listEnd - 5, row + 6, color);
        }
        if (size == 0) {
            String key = shortages ? "no_shortages" : plan.progress.complete() ? "done" : "no_blocks";
            drawCenteredString(stack, font, text(key), (left + listEnd) / 2, top + 69 + rows * 10, MINT);
        } else if (size > rows) {
            int barTop = top + 73 + rows * 20 * scroll / size;
            fill(stack, listEnd + 1, barTop, listEnd + 3, barTop + Math.max(2, rows * rows * 20 / size), CYAN);
        }
        return hovered;
    }

    private ITextComponent name(IItemProvider key) {
        return key instanceof Item ? ((Item) key).getDescription() : ((Block) key).getName();
    }

    private String packAs(PackingList.Row<?> row) {
        if (row.capacity <= 0) return text("no_item").getString();
        if (row.bring == 0) return text("ready").getString();
        if (row.bring < row.capacity) return text("loose", row.bring).getString();
        return row.stacks(row.bring);
    }

    private String breakdown(PackingList.Row<?> row, int amount) {
        return amount < row.capacity ? String.valueOf(amount) : amount + "  (" + row.stacks(amount) + ")";
    }

    private void tooltip(MatrixStack stack, PackingList.Row<IItemProvider> row, int x, int y) {
        List<ITextComponent> lines = new ArrayList<>();
        lines.add(name(row.material));
        if (row.capacity > 0) {
            lines.add(text("need_detail", breakdown(row, row.need)));
            lines.add(text("have_detail", row.have));
            lines.add(text("bring_detail", breakdown(row, row.bring)));
            lines.add(text("capacity", row.capacity));
        } else {
            lines.add(text("no_item_detail", row.need));
        }
        renderComponentTooltip(stack, lines, x, y);
    }

    /** North is up. Crop very wide plans around the next block, never the player
     * outside the footprint. Only the visible cells are looked up per frame. */
    private void drawMap(MatrixStack stack) {
        int x = listEnd + 8;
        int y = top + 73;
        int side = Math.min(mapSize, rows * 20 - 2);
        int cx = x + mapSize / 2;
        fill(stack, x, y, x + mapSize, y + side, 0xFF0B1620);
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

    private int right() { return left + panelWidth - 10; }

    private void right(MatrixStack stack, String value, int y, int color) {
        end(stack, value, right(), y, color);
    }

    private void end(MatrixStack stack, String value, int x, int y, int color) {
        font.drawShadow(stack, value, x - font.width(value), y, color);
    }

    private static String layerText(LiveBlueprint plan) {
        if (plan.layer < 0) {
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
        String keys = text("controls", CaptureKeys.label(CaptureKeys.BLUEPRINT)).getString();
        mc.font.drawShadow(stack, keys, 15, 74, MUTED);
        if (wrong + turn > 0) {
            String errors = text("errors", wrong + turn).getString();
            mc.font.drawShadow(stack, errors, width - mc.font.width(errors), 74, 0xFFFF9280);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        scroll = Math.max(0, Math.min(packing.rows.size() - rows, scroll - (int) Math.signum(delta)));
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
