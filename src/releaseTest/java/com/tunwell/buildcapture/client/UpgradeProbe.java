package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.core.PreviewPacking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.*;
import java.util.Collections;

/** The same small probe also runs against archived legacy classes to create genuine old blueprints. */
@Mod.EventBusSubscriber(modid = BuildCapture.MOD_ID, value = Dist.CLIENT)
public final class UpgradeProbe {
    private static int phase, age;

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        String mode = System.getProperty("buildcapture.upgradeMode", "");
        if (mode.isEmpty() || event.phase != TickEvent.Phase.END || phase < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || ++age < 12) return;
        try {
            if (age > 1200) throw new AssertionError("upgrade timeout " + phase);
            switch (phase) {
                case 0:
                    if (!(mc.screen instanceof MainMenuScreen)) return;
                    mc.loadLevel("legacy"); phase++; age = 0; return;
                case 1:
                    if (mc.player == null || mc.screen != null) return;
                    String version = ModList.get().getModContainerById(BuildCapture.MOD_ID).get()
                            .getModInfo().getVersion().toString();
                    if (!version.equals(System.getProperty("buildcapture.expectedVersion")))
                        throw new AssertionError("wrong runtime version " + version);
                    if (mode.equals("fixture")) {
                        BlockState[] palette = {Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.SPRUCE_LOG.defaultBlockState()};
                        GhostStructure ghost = new GhostStructure("buildcapture:upgrade/fixture", 2, 2, 1, 2,
                                palette, new int[]{PreviewPacking.pack(0, 0, 0), PreviewPacking.pack(1, 1, 0)}, new int[]{0, 1});
                        LiveBlueprint.pin(ghost, new BlockPos(10, 175, 10));
                        LiveBlueprint.current().step(1);
                    }
                    phase++; age = 0; return;
                case 2:
                    LiveBlueprint plan = LiveBlueprint.current();
                    if (plan == null || age < 40) return;
                    if (plan.layer != 1 || !plan.origin.equals(new BlockPos(10, 175, 10))
                            || !plan.source.id().equals("buildcapture:upgrade/fixture") || plan.source.blockCount() != 2
                            || !plan.source.state(0).is(Blocks.SPRUCE_PLANKS) || !plan.source.state(1).is(Blocks.SPRUCE_LOG)
                            || !Files.isRegularFile(BlueprintStore.file(mc))) throw new AssertionError("blueprint migration");
                    BuildCapture.LOGGER.info("RELEASE UPGRADE PASS mode={} runtime={}", mode, System.getProperty("buildcapture.expectedVersion"));
                    Files.write(Paths.get("upgrade-pass.txt"), Collections.singletonList("PASS"));
                    phase = -1;
                    mc.level.disconnect(); mc.clearLevel(); mc.stop();
                    return;
            }
        } catch (Throwable failure) {
            BuildCapture.LOGGER.error("RELEASE UPGRADE FAIL " + phase, failure); phase = -1; mc.stop();
        }
    }
}
