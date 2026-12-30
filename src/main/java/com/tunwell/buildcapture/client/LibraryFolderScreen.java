package com.tunwell.buildcapture.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.tunwell.buildcapture.core.LibraryView;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;
import java.util.stream.Collectors;

/** Namespace and recursive folder picker. Empty folders need no metadata. */
@OnlyIn(Dist.CLIENT)
final class LibraryFolderScreen extends Screen {
    private final CaptureScreen parent;
    private final List<String> folders;
    private int scroll, visible;

    LibraryFolderScreen(CaptureScreen parent) {
        super(new TranslationTextComponent("buildcapture.browser.folders"));
        this.parent = parent;
        folders = LibraryView.folders(ClientStructureList.entries().stream()
                .map(entry -> entry.id().toString()).collect(Collectors.toList()));
        folders.add(0, "");
    }

    @Override protected void init() {
        buttons.clear();
        children.clear();
        int w = Math.min(400, width - 16), x = (width - w) / 2;
        visible = Math.max(1, (height - 98) / 20);
        scroll = Math.max(0, Math.min(scroll, folders.size() - visible));
        for (int row = 0; row < visible && row + scroll < folders.size(); row++) {
            String folder = folders.get(row + scroll);
            long count = ClientStructureList.entries().stream().filter(entry -> entry.name().startsWith(folder)).count();
            String label = folder.isEmpty() ? new TranslationTextComponent("buildcapture.browser.all_folders").getString() : folder;
            label = (folder.equals(BrowserPreferences.folder) ? "> " : "") + label;
            addButton(new Button(x, 34 + row * 20, w, 18,
                    new StringTextComponent(font.plainSubstrByWidth(label, w - 55) + " (" + count + ")"),
                    button -> { parent.chooseFolder(folder); onClose(); }));
        }
        addButton(new Button(width / 2 - 50, height - 28, 100, 20,
                new TranslationTextComponent("buildcapture.plan.back"), button -> onClose()));
    }

    @Override public boolean mouseScrolled(double x, double y, double delta) {
        scroll -= (int) Math.signum(delta);
        init();
        return true;
    }

    @Override public void render(MatrixStack stack, int mouseX, int mouseY, float partialTicks) {
        renderBackground(stack);
        drawCenteredString(stack, font, title, width / 2, 14, 0x5DE8FF);
        super.render(stack, mouseX, mouseY, partialTicks);
        int w = Math.min(400, width - 16);
        font.drawWordWrap(new TranslationTextComponent("buildcapture.browser.folder_hint"),
                (width - w) / 2, height - 60, w, 0xA0A0A0);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
