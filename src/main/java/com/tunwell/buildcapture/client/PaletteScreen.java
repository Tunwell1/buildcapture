package com.tunwell.buildcapture.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.tunwell.buildcapture.capture.MaterialPalette;
import com.tunwell.buildcapture.network.ModNetwork;
import com.tunwell.buildcapture.network.PreviewRequestPacket;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.item.ItemStack;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.text.TranslationTextComponent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Edit a working copy. Escape discards edits; applying only affects this browser selection. */
final class PaletteScreen extends Screen {
    private final CaptureScreen parent;
    private final String id;
    private final Map<Block, Block> changes;
    private final List<Block> sources = new ArrayList<>();
    private final List<Block> targets = new ArrayList<>();
    private final Map<Block, Integer> counts = new HashMap<>();
    private Block selected;
    private Button familyButton;
    private Map<Block, Block> family;
    private TextFieldWidget search;
    private int left, top, rows, column, sourceOffset, targetOffset;
    private String status = "loading";
    private int waitTicks;

    PaletteScreen(CaptureScreen parent, String id, Map<Block, Block> changes) {
        super(text("title"));
        this.parent = parent;
        this.id = id;
        this.changes = new HashMap<>(changes);
        ModNetwork.CHANNEL.sendToServer(new PreviewRequestPacket(id));
    }

    private static TranslationTextComponent text(String key, Object... args) {
        return new TranslationTextComponent("buildcapture.palette." + key, args);
    }

    @Override
    protected void init() {
        column = Math.min(214, width / 2 - 14);
        rows = Math.min(11, (height - 106) / 20);
        top = height / 2 - rows * 10 - 47;
        left = width / 2 - column - 3;
        String filter = search == null ? "" : search.getValue();
        search = new TextFieldWidget(font, left + column + 7, top + 21, column - 2, 16,
                new TranslationTextComponent("buildcapture.capture.gui.search"));
        search.setValue(filter);
        search.setSuggestion(filter.isEmpty() ? text("search").getString() : null);
        search.setResponder(value -> {
            search.setSuggestion(value.isEmpty() ? text("search").getString() : null);
            filter();
        });
        addButton(search);
        int bottom = top + rows * 20 + 68;
        familyButton = addButton(new Button(left, bottom, column / 2 - 3, 18, text("family"), b -> {
            changes.putAll(family);
            updateFamily();
        }));
        updateFamily();
        addButton(new Button(left + column / 2, bottom, column - column / 2 - 3, 18, text("reset"), b -> {
            changes.clear();
            updateFamily();
        }));
        addButton(new Button(left + column, bottom, column / 2, 18,
                new TranslationTextComponent("buildcapture.capture.gui.cancel"), b -> onClose()));
        addButton(new Button(left + column + column / 2 + 4, bottom, column - column / 2 + 2, 18,
                text("apply"), b -> {
                    parent.applyPalette(changes);
                    onClose();
                }));
        sourceOffset = clamp(sourceOffset, sources);
        targetOffset = clamp(targetOffset, targets);
    }

    private void updateFamily() {
        family = MaterialPalette.family(sources, selected, changes.get(selected));
        int count = changes.size();
        for (Block block : family.keySet()) if (!changes.containsKey(block)) count++;
        familyButton.active = count <= MaterialPalette.MAX_CHANGES && !changes.entrySet().containsAll(family.entrySet());
    }

    void receive(String reply, boolean limited, BlockState[] palette, int[] indexes) {
        if (!id.equals(reply) || !sources.isEmpty()) return;
        status = limited ? "large" : "empty";
        int[] usage = new int[palette.length];
        for (int index : indexes) if (index >= 0 && index < usage.length) usage[index]++;
        for (int i = 0; i < usage.length; i++) {
            Block block = palette[i].getBlock();
            if (usage[i] > 0 && MaterialPalette.selectable(block)) counts.merge(block, usage[i], Integer::sum);
        }
        sources.addAll(counts.keySet());
        sources.sort(Comparator.<Block>comparingInt(counts::get).reversed().thenComparing(Block::getDescriptionId));
        if (sources.isEmpty()) return;
        changes.keySet().retainAll(sources);
        selected = sources.get(0);
        updateFamily();
        filter();
    }

    private void filter() {
        targets.clear();
        targetOffset = 0;
        if (selected == null) return;
        String needle = search.getValue().trim().toLowerCase(Locale.ROOT);
        for (Block block : Registry.BLOCK) {
            if (MaterialPalette.compatible(selected, block)
                    && (needle.isEmpty() || block.getName().getString().toLowerCase(Locale.ROOT).contains(needle)
                    || Registry.BLOCK.getKey(block).toString().contains(needle))) targets.add(block);
        }
        targets.sort(Comparator.comparing(block -> block.getName().getString()));
    }

