package com.tunwell.buildcapture;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.tunwell.buildcapture.capture.*;
import com.tunwell.buildcapture.config.BuildCaptureConfig;
import com.tunwell.buildcapture.core.TileGrid;
import com.tunwell.buildcapture.template.TemplateExport;
import net.minecraft.block.Blocks;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.IntNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;

import java.nio.file.*;
import java.util.*;

/** Dedicated-server acceptance suite. Only compiled by -PreleaseChecks. */
@Mod.EventBusSubscriber(modid = BuildCapture.MOD_ID)
public final class ReleaseServerProbe {
    private static MinecraftServer server;
    private static int phase, age;
    private static final Set<String> ack = new HashSet<>();
    private static final BlockPos AT = new BlockPos(10, 180, 10);
    private static final ResourceLocation ORIGINAL = new ResourceLocation("buildcapture:network/tile");
    private static final ResourceLocation MOVED = new ResourceLocation("buildcapture:network/moved");
    private static boolean enabled() { return Boolean.getBoolean("buildcapture.releaseServer"); }

    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        if (!enabled()) return;
        event.getDispatcher().register(Commands.literal("releasecheck")
                .requires(source -> source.getEntity() instanceof ServerPlayerEntity
                        && source.getEntity().getName().getString().startsWith("Probe"))
                .then(Commands.argument("phase", IntegerArgumentType.integer(0)).executes(context -> {
                    int value = IntegerArgumentType.getInteger(context, "phase");
                    if (value == phase) ack.add(context.getSource().getPlayerOrException().getName().getString());
                    return 1;
                })));
    }

    @SubscribeEvent public static void started(FMLServerStartedEvent event) {
        if (!enabled()) return;
        server = event.getServer();
        require(Paths.get("").toAbsolutePath().endsWith(Paths.get("release-checks", "server")), "server isolation");
        try {
            writeTemplate(ORIGINAL, 2, 1, 1, false);
            BuildCapture.LOGGER.info("RELEASE SERVER READY");
        } catch (Throwable failure) { fail(failure); }
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!enabled() || !(event.getPlayer() instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity player = (ServerPlayerEntity) event.getPlayer();
        if (!player.getName().getString().startsWith("Probe")) return;
        server.getPlayerList().op(player.getGameProfile());
        player.setGameMode(GameType.CREATIVE);
        player.connection.teleport(8, 182, 8, 0, 45);
        player.abilities.flying = true;
        player.onUpdateAbilities();
    }

    private static void writeTemplate(ResourceLocation id, int x, int y, int z, boolean dense) throws Exception {
        CompoundNBT tag = new CompoundNBT();
        tag.putInt("DataVersion", 2586);
        ListNBT size = new ListNBT();
        for (int axis : new int[]{x, y, z}) size.add(IntNBT.valueOf(axis));
        tag.put("size", size);
        ListNBT palette = new ListNBT();
        palette.add(NBTUtil.writeBlockState(Blocks.AIR.defaultBlockState()));
        palette.add(NBTUtil.writeBlockState(Blocks.GOLD_BLOCK.defaultBlockState()));
        tag.put("palette", palette);
        ListNBT blocks = new ListNBT();
        for (int dx = 0; dx < x; dx++) for (int dy = 0; dy < y; dy++) for (int dz = 0; dz < z; dz++) {
            CompoundNBT block = new CompoundNBT();
            ListNBT pos = new ListNBT();
            pos.add(IntNBT.valueOf(dx)); pos.add(IntNBT.valueOf(dy)); pos.add(IntNBT.valueOf(dz));
            block.put("pos", pos);
            block.putInt("state", dense || dx + dy + dz == 0 ? 1 : 0);
            blocks.add(block);
        }
        tag.put("blocks", blocks);
        tag.put("entities", new ListNBT());
        require(TemplateExport.writeNbt(CaptureExporter.datapackPath(server, id), tag), "world fixture");
        require(StructureLibrary.write(id, tag) != null, "library fixture");
        TemplateExport.updateCache(server, id, tag);
    }

    private static ServerPlayerEntity alice() { return server.getPlayerList().getPlayerByName("ProbeAlice"); }
    private static ServerPlayerEntity bob() { return server.getPlayerList().getPlayerByName("ProbeBob"); }
    private static boolean both() { return ack.contains("ProbeAlice") && ack.contains("ProbeBob"); }

    private static void next(int value) {
        phase = value; age = 0; ack.clear();
        for (ServerPlayerEntity player : server.getPlayerList().getPlayers())
            player.sendMessage(new StringTextComponent("RELEASE_PHASE " + value), Util.NIL_UUID);
        BuildCapture.LOGGER.info("RELEASE phase {}", value);
    }

    private static void require(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (!enabled() || server == null || event.phase != TickEvent.Phase.END || phase < 0) return;
        try {
            require(++age < 3600, "phase timeout " + phase);
            ServerWorld world = server.overworld();
            switch (phase) {
                case 0:
                    if (alice() == null || bob() == null) return;
                    require(com.tunwell.buildcapture.network.ModNetwork.CHANNEL.isRemotePresent(alice().connection.connection)
                            && com.tunwell.buildcapture.network.ModNetwork.CHANNEL.isRemotePresent(bob().connection.connection), "two real modded channels");
                    next(1); break;
                case 1:
                    if (!both()) return;
                    next(2); break;
                case 2:
                    if (!both()) return;
                    require(!Files.exists(CaptureExporter.datapackPath(server, ORIGINAL))
                            && Files.isRegularFile(CaptureExporter.datapackPath(server, MOVED)), "network rename files");
                    next(3); break;
                case 3:
                    if (!both()) return;
                    require(PlacementUndo.depth(alice()) == 1 && PlacementUndo.depth(bob()) == 0, "network placement ownership");
                    next(4); break;
                case 4:
                    if (!both()) return;
                    require(PlacementUndo.depth(alice()) == 1 && world.getBlockState(AT).is(Blocks.GOLD_BLOCK), "other player cannot undo");
                    next(5); break;
                case 5:
                    if (!both()) return;
                    require(PlacementUndo.depth(alice()) == 1, "conflict keeps history");
                    world.setBlockAndUpdate(AT, Blocks.GOLD_BLOCK.defaultBlockState());
                    next(6); break;
                case 6:
                    if (!both()) return;
                    require(PlacementUndo.depth(alice()) == 0 && world.getBlockState(AT).isAir(), "network undo restores terrain");
                    server.getPlayerList().deop(alice().getGameProfile());
                    next(7); break;
                case 7:
                    if (!both() || age < 20) return;
                    require(!alice().hasPermissions(2) && Files.exists(CaptureExporter.datapackPath(server, MOVED))
                            && !Files.exists(CaptureExporter.datapackPath(server, new ResourceLocation("buildcapture:forbidden"))), "revoked permission blocks packet mutation");
                    server.getPlayerList().op(alice().getGameProfile());
                    next(8); break;
                case 8:
                    if (!both()) return;
                    require(PlacementUndo.depth(alice()) == 1, "placement before dimension test");
                    require(server.getCommands().performCommand(alice().createCommandSourceStack().withPermission(4),
                            "execute in minecraft:the_nether run tp @s 10 180 10") == 1, "dimension transfer");
                    next(9); break;
                case 9:
                    if (!both()) return;
                    require(PlacementUndo.depth(alice()) == 1 && alice().getLevel().dimension().equals(World.NETHER), "wrong-dimension network undo refuses");
                    server.getCommands().performCommand(alice().createCommandSourceStack().withPermission(4),
                            "execute in minecraft:overworld run tp @s 10 182 8");
                    next(10); break;
                case 10:
                    if (!both()) return;
                    require(PlacementUndo.depth(alice()) == 0, "return and undo");
                    alice().connection.teleport(520, 182, 518, 0, 45);
                    bob().connection.teleport(520, 182, 518, 0, 45);
                    next(14); break;
                case 14:
                    if (!both()) return;
                    require(PlacementUndo.depth(alice()) == 1, "placement before unload");
                    alice().connection.teleport(10000, 182, 10000, 0, 45);
                    bob().connection.teleport(10000, 182, 10000, 0, 45);
                    phase = 140; age = 0; ack.clear(); break;
                case 140:
                    if (world.hasChunkAt(new BlockPos(520, 180, 520))) return;
                    next(15); break;
                case 15:
                    if (!both()) return;
                    require(PlacementUndo.depth(alice()) == 1 && !world.hasChunkAt(new BlockPos(520, 180, 520)),
                            "unloaded network undo neither loads chunks nor consumes history");
                    alice().connection.teleport(520, 182, 518, 0, 45);
                    bob().connection.teleport(520, 182, 518, 0, 45);
                    next(16); break;
                case 16:
                    if (!both()) return;
                    require(PlacementUndo.depth(alice()) == 0 && world.getBlockState(new BlockPos(520, 180, 520)).isAir(),
                            "reloaded area can undo normally");
                    alice().connection.teleport(8, 182, 8, 0, 45);
                    bob().connection.teleport(8, 182, 8, 0, 45);
                    next(11); break;
                case 11:
                    if (!both()) return;
                    next(12); break;
                case 12:
                    if (!both()) return;
                    stress();
                    next(13); break;
                case 13:
                    if (!both()) return;
                    BuildCapture.LOGGER.info("RELEASE NETWORK PASS: two real clients, favorites, rename notifications, permissions, independent undo, conflicts, dimensions, reconnect and stress");
                    Files.write(Paths.get("../network-pass.txt"), Collections.singletonList("PASS"));
                    phase = -1;
                    server.halt(false);
                    break;
            }
        } catch (Throwable failure) { fail(failure); }
    }

    private static void stress() throws Exception {
        ServerPlayerEntity player = alice();
        PlacementUndo.clear(player);
        ResourceLocation id = new ResourceLocation("buildcapture:stress/grid");
        writeTemplate(id, 8, 64, 8, false);
        byte[] original = Files.readAllBytes(StructureLibrary.path(id));
        BlockPos at = new BlockPos(64, 190, 64);
        PlacementRequest grid = new PlacementRequest(PlacementTransform.IDENTITY, at, PlacementMode.SKIP_AIR,
                Collections.emptyMap(), false, false, TileGrid.create(7, 0, 7));
        long begin = System.nanoTime();
        require(StructureActions.place(player, id, grid, null) == StructureActions.PlaceStatus.PLACED, "64-copy maximum-volume paste");
        long pasted = System.nanoTime();
        require(PlacementUndo.undo(player) == PlacementUndo.Status.RESTORED, "64-copy undo");
        long undone = System.nanoTime();
        require(Arrays.equals(original, Files.readAllBytes(StructureLibrary.path(id))), "stress leaves NBT unchanged");
        writeTemplate(new ResourceLocation("buildcapture:stress/dense"), 50, 60, 50, true);
        long denseStart = System.nanoTime();
        ResourceLocation denseId = new ResourceLocation("buildcapture:stress/dense");
        require(StructureActions.place(player, denseId, 0, new BlockPos(64, 190, 144), true)
                == StructureActions.PlaceStatus.PLACED, "150000 changed blocks retained");
        long densePasted = System.nanoTime();
        require(PlacementUndo.undo(player) == PlacementUndo.Status.RESTORED, "150000-block undo");
        long denseUndone = System.nanoTime();
        for (int i = 0; i < 1000; i++) {
            Path file = StructureLibrary.path(new ResourceLocation("buildcapture:catalog/item_" + i));
            Files.createDirectories(file.getParent());
            Files.write(file, original);
        }
        long scanStart = System.nanoTime();
        require(StructureCatalog.scan(server).size() >= 1003, "large catalog cold scan");
        long cold = System.nanoTime();
        require(StructureCatalog.scan(server).size() >= 1003, "large catalog warm scan");
        long warm = System.nanoTime();
        BuildCapture.LOGGER.info("RELEASE BENCH gridCells=262144 copies=64 pasteMs={} undoMs={} catalogColdMs={} catalogWarmMs={} heapMaxMiB={}",
                (pasted-begin)/1_000_000, (undone-pasted)/1_000_000, (cold-scanStart)/1_000_000,
                (warm-cold)/1_000_000, Runtime.getRuntime().maxMemory()/1048576);
        BuildCapture.LOGGER.info("RELEASE DENSE changedBlocks=150000 pasteMs={} undoMs={} usedHeapMiB={}",
                (densePasted-denseStart)/1_000_000, (denseUndone-densePasted)/1_000_000,
                (Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory())/1048576);
    }

    private static void fail(Throwable failure) {
        BuildCapture.LOGGER.error("RELEASE NETWORK FAIL phase " + phase, failure);
        phase = -1;
        if (server != null) server.halt(false);
    }
}
