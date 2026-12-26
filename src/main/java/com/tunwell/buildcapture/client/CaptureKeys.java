package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.BuildCapture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

/**
 * In-world keys for capture work. Every binding here can be changed under
 * Controls, including key combinations: Forge captures the modifier that is
 * held when the new key is pressed, so "Ctrl+R" or "Alt+Up" are valid bindings.
 *
 * <p>{@link #FACE_EDIT} and {@link #WHEEL_VERTICAL} are hold keys: they do not
 * do anything on their own, they change what the mouse does. The scroll wheel
 * itself cannot be bound by Minecraft, so the wheel's second function is the
 * modifier that must be held while scrolling.</p>
 *
 * <p>The corner and save keys exist so the usual flow does not need the chat
 * window at all. They all go through the same server-side code as the
 * {@code /capture} commands, so the messages and checks are identical.</p>
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = BuildCapture.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CaptureKeys {
    private static final String CATEGORY = "key.buildcapture.capture";

    public static final KeyBinding FACE_EDIT = new KeyBinding(
            "key.buildcapture.capture_face_edit", GLFW.GLFW_KEY_LEFT_ALT, CATEGORY);
    public static final KeyBinding MENU = new KeyBinding(
            "key.buildcapture.capture_menu", GLFW.GLFW_KEY_C, CATEGORY);
    public static final KeyBinding CORNER1 = new KeyBinding(
            "key.buildcapture.corner1", GLFW.GLFW_KEY_LEFT_BRACKET, CATEGORY);
    public static final KeyBinding CORNER2 = new KeyBinding(
            "key.buildcapture.corner2", GLFW.GLFW_KEY_RIGHT_BRACKET, CATEGORY);
    public static final KeyBinding SAVE = new KeyBinding(
            "key.buildcapture.save", GLFW.GLFW_KEY_ENTER, CATEGORY);

    // Placement preview. These are separate bindings rather than raw key codes so
    // the whole control scheme is visible and rebindable under Controls.
    public static final KeyBinding PREVIEW_ROTATE = new KeyBinding(
            "key.buildcapture.preview_rotate", GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyBinding PREVIEW_MIRROR = new KeyBinding(
            "key.buildcapture.preview_mirror", GLFW.GLFW_KEY_M, CATEGORY);
    public static final KeyBinding PREVIEW_SNAP = new KeyBinding(
            "key.buildcapture.preview_snap", GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyBinding PREVIEW_ANCHOR = new KeyBinding(
            "key.buildcapture.preview_anchor", GLFW.GLFW_KEY_H, CATEGORY);
    public static final KeyBinding PREVIEW_AIR = new KeyBinding(
            "key.buildcapture.preview_air", GLFW.GLFW_KEY_J, CATEGORY);
    public static final KeyBinding PREVIEW_REPEAT = new KeyBinding(
            "key.buildcapture.preview_repeat", GLFW.GLFW_KEY_K, CATEGORY);
    public static final KeyBinding PREVIEW_ADJACENT = new KeyBinding(
            "key.buildcapture.preview_adjacent", GLFW.GLFW_KEY_Y, CATEGORY);
    public static final KeyBinding PREVIEW_TILE = new KeyBinding(
            "key.buildcapture.preview_tile", GLFW.GLFW_KEY_U, CATEGORY);
    public static final KeyBinding PREVIEW_FORWARD = new KeyBinding(
            "key.buildcapture.preview_forward", GLFW.GLFW_KEY_UP, CATEGORY);
    public static final KeyBinding PREVIEW_BACK = new KeyBinding(
            "key.buildcapture.preview_back", GLFW.GLFW_KEY_DOWN, CATEGORY);
    public static final KeyBinding PREVIEW_LEFT = new KeyBinding(
            "key.buildcapture.preview_left", GLFW.GLFW_KEY_LEFT, CATEGORY);
    public static final KeyBinding PREVIEW_RIGHT = new KeyBinding(
            "key.buildcapture.preview_right", GLFW.GLFW_KEY_RIGHT, CATEGORY);
    public static final KeyBinding PREVIEW_UP = new KeyBinding(
            "key.buildcapture.preview_up", GLFW.GLFW_KEY_PAGE_UP, CATEGORY);
    public static final KeyBinding PREVIEW_DOWN = new KeyBinding(
            "key.buildcapture.preview_down", GLFW.GLFW_KEY_PAGE_DOWN, CATEGORY);

    // Hold modifier for the wheel's vertical move. V stands for vertical and is
    // free in vanilla: Ctrl is sprint, Shift is sneak and Alt already turns the
    // preview, so every obvious modifier was already spoken for.
    public static final KeyBinding WHEEL_VERTICAL = new KeyBinding(
            "key.buildcapture.wheel_vertical", GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyBinding BLUEPRINT = new KeyBinding(
            "key.buildcapture.blueprint", GLFW.GLFW_KEY_B, CATEGORY);
    public static final KeyBinding AUTO_LAYER = new KeyBinding(
            "key.buildcapture.auto_layer", GLFW.GLFW_KEY_HOME, CATEGORY);

    private CaptureKeys() {
    }

    /** GLFW may name a letter in the active input language (e.g. П for G).
     * Keep Latin layouts such as AZERTY, and fall back to the physical letter
     * on non-Latin layouts. Forge still formats any bound modifier. */
    static ITextComponent label(KeyBinding binding) {
        InputMappings.Input input = binding.getKey();
        int code = input.getValue();
        if (input.getType() != InputMappings.Type.KEYSYM || code < GLFW.GLFW_KEY_A || code > GLFW.GLFW_KEY_Z) {
            return binding.getTranslatedKeyMessage();
        }
        String name = input.getDisplayName().getString();
        char local = name.length() == 1 ? Character.toUpperCase(name.charAt(0)) : 0;
        char letter = local >= 'A' && local <= 'Z' ? local : (char) code;
        return binding.getKeyModifier().getCombinedName(input, () -> new StringTextComponent(String.valueOf(letter)));
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ClientRegistry.registerKeyBinding(FACE_EDIT);
            ClientRegistry.registerKeyBinding(MENU);
            ClientRegistry.registerKeyBinding(CORNER1);
            ClientRegistry.registerKeyBinding(CORNER2);
            ClientRegistry.registerKeyBinding(SAVE);
            ClientRegistry.registerKeyBinding(PREVIEW_ROTATE);
            ClientRegistry.registerKeyBinding(PREVIEW_MIRROR);
            ClientRegistry.registerKeyBinding(PREVIEW_SNAP);
            ClientRegistry.registerKeyBinding(PREVIEW_ANCHOR);
            ClientRegistry.registerKeyBinding(PREVIEW_AIR);
            ClientRegistry.registerKeyBinding(PREVIEW_REPEAT);
            ClientRegistry.registerKeyBinding(PREVIEW_ADJACENT);
            ClientRegistry.registerKeyBinding(PREVIEW_TILE);
            ClientRegistry.registerKeyBinding(PREVIEW_FORWARD);
            ClientRegistry.registerKeyBinding(PREVIEW_BACK);
            ClientRegistry.registerKeyBinding(PREVIEW_LEFT);
            ClientRegistry.registerKeyBinding(PREVIEW_RIGHT);
            ClientRegistry.registerKeyBinding(PREVIEW_UP);
            ClientRegistry.registerKeyBinding(PREVIEW_DOWN);
            ClientRegistry.registerKeyBinding(WHEEL_VERTICAL);
            ClientRegistry.registerKeyBinding(BLUEPRINT);
            ClientRegistry.registerKeyBinding(AUTO_LAYER);
            moveWheelOffSprint();
            ClientDropHandler.install();
        });
    }

    /**
     * Players who already ran 1.1.7 have the old Left Ctrl default written into
     * options.txt, so a changed default alone would not free their sprint key.
     */
    private static void moveWheelOffSprint() {
        Minecraft minecraft = Minecraft.getInstance();
        InputMappings.Input bound = WHEEL_VERTICAL.getKey();
        if (minecraft == null || bound.getType() != InputMappings.Type.KEYSYM
                || bound.getValue() != GLFW.GLFW_KEY_LEFT_CONTROL) {
            return;
        }
        WHEEL_VERTICAL.setKey(InputMappings.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_V));
        minecraft.options.save();
    }
}
