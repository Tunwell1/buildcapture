package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.client.gui.screen.ConnectingScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.Collections;
import java.util.Locale;

/** Compiled once, then copied next to actual alpha.5 classes, not a production protocol override. */
@Mod.EventBusSubscriber(modid = BuildCapture.MOD_ID, value = Dist.CLIENT)
public final class OldPeerProbe {
    private static int phase, age;

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (!Boolean.getBoolean("buildcapture.oldPeer") || event.phase != TickEvent.Phase.END || phase < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null) return;
        try {
            if (++age > 1800) throw new AssertionError("old-peer timeout");
            if (phase == 0 && mc.screen instanceof MainMenuScreen) {
                Field protocol = ModNetwork.class.getDeclaredField("PROTOCOL"); protocol.setAccessible(true);
                if (!"12".equals(protocol.get(null))) throw new AssertionError("Not an actual protocol-12 peer");
                mc.setScreen(new ConnectingScreen(new MainMenuScreen(), mc,
                        new ServerData("Expected version rejection", System.getProperty("buildcapture.releaseAddress"), false)));
                phase = 1;
            } else if (phase == 1 && mc.screen instanceof DisconnectedScreen) {
                StringBuilder reason = new StringBuilder();
                for (Field field : DisconnectedScreen.class.getDeclaredFields()) {
                    if (ITextComponent.class.isAssignableFrom(field.getType())) {
                        field.setAccessible(true);
                        Object value = field.get(mc.screen);
                        if (value != null) reason.append(((ITextComponent) value).getString());
                    }
                }
                String text = reason.toString().toLowerCase(Locale.ROOT);
                if (!text.contains("channel") && !text.contains("incompatib")) throw new AssertionError("Unexpected rejection: " + reason);
                Files.write(Paths.get("expected-rejection.txt"), Collections.singletonList(reason.toString()));
                BuildCapture.LOGGER.info("RELEASE OLD PEER PASS: actual protocol 12 rejected: {}", reason);
                phase = -1; mc.stop();
            }
        } catch (Throwable failure) {
            BuildCapture.LOGGER.error("RELEASE OLD PEER FAIL", failure); phase = -1; mc.stop();
        }
    }
}
