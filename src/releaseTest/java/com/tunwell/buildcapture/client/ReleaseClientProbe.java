package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.capture.*;
import com.tunwell.buildcapture.network.ModNetwork;
import com.tunwell.buildcapture.network.StructureActionPacket;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.client.gui.screen.ConnectingScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.*;
import java.util.Collections;

/** Independent real client; synchronization uses ordinary server chat, actions use production packets. */
@Mod.EventBusSubscriber(modid = BuildCapture.MOD_ID, value = Dist.CLIENT)
public final class ReleaseClientProbe {
    private static int phase = -1, handled = -1, action = -1, age, reconnect;
    private static boolean connected;
    private static final java.util.List<Long> frames = new java.util.ArrayList<>();
    private static long lastFrame;
    private static final String OLD = "buildcapture:network/tile", NEW = "buildcapture:network/moved";
    private static final BlockPos AT = new BlockPos(10, 180, 10);
    private static boolean enabled() { return Boolean.getBoolean("buildcapture.releaseClient"); }
    private static boolean alice(Minecraft mc) { return mc.getUser().getName().equals("ProbeAlice"); }

    @SubscribeEvent public static void chat(ClientChatReceivedEvent event) {
        if (!enabled()) return;
        String text = event.getMessage().getString();
        if (text.startsWith("RELEASE_PHASE ")) {
            phase = Integer.parseInt(text.substring(14)); age = 0;
        }
    }

    private static void connect(Minecraft mc) {
        String address = System.getProperty("buildcapture.releaseAddress");
        mc.setScreen(new ConnectingScreen(new MainMenuScreen(), mc,
                new ServerData("Release checks", address, false)));
    }

    private static void ack(Minecraft mc) {
        mc.player.chat("/releasecheck " + phase);
        handled = phase;
    }

