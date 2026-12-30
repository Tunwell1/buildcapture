package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.capture.CaptureExporter;
import com.tunwell.buildcapture.capture.CaptureSelection;
import com.tunwell.buildcapture.capture.StructureCatalog;
import com.tunwell.buildcapture.capture.StructureActions;
import com.tunwell.buildcapture.capture.StructureLibrary;
import com.tunwell.buildcapture.command.CaptureCommand;
import com.tunwell.buildcapture.core.LibraryView;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.datafix.codec.DatapackCodec;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.*;
import net.minecraft.world.gen.settings.DimensionGeneratorSettings;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/** Interactive checks in a disposable world. Never included in a release jar. */
@Mod.EventBusSubscriber(modid = BuildCapture.MOD_ID, value = Dist.CLIENT)
public final class ClientProbe {
    private static int step, age;
    private static volatile boolean ready;
    private static volatile Throwable serverFailure;
    private static final String save = "beta_" + System.nanoTime();
    private static final String BRIDGE = "buildcapture:beta/bridge", MOVED = "buildcapture:organized/bridge";
    private static BlockPos first, second;
    private static byte[] originalWorld, originalLibrary;
    private static final CountDownLatch scanGate = new CountDownLatch(1);
    private static volatile boolean scanHeld;

    private static void require(boolean condition, String text) {
        if (!condition) throw new AssertionError(text);
    }

    private static void setup(MinecraftServer server, UUID owner) {
        try {
            ServerPlayerEntity player = server.getPlayerList().getPlayer(owner);
            player.connection.teleport(10, 182, 10, 0, 25);
            player.abilities.flying = true;
            player.onUpdateAbilities();
            String[] names = {"bridge", "house", "tower"};
            for (int i = 0; i < names.length; i++) {
                BlockPos src = new BlockPos(-15 + i * 7, 180, 0);
                for (int x = 0; x < 5; x++) {
                    for (int z = 0; z < 3; z++) server.overworld().setBlockAndUpdate(src.offset(x, 0, z),
                            (i == 0 ? Blocks.STONE_BRICKS : i == 1 ? Blocks.SPRUCE_PLANKS : Blocks.COBBLESTONE).defaultBlockState());
                    server.overworld().setBlockAndUpdate(src.offset(x, 1, 0), Blocks.OAK_FENCE.defaultBlockState());
                    server.overworld().setBlockAndUpdate(src.offset(x, 1, 2), Blocks.OAK_FENCE.defaultBlockState());
                }
                if (i > 0) {
                    for (int y = 1; y <= i + 2; y++) {
                        for (int z = 0; z < 3; z++) {
                            server.overworld().setBlockAndUpdate(src.offset(0, y, z), Blocks.STONE_BRICKS.defaultBlockState());
                            server.overworld().setBlockAndUpdate(src.offset(4, y, z), Blocks.STONE_BRICKS.defaultBlockState());
                        }
                    }
                }
                CaptureSelection.setBounds(player, src, src.offset(4, i + 2, 2));
                require(CaptureCommand.save(player.createCommandSourceStack(), "beta/" + names[i]) == 1, "save fixture");
            }
            ResourceLocation id = new ResourceLocation(BRIDGE);
            originalWorld = Files.readAllBytes(CaptureExporter.datapackPath(server, id));
            originalLibrary = Files.readAllBytes(StructureLibrary.path(id));
            ready = true;
        } catch (Throwable failure) {
            serverFailure = failure;
        }
    }

    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    @SuppressWarnings("unchecked")
    private static List<StructureCatalog.Entry> rows(Minecraft mc) throws Exception {
        return (List<StructureCatalog.Entry>) field(mc.screen, "rows");
    }

