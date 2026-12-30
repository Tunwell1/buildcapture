package com.tunwell.buildcapture.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.tunwell.buildcapture.capture.CaptureExporter;
import com.tunwell.buildcapture.network.ModNetwork;
import com.tunwell.buildcapture.network.StructureActionPacket;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.glfw.GLFW;

@OnlyIn(Dist.CLIENT)
final class RenameStructureScreen extends Screen {
    private final CaptureScreen parent;
    private final String from;
    private TextFieldWidget name;
    private Button apply;
    private String value;

    RenameStructureScreen(CaptureScreen parent, String from) {
        super(new TranslationTextComponent("buildcapture.browser.rename_title"));
        this.parent = parent;
        this.from = from;
        this.value = from;
    }

    @Override protected void init() {
        int w = Math.min(400, width - 16), x = (width - w) / 2, y = height / 2;
        name = new TextFieldWidget(font, x, y - 23, w, 20, title);
        name.setMaxLength(256);
        name.setValue(value);
        name.setResponder(text -> { value = text; update(); });
        addButton(name);
        apply = addButton(new Button(x, y + 49, (w - 4) / 2, 20,
                new TranslationTextComponent("buildcapture.browser.rename"), button -> rename()));
        addButton(new Button(x + (w + 4) / 2, y + 49, (w - 4) / 2, 20,
                new TranslationTextComponent("buildcapture.capture.gui.cancel"), button -> onClose()));
        setInitialFocus(name);
        update();
    }

    private ResourceLocation destination() {
        String text = value.trim();
        return ResourceLocation.tryParse(text.contains(":") ? text : "buildcapture:" + text);
    }

    private void update() {
        ResourceLocation target = destination();
        if (apply == null) return;
        apply.active = target != null && CaptureExporter.isSafeId(target) && !from.equals(target.toString())
                && target.toString().length() <= 256
                && ClientStructureList.entries().stream().noneMatch(entry -> entry.id().equals(target));
    }

    private void rename() {
        if (!apply.active) return;
        ModNetwork.CHANNEL.sendToServer(StructureActionPacket.rename(from, destination().toString()));
        onClose();
    }

    @Override public void tick() { name.tick(); }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { rename(); return true; }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override public void render(MatrixStack stack, int mouseX, int mouseY, float partialTicks) {
        renderBackground(stack);
        int y = height / 2, w = Math.min(400, width - 16), x = (width - w) / 2;
        drawCenteredString(stack, font, title, width / 2, y - 66, 0x5DE8FF);
        drawCenteredString(stack, font, font.plainSubstrByWidth(from, w), width / 2, y - 45, 0xA0A0A0);
        font.drawWordWrap(new TranslationTextComponent("buildcapture.browser.rename_hint"), x, y + 4, w, 0xA0A0A0);
        super.render(stack, mouseX, mouseY, partialTicks);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