    @Override
    public void tick() {
        search.tick();
        if (++waitTicks == 200 && status.equals("loading")) status = "failed";
    }

    private int clamp(int n, List<Block> list) {
        return Math.max(0, Math.min(n, list.size() - rows));
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        int step = (int) Math.signum(delta);
        if (x < width / 2) sourceOffset = clamp(sourceOffset - step, sources);
        else targetOffset = clamp(targetOffset - step, targets);
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (y >= top + 42 && y < top + 42 + rows * 20) {
            int row = (int) (y - top - 42) / 20;
            if (x >= left && x < left + column && row + sourceOffset < sources.size()) {
                selected = sources.get(row + sourceOffset);
                if (button == 1) changes.remove(selected);
                updateFamily();
                filter();
                return true;
            }
            if (x >= left + column + 6 && x < left + 2 * column + 6 && row + targetOffset < targets.size()) {
                Block block = targets.get(row + targetOffset);
                if (block == selected) changes.remove(selected);
                else if (changes.containsKey(selected) || changes.size() < MaterialPalette.MAX_CHANGES) {
                    changes.put(selected, block);
                }
                updateFamily();
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public void render(MatrixStack stack, int x, int y, float partial) {
        renderBackground(stack);
        int right = left + column + 6;
        fill(stack, left - 7, top - 3, right + column + 7, top + rows * 20 + 93, 0xF5111D29);
        fill(stack, left - 7, top - 3, right + column + 7, top - 1, 0xFF5DE8FF);
        font.drawShadow(stack, title, left, top + 5, 0x5DE8FF);
        String count = text("count", changes.size(), MaterialPalette.MAX_CHANGES).getString();
        font.drawShadow(stack, count, right + column - font.width(count), top + 5, 0x6BF5B0);
        font.drawShadow(stack, text("source"), left, top + 25, 0xADC2CD);
        Block hovered = drawList(stack, left, sources, sourceOffset, true, x, y);
        Block other = drawList(stack, right, targets, targetOffset, false, x, y);
        if (sources.isEmpty()) drawCenteredString(stack, font, text(status), width / 2, top + 42 + rows * 10, 0xFFCA5E);
        else if (targets.isEmpty()) drawCenteredString(stack, font, text("none"), right + column / 2,
                top + 42 + rows * 10, 0xADC2CD);
        font.drawShadow(stack, text(familyButton.isMouseOver(x, y) ? "family_hint" : "hint"),
                left, top + 49 + rows * 20, 0xADC2CD);
        super.render(stack, x, y, partial);
        if (hovered != null) renderTooltip(stack, hovered.getName().copy().append(changes.containsKey(hovered)
                ? " → " + changes.get(hovered).getName().getString() : ""), x, y);
        if (other != null) renderTooltip(stack, other.getName(), x, y);
    }

    private Block drawList(MatrixStack stack, int start, List<Block> blocks, int offset, boolean source, int x, int y) {
        Block hovered = null;
        for (int i = 0; i < rows && i + offset < blocks.size(); i++) {
            int row = top + 42 + i * 20;
            Block block = blocks.get(offset + i);
            boolean over = x >= start && x < start + column && y >= row && y < row + 20;
            if (over) hovered = block;
            boolean chosen = block == (source ? selected : changes.getOrDefault(selected, selected));
            fill(stack, start, row, start + column, row + 19, chosen ? 0xFF225476 : over ? 0xFF344B60 : 0xFF1A2C3D);
            itemRenderer.renderAndDecorateFakeItem(new ItemStack(block), start + 2, row + 1);
            String amount = source ? counts.get(block).toString() : "";
            int end = start + column - 5 - font.width(amount);
            font.drawShadow(stack, amount, end, row + 6, 0xADC2CD);
            if (source && changes.containsKey(block)) {
                end -= 28;
                font.drawShadow(stack, "→", end, row + 6, 0x6BF5B0);
                itemRenderer.renderAndDecorateFakeItem(new ItemStack(changes.get(block)), end + 10, row + 1);
            }
            font.drawShadow(stack, font.plainSubstrByWidth(block.getName().getString(), end - start - 24),
                    start + 21, row + 6, 0xFFFFFF);
        }
        if (blocks.size() > rows) {
            int bar = top + 42 + rows * 20 * offset / blocks.size();
            fill(stack, start + column - 2, bar, start + column, bar + Math.max(2, rows * rows * 20 / blocks.size()), 0xFF5DE8FF);
        }
        return hovered;
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