    private static void choose(Minecraft mc, String id) throws Exception {
        List<StructureCatalog.Entry> rows = rows(mc);
        int index = -1;
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).name().equals(id)) index = i;
        require(index >= 0, "visible build " + id);
        int columns = (Integer) field(mc.screen, "columns"), w = (Integer) field(mc.screen, "listWidth");
        int cell = (Integer) field(mc.screen, "cellHeight");
        mc.screen.mouseClicked((Integer) field(mc.screen, "listLeft") + index % columns * w / columns + 15,
                (Integer) field(mc.screen, "listTop") + index / columns * cell + 12, 0);
    }

    private static Button button(Minecraft mc, String text) {
        for (Object child : mc.screen.children()) if (child instanceof Button) {
            Button button = (Button) child;
            if (button.getMessage().getString().equals(text)) return button;
        }
        throw new AssertionError("Missing button: " + text);
    }

    private static void clickText(Minecraft mc, String text) {
        Button button = button(mc, text);
        require(button.active, "enabled button " + text);
        mc.screen.mouseClicked(button.x + 3, button.y + 3, 0);
    }

    private static void click(Minecraft mc, String key, Object... args) {
        clickText(mc, new TranslationTextComponent(key, args).getString());
    }

    private static void shot(Minecraft mc, String name) throws Exception {
        try (NativeImage image = ScreenShotHelper.takeScreenshot(0, 0, mc.getMainRenderTarget())) {
            image.writeToFile(Paths.get(name + ".png"));
        }
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (!Boolean.getBoolean("buildcapture.clientProbe") || event.phase != TickEvent.Phase.END || step < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || ++age < 12) return;
        try {
            require(Paths.get("").toAbsolutePath().endsWith(Paths.get("client-checks", "run")), "isolated client directory");
            if (serverFailure != null) throw new AssertionError("Server setup", serverFailure);
            require(age < 600, "timeout at step " + step);
            MinecraftServer server = mc.getSingleplayerServer();
            switch (step) {
                case 0:
                    if (!(mc.screen instanceof MainMenuScreen)) return;
                    DynamicRegistries.Impl reg = DynamicRegistries.builtin();
                    mc.createLevel(save, new WorldSettings("Beta checks", GameType.CREATIVE, false, Difficulty.PEACEFUL,
                            true, new GameRules(), DatapackCodec.DEFAULT), reg, DimensionGeneratorSettings.demoSettings(reg));
                    break;
                case 1:
                    if (mc.player == null || mc.screen != null) return;
                    UUID owner = mc.player.getUUID();
                    server.execute(() -> setup(server, owner));
                    break;
                case 2:
                    if (!ready) return;
                    BrowserPreferences.activate();
                    BrowserPreferences.favorites.clear();
                    BrowserPreferences.folder = "";
                    BrowserPreferences.sort = LibraryView.Sort.NAME;
                    BrowserPreferences.favoritesOnly = false;
                    BrowserPreferences.grid = true;
                    BrowserPreferences.save();
                    mc.gui.getChat().clearMessages(true);
                    CaptureScreen.open();
                    break;
                case 3:
                    if (ClientStructureList.entries().size() != 3 || age < 50) return;
                    choose(mc, BRIDGE);
                    break;
                case 4: clickText(mc, "☆"); choose(mc, "buildcapture:beta/tower"); break;
                case 5: clickText(mc, "☆"); click(mc, "buildcapture.browser.all"); break;
                case 6:
                    require(rows(mc).size() == 2 && BrowserPreferences.favorites.size() == 2, "favorites filter");
                    click(mc, "buildcapture.browser.sort.name");
                    break;
                case 7:
                    require(rows(mc).get(0).name().equals("buildcapture:beta/tower"), "reverse sorting");
                    choose(mc, BRIDGE);
                    break;
                case 8:
                    shot(mc, "favorites-en");
                    click(mc, "buildcapture.browser.rename");
                    break;
                case 9: {
                    require(mc.screen instanceof RenameStructureScreen, "rename screen");
                    TextFieldWidget name = (TextFieldWidget) field(mc.screen, "name");
                    Button apply = (Button) field(mc.screen, "apply");
                    require(!apply.active, "same-name disabled");
                    name.setValue("buildcapture:../escape"); require(!apply.active, "traversal disabled");
                    name.setValue("buildcapture:beta/tower"); require(!apply.active, "existing destination disabled");
                    name.setValue(MOVED); require(apply.active, "new folder allowed");
                    step = 90; age = 0; return;
                }
                case 90:
                    shot(mc, "rename-en");
                    mc.screen.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
                    step = 10; age = 0; return;
                case 10:
                    if (ClientStructureList.entries().stream().noneMatch(entry -> entry.name().equals(MOVED))) return;
                    require(!BrowserPreferences.favorites.contains(BRIDGE) && BrowserPreferences.favorites.contains(MOVED), "favorite follows successful rename");
                    require(MOVED.equals(field(mc.screen, "selectedId")), "selection follows rename");
                    ResourceLocation moved = new ResourceLocation(MOVED);
                    require(Arrays.equals(originalWorld, Files.readAllBytes(CaptureExporter.datapackPath(server, moved)))
                            && Arrays.equals(originalLibrary, Files.readAllBytes(StructureLibrary.path(moved))), "rename leaves NBT byte-identical");
                    click(mc, "buildcapture.browser.folders");
                    break;
                case 11:
                    shot(mc, "folders-en");
                    for (Object child : new ArrayList<>(mc.screen.children())) if (child instanceof Button) {
                        Button b = (Button) child;
                        if (b.getMessage().getString().startsWith("buildcapture:organized/")) {
                            mc.screen.mouseClicked(b.x + 4, b.y + 4, 0); break;
                        }
                    }
                    require(mc.screen instanceof CaptureScreen, "folder chosen");
                    break;
                case 12:
                    require(rows(mc).size() == 1 && rows(mc).get(0).name().equals(MOVED), "folder plus favorites filter");
                    shot(mc, "organized-en");
                    BrowserPreferences.reset(); BrowserPreferences.activate();
                    require(BrowserPreferences.favorites.size() == 2 && BrowserPreferences.favoritesOnly
                            && BrowserPreferences.sort == LibraryView.Sort.NAME_REVERSE
                            && BrowserPreferences.folder.equals("buildcapture:organized/"), "preferences reload from local file");
                    ((CaptureScreen) mc.screen).chooseFolder("");
                    mc.setScreen(null); CaptureScreen.open();
                    break;
                case 13:
                    click(mc, "buildcapture.browser.favorites");
                    click(mc, "buildcapture.capture.gui.list_view");
                    break;
                case 14:
                    require(rows(mc).size() == 3 && !BrowserPreferences.grid, "list with all builds");
                    shot(mc, "list-en");
                    mc.screen.init(mc, 320, 240);
                    break;
                case 15:
                    shot(mc, "small-en");
                    mc.screen.init(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
                    choose(mc, MOVED);
                    break;
                case 16: click(mc, "buildcapture.capture.gui.place"); break;
                case 17:
                    if (PlacementPreview.ghost() == null || PreviewSurvey.impact() == null) return;
                    first = PlacementPreview.origin(); PlacementPreview.confirm();
                    break;
                case 18:
                    if (PlacementPreview.active()) return;
                    CaptureScreen.open();
                    break;
                case 19:
                    if (ClientStructureList.undoDepth() != 1) return;
                    choose(mc, MOVED);
                    break;
                case 20: click(mc, "buildcapture.capture.gui.place"); break;
                case 21:
                    if (PlacementPreview.ghost() == null) return;
                    PlacementPreview.move(7, 0, 0);
                    second = PlacementPreview.origin();
                    break;
                case 22:
                    if (PreviewSurvey.impact() == null) return;
                    PlacementPreview.confirm();
                    break;
                case 23:
                    if (PlacementPreview.active()) return;
                    CaptureScreen.open();
                    break;
                case 24:
                    if (ClientStructureList.undoDepth() != 2) return;
                    shot(mc, "undo-en"); click(mc, "buildcapture.browser.undo", 2);
                    break;
                case 25:
                    if (ClientStructureList.undoDepth() != 1 || !mc.level.getBlockState(second).isAir()) return;
                    require(mc.level.getBlockState(first).is(Blocks.STONE_BRICKS), "first paste survives second undo");
                    click(mc, "buildcapture.browser.undo", 1);
                    break;
                case 26:
                    if (ClientStructureList.undoDepth() != 0 || !mc.level.getBlockState(first).isAir()) return;
                    mc.options.languageCode = "ru_ru";
                    mc.getLanguageManager().setSelected(mc.getLanguageManager().getLanguage("ru_ru"));
                    mc.reloadResourcePacks();
                    break;
                case 27:
                    mc.setScreen(null); CaptureScreen.open(); choose(mc, MOVED);
                    break;
                case 28:
                    shot(mc, "library-ru"); click(mc, "buildcapture.browser.rename");
                    break;
                case 29: shot(mc, "rename-ru"); mc.screen.onClose(); break;
                case 30:
                    mc.options.languageCode = "en_us";
                    mc.getLanguageManager().setSelected(mc.getLanguageManager().getLanguage("en_us"));
                    mc.reloadResourcePacks();
                    break;
                case 31: {
                    // Hold a catalog worker across shutdown: an old server's
                    // queued request must not block the same UUID after reload.
                    Field worker = StructureActions.class.getDeclaredField("SCAN_EXECUTOR");
                    worker.setAccessible(true);
                    ((ExecutorService) worker.get(null)).execute(() -> {
                        try { scanGate.await(60, TimeUnit.SECONDS); }
                        catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
                    });
                    UUID player = mc.player.getUUID();
                    server.execute(() -> { StructureActions.sendList(server.getPlayerList().getPlayer(player)); scanHeld = true; });
                    step = 91; age = 0; return;
                }
                case 91:
                    if (!scanHeld) return;
                    mc.level.disconnect(); mc.clearLevel(); mc.setScreen(new MainMenuScreen());
                    step = 32; age = 0; return;
                case 32:
                    if (!(mc.screen instanceof MainMenuScreen)) return;
                    require(ClientStructureList.entries().isEmpty() && BrowserPreferences.favorites.isEmpty(), "disconnect clears live server state");
                    mc.loadLevel(save);
                    break;
                case 33:
                    if (mc.player == null || mc.screen != null) return;
                    CaptureScreen.open();
                    scanGate.countDown();
                    break;
                case 34:
                    if (ClientStructureList.entries().size() != 3) return;
                    require(BrowserPreferences.favorites.contains(MOVED) && BrowserPreferences.favorites.size() == 2
                            && !BrowserPreferences.grid && !BrowserPreferences.favoritesOnly, "browser choices survive reconnect");
                    choose(mc, MOVED);
                    break;
                case 35:
                    shot(mc, "final-en");
                    BuildCapture.LOGGER.info("CLIENT BETA PASS: favorites, recursive folders, stable sorting, rename validation, byte-identical files, preferences, two network placements, two undo steps, small UI, English/Russian, disconnect and world reload with an old catalog request still queued");
                    step = -1; mc.stop(); return;
            }
            BuildCapture.LOGGER.info("CLIENT BETA step {}", step++);
            age = 0;
        } catch (Throwable failure) {
            scanGate.countDown();
            BuildCapture.LOGGER.error("CLIENT BETA FAIL step " + step, failure);
            try { shot(mc, "failure"); } catch (Exception ignored) { }
            step = -1;
            mc.stop();
        }
    }
}