    private static void require(boolean pass, String message) { if (!pass) throw new AssertionError(message); }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (!enabled() || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null) return;
        try {
            if (!connected) {
                if (!(mc.screen instanceof MainMenuScreen)) return;
                connected = true; connect(mc); return;
            }
            if (phase < 0 || handled == phase) return;
            require(++age < 3000, "client timeout " + phase);
            if (age < 20 || mc.player == null || mc.level == null) return;
            boolean first = action != phase;
            action = phase;
            switch (phase) {
                case 1:
                    if (first) ModNetwork.CHANNEL.sendToServer(StructureActionPacket.list());
                    if (ClientStructureList.entries().stream().noneMatch(e -> e.name().equals(OLD))) return;
                    BrowserPreferences.activate(); BrowserPreferences.favorites.add(OLD); BrowserPreferences.save();
                    ack(mc); break;
                case 2:
                    if (alice(mc) && first) ModNetwork.CHANNEL.sendToServer(StructureActionPacket.rename(OLD, NEW));
                    if (ClientStructureList.entries().stream().noneMatch(e -> e.name().equals(NEW))) return;
                    require(BrowserPreferences.favorites.contains(NEW) && !BrowserPreferences.favorites.contains(OLD), "connected favorites migrate");
                    ack(mc); break;
                case 3:
                case 8:
                    if (alice(mc) && first) ModNetwork.CHANNEL.sendToServer(StructureActionPacket.place(NEW,
                            new PlacementRequest(PlacementTransform.IDENTITY, AT, PlacementMode.SKIP_AIR,
                                    Collections.emptyMap(), false, false), phase));
                    if (!mc.level.getBlockState(AT).is(Blocks.GOLD_BLOCK)) return;
                    ack(mc); break;
                case 14: {
                    BlockPos unloaded = new BlockPos(520, 180, 520);
                    if (!mc.level.hasChunkAt(unloaded)) { action = -1; return; }
                    if (alice(mc) && first) ModNetwork.CHANNEL.sendToServer(StructureActionPacket.place(NEW,
                            new PlacementRequest(PlacementTransform.IDENTITY, unloaded, PlacementMode.SKIP_AIR,
                                    Collections.emptyMap(), false, false), phase));
                    if (!mc.level.getBlockState(unloaded).is(Blocks.GOLD_BLOCK)) return;
                    ack(mc); break;
                }
                case 4:
                    if (!alice(mc) && first) ModNetwork.CHANNEL.sendToServer(StructureActionPacket.unplace());
                    if (age < 40) return;
                    require(mc.level.getBlockState(AT).is(Blocks.GOLD_BLOCK), "Bob cannot undo Alice");
                    ack(mc); break;
                case 5:
                    if (!alice(mc) && first) mc.player.chat("/setblock 10 180 10 minecraft:bricks");
                    if (age == 35 && alice(mc)) ModNetwork.CHANNEL.sendToServer(StructureActionPacket.unplace());
                    if (age < 55) return;
                    require(mc.level.getBlockState(AT).is(Blocks.BRICKS), "conflicted undo preserves later player edit");
                    ack(mc); break;
                case 6:
                case 10:
                    if (alice(mc) && first) ModNetwork.CHANNEL.sendToServer(StructureActionPacket.unplace());
                    if (!mc.level.getBlockState(AT).isAir()) return;
                    ack(mc); break;
                case 7:
                    if (alice(mc) && first) ModNetwork.CHANNEL.sendToServer(StructureActionPacket.rename(NEW, "buildcapture:forbidden"));
                    if (age < 45) return;
                    ack(mc); break;
                case 9:
                case 15:
                    if (alice(mc) && first) ModNetwork.CHANNEL.sendToServer(StructureActionPacket.unplace());
                    if (age < 40) return;
                    ack(mc); break;
                case 16:
                    BlockPos unloaded = new BlockPos(520, 180, 520);
                    if (!mc.level.hasChunkAt(unloaded)) { action = -1; return; }
                    if (alice(mc) && first) ModNetwork.CHANNEL.sendToServer(StructureActionPacket.unplace());
                    if (!mc.level.getBlockState(unloaded).isAir()) return;
                    ack(mc); break;
                case 11:
                    if (alice(mc)) {
                        if (reconnect == 0) {
                            reconnect = 1; mc.level.disconnect(); mc.clearLevel(); mc.setScreen(new MainMenuScreen()); return;
                        }
                    }
                    ack(mc); break;
                case 12:
                    if (first) {
                        BrowserPreferences.activate();
                        ModNetwork.CHANNEL.sendToServer(StructureActionPacket.list());
                    }
                    if (ClientStructureList.entries().stream().noneMatch(e -> e.name().equals(NEW))) return;
                    require(BrowserPreferences.favorites.contains(NEW), "server-address preferences persist");
                    ack(mc); break;
                case 13:
                    if (first) ModNetwork.CHANNEL.sendToServer(StructureActionPacket.list());
                    if (ClientStructureList.entries().size() < 1003) return;
                    if (PlacementPreview.id() == null) {
                        StructureCatalog.Entry dense = ClientStructureList.entries().stream()
                                .filter(e -> e.name().equals("buildcapture:stress/dense")).findFirst().get();
                        PlacementPreview.start(dense, 0, PlacementMode.SKIP_AIR, false, Collections.emptyMap());
                    }
                    if (PlacementPreview.ghost() == null || age < 160 || frames.size() < 60) return;
                    require(PlacementPreview.ghost().blockCount() == 150000, "near-limit preview transferred");
                    BuildCapture.LOGGER.info("RELEASE CLIENT PASS {}: phase={}, visible={}, previewBlocks={}",
                            mc.getUser().getName(), phase, ClientStructureList.entries().size(), PlacementPreview.ghost().blockCount());
                    Collections.sort(frames);
                    require(frames.size() >= 10, "preview render samples");
                    BuildCapture.LOGGER.info("RELEASE RENDER {}: samples={} frameP50Ms={} frameP95Ms={} heapMaxMiB={}",
                            mc.getUser().getName(), frames.size(), frames.get(frames.size()/2)/1_000_000.0,
                            frames.get(frames.size()*95/100)/1_000_000.0, Runtime.getRuntime().maxMemory()/1048576);
                    ack(mc);
                    Files.write(Paths.get("passed.txt"), Collections.singletonList("PASS"));
                    mc.stop();
                    break;
            }
        } catch (Throwable failure) {
            BuildCapture.LOGGER.error("RELEASE CLIENT FAIL " + phase, failure); handled = phase;
            mc.stop();
        }
    }

    @SubscribeEvent public static void render(TickEvent.RenderTickEvent event) {
        if (!enabled() || event.phase != TickEvent.Phase.END || phase != 13 || PlacementPreview.ghost() == null) return;
        long now = System.nanoTime();
        if (lastFrame != 0 && frames.size() < 2000) frames.add(now-lastFrame);
        lastFrame = now;
    }

    @SubscribeEvent public static void reconnect(TickEvent.ClientTickEvent event) {
        if (!enabled() || event.phase != TickEvent.Phase.END || reconnect != 1) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof MainMenuScreen && mc.player == null) { reconnect = 2; connect(mc); }
    }
}
