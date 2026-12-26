package com.tunwell.buildcapture.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.tunwell.buildcapture.network.ModNetwork;
import com.tunwell.buildcapture.network.StructureActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;

import java.util.List;

/** Browse both backup folders; only a server-generated version token goes back. */
public final class HistoryScreen extends Screen {
    private final CaptureScreen parent;
    private final String id;
    private final List<String> world;
    private final List<String> library;
    private boolean showLibrary;
    private int offset;
    private int pageSize;
    private String selected;

    HistoryScreen(CaptureScreen parent, String id, List<String> world, List<String> library) {
        super(label("history"));
        this.parent = parent;
        this.id = id;
        this.world = world;
        this.library = library;
        showLibrary = world.isEmpty() && !library.isEmpty();
    }

    public static void receive(String id, List<String> world, List<String> library) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof CaptureScreen) {
            ((CaptureScreen) screen).showHistory(id, world, library);
        }
    }

    private static TranslationTextComponent label(String key) {
        return new TranslationTextComponent("buildcapture.capture.gui." + key);
    }

    private List<String> versions() {
        return showLibrary ? library : world;
    }

    @Override
    protected void init() {
        pageSize = Math.max(1, Math.min(10, (height - 112) / 20));
        offset = Math.min(offset, Math.max(0, versions().size() - pageSize));
        int left = width / 2 - 136;
        int top = height / 2 - pageSize * 10 - 20;
        addButton(new Button(left, top, 134, 18, label("world_tab").append(" (" + world.size() + ")"),
                b -> tab(false))).active = showLibrary;
        addButton(new Button(left + 138, top, 134, 18, label("library_tab").append(" (" + library.size() + ")"),
                b -> tab(true))).active = !showLibrary;
        for (int row = 0; row < pageSize && offset + row < versions().size(); row++) {
            String token = versions().get(offset + row);
            String date = token.substring(1, 5) + "-" + token.substring(5, 7) + "-" + token.substring(7, 9)
                    + "   " + token.substring(10, 12) + ":" + token.substring(12, 14) + ":"
                    + token.substring(14, 16) + "." + token.substring(17);
            String text = (token.equals(selected) ? ">  " : "") + date;
            addButton(new Button(left, top + 22 + row * 20, 272, 18, new StringTextComponent(text), b -> {
                selected = token;
                init(minecraft, width, height);
            }));
        }
        int bottom = top + 26 + pageSize * 20;
        addButton(new Button(left, bottom, 26, 18, new StringTextComponent("<"), b -> scroll(-pageSize)))
                .active = offset > 0;
        addButton(new Button(left + 30, bottom, 26, 18, new StringTextComponent(">"), b -> scroll(pageSize)))
                .active = offset + pageSize < versions().size();
        addButton(new Button(left + 60, bottom, 124, 18, label("restore"), b -> {
            ModNetwork.CHANNEL.sendToServer(StructureActionPacket.restore(id, selected));
            onClose();
        })).active = selected != null;
        addButton(new Button(left + 188, bottom, 84, 18, label("cancel"), b -> onClose()));
    }

    private void tab(boolean library) {
        showLibrary = library;
        offset = 0;
        selected = null;
        init(minecraft, width, height);
    }

    private void scroll(int delta) {
        offset = Math.max(0, offset + delta);
        selected = null;
        init(minecraft, width, height);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        scroll(-(int) Math.signum(delta));
        return true;
    }

    @Override
    public void render(MatrixStack stack, int x, int y, float partialTicks) {
        renderBackground(stack);
        int top = height / 2 - pageSize * 10 - 20;
        drawCenteredString(stack, font, font.plainSubstrByWidth(title.getString() + ": " + id, 280),
                width / 2, top - 15, 0xFFFFFF);
        if (versions().isEmpty()) {
            drawCenteredString(stack, font, label("no_versions"), width / 2, top + 26, 0xAAAAAA);
        }
        super.render(stack, x, y, partialTicks);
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
