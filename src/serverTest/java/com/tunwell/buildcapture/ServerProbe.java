package com.tunwell.buildcapture;

import com.mojang.authlib.GameProfile;
import com.tunwell.buildcapture.capture.*;
import com.tunwell.buildcapture.config.BuildCaptureConfig;
import com.tunwell.buildcapture.core.MaterialCounts;
import com.tunwell.buildcapture.core.PackingList;
import com.tunwell.buildcapture.core.PreviewPacking;
import com.tunwell.buildcapture.core.TileGrid;
import com.tunwell.buildcapture.template.TemplateExport;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StairsBlock;
import net.minecraft.state.properties.BedPart;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.state.properties.Half;
import net.minecraft.state.properties.SlabType;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.ChestTileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.IItemProvider;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;

/** End-to-end checks invoked with runServer -PserverChecks in a disposable world. */
@Mod.EventBusSubscriber(modid = BuildCapture.MOD_ID)
public final class ServerProbe {
    private final MinecraftServer server;
    private final ServerWorld world;
    private final FakePlayer alice, bob;
    private final BlockPos start = new BlockPos(0, 180, 0);
    private final BlockPos target = new BlockPos(15, 180, 15);
    private final String folder = "probe_" + System.nanoTime() + "/";
    private int ok, failed;

    @SubscribeEvent
    public static void start(FMLServerStartedEvent event) {
        if (!Boolean.getBoolean("buildcapture.probe")) return;
        MinecraftServer server = event.getServer();
        try {
            Path root = Paths.get("").toAbsolutePath().normalize();
            if (!root.endsWith(Paths.get("server-checks", "run")) ||
                    !StructureLibrary.root().toAbsolutePath().normalize().startsWith(root) ||
                    !CaptureExporter.datapackDir(server).toAbsolutePath().normalize().startsWith(root))
                throw new AssertionError("Non-isolated test folders");
            ServerProbe suite = new ServerProbe(server);
            suite.run();
            BuildCapture.LOGGER.info("PROBE Completed: {} passed, {} failed", suite.ok, suite.failed);
        } catch (Throwable t) {
            BuildCapture.LOGGER.error("PROBE crashed", t);
        } finally {
            server.halt(false);
        }
    }

    ServerProbe(MinecraftServer server) {
        this.server = server;
        this.world = server.overworld();
        alice = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "Alice")) {
            @Override public BlockPos blockPosition() { return target.north(2).above(); }
            @Override public Direction getDirection() { return Direction.SOUTH; }
        };
        bob = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "Bob"));
        // Both FakePlayers share a dummy network manager. Give it an in-memory channel.
        new EmbeddedChannel(alice.connection.connection);
        for (int x = 0; x < 10; x++) {
            world.setBlockAndUpdate(start.offset(x, 0, 0), Blocks.GOLD_BLOCK.defaultBlockState());
        }
    }

    private ResourceLocation id(String name) {
        return new ResourceLocation(BuildCapture.MOD_ID, folder + name);
    }

    private Path data(ResourceLocation id) {
        return CaptureExporter.datapackPath(server, id);
    }

    private Path lib(ResourceLocation id) {
        return StructureLibrary.path(id);
    }

    private int command(FakePlayer p, String cmd) throws Exception {
        return server.getCommands().getDispatcher().execute("capture " + cmd,
                p.createCommandSourceStack().withPermission(2));
    }

    private void save(FakePlayer p, ResourceLocation id, int width) throws Exception {
        CaptureSelection.setBounds(p, start, start.offset(width - 1, 0, 0));
        if (command(p, "save " + id) != 1 || width(data(id)) != width || width(lib(id)) != width)
            throw new AssertionError("Save setup failed: " + id);
    }
    private int width(Path p) {
        return Files.isRegularFile(p) ? StructureCatalog.sizeOf(p).getX() : -1;
    }

    private void check(boolean passed, String description) {
        if (passed) ok++; else failed++;
        BuildCapture.LOGGER.info("PROBE {} {}", passed ? "PASS" : "FAIL", description);
    }
    private void checkUndo(String name, FakePlayer p, ResourceLocation id, int expected, int width) throws Exception {
        int result = command(p, "undo");
        int w = width(data(id)), l = width(lib(id));
        check(result == expected && w == width && l == width,
            name + ": result=" + result + ", world=" + w + ", library=" + l + " (expected: " + expected + ", " + width + ", " + width + ")");
    }

    private void run() throws Exception {
        ResourceLocation id = id("basic");
        save(alice, id, 2);
        checkUndo("first-save undo", alice, id, 1, -1);
        checkUndo("repeat undo", alice, id, 0, -1);
        save(alice, id, 2);
        save(alice, id, 3);
        checkUndo("overwrite undo", alice, id, 1, 2);
        check(TemplateExport.load(server, id).getSize().getX() == 2, "cache after undo");
        StructureActions.delete(alice, id);
        checkUndo("delete undo", alice, id, 1, 2);

        id = id("world_backup");
        save(alice, id, 2);
        save(alice, id, 3);
        Files.delete(CaptureSelection.last(alice).backup());
        checkUndo("missing world backup", alice, id, 0, 3);

        id = id("library_backup");
        save(alice, id, 2);
        save(alice, id, 3);
        Files.delete(CaptureSelection.last(alice).libraryBackup());
        checkUndo("missing library backup", alice, id, 0, 3);

        id = id("multiplayer");
        save(alice, id, 2);
        save(bob, id, 5);
        checkUndo("Alice undo after Bob saved", alice, id, 0, 5);

        id = id("recreated");
        save(alice, id, 2);
        StructureActions.delete(alice, id);
        save(bob, id, 6);
        checkUndo("Alice undo after Bob recreated", alice, id, 0, 6);

        id = id("copies");
        save(alice, id, 2);
        ResourceLocation other = id("other");
        save(bob, other, 7);
        Files.copy(lib(other), lib(id), StandardCopyOption.REPLACE_EXISTING);
        ResourceLocation expected = id;
        StructureCatalog.Entry row = StructureCatalog.scan(server).stream()
                .filter(entry -> entry.id().equals(expected)).findFirst().orElseThrow(AssertionError::new);
        int preview = TemplateExport.load(server, id).getSize().getX();
        check(row.size().getX() == preview && row.bytes() == Files.size(data(id)),
              "catalog width=" + row.size().getX() + ", preview source width=" + preview);
        Files.delete(data(id));
        StructureActions.delete(alice, id);
        CaptureUndo.Result result = CaptureUndo.undo(alice);
        check(result.status() == CaptureUndo.Status.RESTORED && width(lib(id)) == 7 && !Files.exists(data(id)),
              "library-only delete undo: status=" + result.status() + ", library=" + width(lib(id)));

        id = id("library_changed");
        save(alice, id, 3);
        Files.copy(lib(other), lib(id), StandardCopyOption.REPLACE_EXISTING);
        int undo = command(alice, "undo");
        check(undo == 0 && width(data(id)) == 3 && width(lib(id)) == 7, "other world changed only the library");

        id = id("backup_changed");
        save(alice, id, 4);
        save(alice, id, 5);
        Path backup = CaptureSelection.last(alice).libraryBackup();
        java.nio.file.attribute.FileTime timestamp = Files.getLastModifiedTime(backup);
        byte[] buf = Files.readAllBytes(backup);
        buf[buf.length / 2] ^= 1;
        Files.write(backup, buf);
        Files.setLastModifiedTime(backup, timestamp);
        checkUndo("backup damaged with same size and date", alice, id, 0, 5);

        id = id("legacy");
        save(alice, id, 4);
        alice.getPersistentData().remove("bc_capture_last_revision");
        checkUndo("unverifiable pre-upgrade history", alice, id, 0, 4);

        id = id("imported");
        buf = Files.readAllBytes(lib(other));
        StructureImporter.start(alice, id.getPath() + ".nbt", buf.length);
        StructureImporter.chunk(alice, 0, buf);
        StructureImporter.finish(alice);
        check(width(data(id)) == 7 && width(lib(id)) == 7, "chunk import");
        checkUndo("import undo", alice, id, 1, -1);

        id = id("restore_only_world");
        save(alice, id, 4);
        Files.delete(lib(id));
        save(alice, id, 8);
        undo = command(alice, "undo");
        check(undo == 1 && width(data(id)) == 4 && !Files.exists(lib(id)), "world overwrite with new library copy");
        BlockPos dest = new BlockPos(20, 91, 20);
        for (int i = 0; i < 9; i++) world.setBlockAndUpdate(dest.offset(i,0,0), Blocks.AIR.defaultBlockState());
        check(StructureActions.place(alice, id, 0, dest, false) == StructureActions.PlaceStatus.PLACED
                && world.getBlockState(dest.offset(3,0,0)).getBlock() == Blocks.GOLD_BLOCK
                && world.getBlockState(dest.offset(4,0,0)).isAir(), "placement after undo uses restored version");

        if (System.getProperty("os.name").startsWith("Windows")) {
            id = id("locked");
            save(alice, id, 2);
            save(alice, id, 8);
            OpenOption preventDelete = (OpenOption) Class.forName("com.sun.nio.file.ExtendedOpenOption")
                    .getField("NOSHARE_DELETE").get(null);
            try (FileChannel lock = FileChannel.open(lib(id), StandardOpenOption.READ, preventDelete)) {
                StructureActions.delete(alice, id);
                check(width(data(id)) == 8 && width(lib(id)) == 8, "locked library prevents partial delete");
                checkUndo("library locked during second write", alice, id, 0, 8);
            }
            checkUndo("retry after unlocking library", alice, id, 1, 2);
        }
        history();
        renames();
        PlacementUndo.clear(alice);
        placements();
        PlacementUndo.clear(alice);
        palette();
        PlacementUndo.clear(alice);
        mirrors();
        PlacementUndo.clear(alice);
        safePlacement();
        PlacementUndo.clear(alice);
        tiledPlacement();
        materials();
        multiUndo();
        packets();
        try (java.util.stream.Stream<Path> files = Files.walk(Paths.get("."))) {
            check(files.noneMatch(p -> p.getFileName().toString().matches("(restore|undo)-.*\\.tmp")),
                    "transaction temp files cleaned");
        }
    }

    private void renames() throws Exception {
        ResourceLocation from = id("rename_source"), to = id("organized/castle/tower"), other = id("rename_library");
        save(alice, from, 2);
        save(bob, other, 7);
        Files.copy(lib(other), lib(from), StandardCopyOption.REPLACE_EXISTING);
        byte[] originalWorld = Files.readAllBytes(data(from)), originalLibrary = Files.readAllBytes(lib(from));
        check(command(alice, "rename " + from + " " + to) == 1
                && !Files.exists(data(from)) && !Files.exists(lib(from))
                && Arrays.equals(originalWorld, Files.readAllBytes(data(to)))
                && Arrays.equals(originalLibrary, Files.readAllBytes(lib(to))),
                "rename preserves different world and library copies byte-for-byte in new folders");
        check(TemplateExport.load(server, to).getSize().getX() == 2
                && StructureLibrary.load(server, to).getSize().getX() == 7
                && TemplateExport.load(server, from) == null, "rename refreshes both cache keys with world precedence");
        check(!CaptureBackups.versions(server, from, false).isEmpty()
                && !CaptureBackups.versions(server, from, true).isEmpty(), "rename retains backups under the old id");
        check(command(bob, "undo") == 1 && width(data(to)) == 2 && width(lib(to)) == 7,
                "another player's independent file undo cannot affect the renamed pair");
        save(alice, from, 3);
        byte[] occupied = Files.readAllBytes(data(to));
        check(command(alice, "rename " + from + " " + to) == 0 && width(data(from)) == 3
                && Arrays.equals(occupied, Files.readAllBytes(data(to))), "rename refuses an existing destination without changing either name");
        check(command(alice, "rename " + from + " " + from) == 0
                && command(alice, "rename " + from + " buildcapture:../escape") == 0
                && command(alice, "rename " + id("missing") + " " + id("unused")) == 0,
                "rename rejects unchanged names, traversal and missing sources");
        try {
            server.getCommands().getDispatcher().execute("capture rename " + from + " " + id("forbidden"),
                    bob.createCommandSourceStack().withPermission(0));
            check(false, "rename requires operator permission");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException expected) {
            check(width(data(from)) == 3 && !Files.exists(data(id("forbidden"))), "rename requires operator permission");
        }

        ResourceLocation onlyLibrary = id("rename_library_only"), movedLibrary = id("organized/library_only");
        save(alice, onlyLibrary, 4);
        Files.delete(data(onlyLibrary));
        TemplateExport.forget(server, onlyLibrary);
        check(command(alice, "rename " + onlyLibrary + " " + movedLibrary) == 1
                && !Files.exists(data(movedLibrary)) && width(lib(movedLibrary)) == 4
                && StructureActions.place(alice, movedLibrary, 0, target.above(50), true) == StructureActions.PlaceStatus.PLACED,
                "library-only rename does not invent a world copy and places immediately");

        ResourceLocation onlyWorld = id("rename_world_only"), movedWorld = id("organized/world_only");
        save(alice, onlyWorld, 5);
        Files.delete(lib(onlyWorld));
        check(command(alice, "rename " + onlyWorld + " " + movedWorld) == 1
                && width(data(movedWorld)) == 5 && !Files.exists(lib(movedWorld))
                && TemplateExport.load(server, movedWorld).getSize().getX() == 5,
                "world-only rename remains immediately loadable before datapack reload");

        String configuredLibrary = BuildCaptureConfig.CAPTURE_LIBRARY_DIR.get();
        try {
            BuildCaptureConfig.CAPTURE_LIBRARY_DIR.set("");
            ResourceLocation disabled = id("disabled_library");
            CaptureSelection.setBounds(alice, start, start.east());
            check(command(alice, "save " + disabled) == 1
                    && command(alice, "rename " + disabled + " " + id("organized/disabled_library")) == 1
                    && TemplateExport.load(server, id("organized/disabled_library")).getSize().getX() == 2,
                    "rename works with the shared library disabled");
            BuildCaptureConfig.CAPTURE_LIBRARY_DIR.set(CaptureExporter.datapackDir(server).toAbsolutePath().toString());
            ResourceLocation alias = id("aliased_library"), movedAlias = id("organized/aliased_library");
            save(alice, alias, 3);
            check(data(alias).equals(lib(alias)) && command(alice, "rename " + alias + " " + movedAlias) == 1
                    && width(data(movedAlias)) == 3 && !Files.exists(data(alias)),
                    "rename deduplicates world/library paths that refer to the same storage");
        } finally {
            BuildCaptureConfig.CAPTURE_LIBRARY_DIR.set(configuredLibrary);
        }

        ResourceLocation rollback = id("rename_rollback"), rolled = id("organized/rollback");
        save(alice, rollback, 6);
        // Deterministic second-write failure: a file occupies the new library folder.
        ResourceLocation blocked = id("blocked_folder/tower");
        Path blockedParent = lib(blocked).getParent();
        Files.createDirectories(blockedParent.getParent());
        Files.write(blockedParent, new byte[]{7});
        check(command(alice, "rename " + rollback + " " + blocked) == 0
                && width(data(rollback)) == 6 && width(lib(rollback)) == 6
                && !Files.exists(data(blocked)), "rename rolls back the world move if the library move fails");
        Files.delete(blockedParent);
        check(command(alice, "rename " + rollback + " " + blocked) == 1
                && width(data(blocked)) == 6 && width(lib(blocked)) == 6, "rename can be retried after fixing the destination");

        if (System.getProperty("os.name").startsWith("Windows")) {
            save(alice, rollback, 6);
            OpenOption preventDelete = (OpenOption) Class.forName("com.sun.nio.file.ExtendedOpenOption")
                    .getField("NOSHARE_DELETE").get(null);
            try (FileChannel lock = FileChannel.open(lib(rollback), StandardOpenOption.READ, preventDelete)) {
                check(command(alice, "rename " + rollback + " " + rolled) == 0
                        && width(data(rollback)) == 6 && width(lib(rollback)) == 6
                        && !Files.exists(data(rolled)), "locked library rename rolls back the already moved world file");
            }
        }
    }

    private void multiUndo() throws Exception {
        PlacementUndo.clear(alice);
        PlacementUndo.clear(bob);
        ResourceLocation id = id("undo_steps");
        save(alice, id, 1);
        BlockPos at = target.above(60);
        world.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        for (Block material : new Block[]{Blocks.GOLD_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.EMERALD_BLOCK}) {
            check(StructureActions.place(alice, id, 0, at, true, Collections.singletonMap(Blocks.GOLD_BLOCK, material))
                    == StructureActions.PlaceStatus.PLACED, "append undo step: " + material);
        }
        check(PlacementUndo.depth(alice) == 3 && PlacementUndo.depth(bob) == 0, "three undo steps isolated per player");
        world.setBlockAndUpdate(at, Blocks.BRICKS.defaultBlockState());
        check(PlacementUndo.undo(alice) == PlacementUndo.Status.CONFLICT && PlacementUndo.depth(alice) == 3,
                "conflict preserves the entire multi-level history");
        world.setBlockAndUpdate(at, Blocks.EMERALD_BLOCK.defaultBlockState());
        for (Block material : new Block[]{Blocks.DIAMOND_BLOCK, Blocks.GOLD_BLOCK, Blocks.AIR}) {
            check(PlacementUndo.undo(alice) == PlacementUndo.Status.RESTORED && world.getBlockState(at).is(material),
                    "overlapping edits undo newest first: " + material);
        }
        check(PlacementUndo.depth(alice) == 0 && PlacementUndo.undo(alice) == PlacementUndo.Status.NOTHING,
                "history is exhausted only after every retained step");

        int oldDepth = BuildCaptureConfig.CAPTURE_UNDO_MAX_EDITS.get();
        try {
            BuildCaptureConfig.CAPTURE_UNDO_MAX_EDITS.set(3);
            for (int i = 0; i < 4; i++) StructureActions.place(alice, id, 0, at.east(i + 10), true);
            check(PlacementUndo.depth(alice) == 3, "configured step limit evicts only the oldest edit");
            for (int i = 0; i < 3; i++) PlacementUndo.undo(alice);
            check(world.getBlockState(at.east(10)).is(Blocks.GOLD_BLOCK)
                    && world.getBlockState(at.east(11)).isAir() && !PlacementUndo.available(alice),
                    "eviction never changes terrain, later retained edits still undo");
            BuildCaptureConfig.CAPTURE_UNDO_MAX_EDITS.set(32);
            for (int i = 0; i < 9; i++) StructureActions.place(alice, id, 0, at.south(i + 10), true);
            check(PlacementUndo.depth(alice) == 8, "all undo steps share the eight-block probe budget");
            check(command(alice, "unplace clear") == 8 && !PlacementUndo.available(alice)
                    && world.getBlockState(at.south(18)).is(Blocks.GOLD_BLOCK), "clear drops history without changing the world");
        } finally {
            BuildCaptureConfig.CAPTURE_UNDO_MAX_EDITS.set(oldDepth);
        }

        StructureActions.place(alice, id, 0, at, true);
        StructureActions.place(bob, id, 0, at, true, Collections.singletonMap(Blocks.GOLD_BLOCK, Blocks.DIAMOND_BLOCK));
        check(PlacementUndo.undo(alice) == PlacementUndo.Status.CONFLICT
                && PlacementUndo.undo(bob) == PlacementUndo.Status.RESTORED
                && PlacementUndo.undo(alice) == PlacementUndo.Status.RESTORED && world.getBlockState(at).isAir(),
                "interleaved player edits cannot overwrite each other but can unwind in order");

        StructureActions.place(alice, id, 0, at, true);
        FakePlayer netherAlice = new FakePlayer(server.getLevel(net.minecraft.world.World.NETHER), alice.getGameProfile());
        check(PlacementUndo.undo(netherAlice) == PlacementUndo.Status.DIMENSION && PlacementUndo.depth(alice) == 1,
                "wrong dimension does not consume the latest undo");
        PlacementUndo.logout(new net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(alice));
        check(PlacementUndo.depth(alice) == 0 && world.getBlockState(at).is(Blocks.GOLD_BLOCK), "logout releases the complete terrain history");
    }

    private void packets() {
        net.minecraft.network.PacketBuffer buffer = new net.minecraft.network.PacketBuffer(io.netty.buffer.Unpooled.buffer());
        net.minecraft.network.PacketBuffer encoded = new net.minecraft.network.PacketBuffer(io.netty.buffer.Unpooled.buffer());
        try {
            com.tunwell.buildcapture.network.StructureActionPacket.encode(
                    com.tunwell.buildcapture.network.StructureActionPacket.rename("buildcapture:old", "buildcapture:folder/new"), buffer);
            com.tunwell.buildcapture.network.StructureActionPacket decoded =
                    com.tunwell.buildcapture.network.StructureActionPacket.decode(buffer);
            com.tunwell.buildcapture.network.StructureActionPacket.encode(decoded, encoded);
            buffer.readerIndex(0);
            check(io.netty.buffer.ByteBufUtil.equals(buffer, encoded), "rename packet round-trip preserves both bounded ids");
            buffer.clear(); encoded.clear();
            com.tunwell.buildcapture.network.StructureListPacket list = new com.tunwell.buildcapture.network.StructureListPacket(
                    Collections.singletonList(new StructureCatalog.Entry(id("packet"), true, true, new BlockPos(2, 3, 4), 1024, 123456789)),
                    "library", true, 7, 1);
            com.tunwell.buildcapture.network.StructureListPacket.encode(list, buffer);
            com.tunwell.buildcapture.network.StructureListPacket.encode(
                    com.tunwell.buildcapture.network.StructureListPacket.decode(buffer), encoded);
            buffer.readerIndex(0);
            check(io.netty.buffer.ByteBufUtil.equals(buffer, encoded), "catalog packet round-trip includes undo depth and timestamps");
            for (int count : new int[]{-1, 4097, Integer.MAX_VALUE}) {
                buffer.clear(); buffer.writeVarInt(count);
                try {
                    com.tunwell.buildcapture.network.StructureListPacket.decode(buffer);
                    check(false, "reject invalid catalog count " + count);
                } catch (IllegalArgumentException expected) {
                    check(true, "reject invalid catalog count " + count);
                }
            }
        } finally {
            buffer.release(); encoded.release();
        }
    }

    private void palette() throws Exception {
        Map<Block, Block> family = MaterialPalette.family(Arrays.asList(
                Blocks.OAK_STAIRS, Blocks.OAK_PLANKS, Blocks.STRIPPED_OAK_LOG, Blocks.DARK_OAK_SLAB, Blocks.STONE),
                Blocks.OAK_STAIRS, Blocks.WARPED_STAIRS);
        check(family.size() == 3 && family.get(Blocks.OAK_PLANKS) == Blocks.WARPED_PLANKS
                && family.get(Blocks.STRIPPED_OAK_LOG) == Blocks.STRIPPED_WARPED_STEM, "family preserves stripped wood and excludes dark oak");
        ResourceLocation id = id("palette");
        BlockPos pos = start.above(5);
        BlockPos dest = target.above(5);
        world.setBlock(pos, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairsBlock.HALF, Half.TOP)
                .setValue(StairsBlock.FACING, Direction.NORTH), 2 | 16);
        world.setBlockAndUpdate(dest, Blocks.DIAMOND_BLOCK.defaultBlockState());
        CaptureSelection.setBounds(alice, pos, pos);
        check(command(alice, "save " + id) == 1 && StructureActions.place(alice, id, 1, dest, false,
                Collections.singletonMap(Blocks.OAK_STAIRS, Blocks.SPRUCE_STAIRS)) == StructureActions.PlaceStatus.PLACED
                && world.getBlockState(dest).is(Blocks.SPRUCE_STAIRS)
                && world.getBlockState(dest).getValue(StairsBlock.FACING) == Direction.EAST
                && world.getBlockState(dest).getValue(StairsBlock.HALF) == Half.TOP, "palette preserves rotated top stairs");
        check(command(alice, "unplace") == 1 && world.getBlockState(dest).is(Blocks.DIAMOND_BLOCK), "undo palette paste");
        check(StructureActions.place(alice, id, 0, dest, false, Collections.singletonMap(Blocks.OAK_STAIRS, Blocks.STONE))
                == StructureActions.PlaceStatus.INVALID_PALETTE && world.getBlockState(dest).is(Blocks.DIAMOND_BLOCK),
                "incompatible palette rejected before placement");
        check(!MaterialPalette.compatible(Blocks.CHEST, Blocks.TRAPPED_CHEST)
                && !MaterialPalette.compatible(Blocks.STONE, Blocks.AIR), "no inventory or air substitutions");
        check(StructureActions.place(alice, id, 0, dest, false) == StructureActions.PlaceStatus.PLACED
                && world.getBlockState(dest).is(Blocks.OAK_STAIRS), "palette does not mutate the saved template");
    }

    private void mirrors() throws Exception {
        ResourceLocation id = id("mirror");
        BlockPos src = start.above(14);
        BlockState stair = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairsBlock.FACING, Direction.EAST)
                .setValue(StairsBlock.HALF, Half.TOP);
        world.setBlock(src, stair, 2 | 16);
        world.setBlockAndUpdate(src.east(2).south(), Blocks.GOLD_BLOCK.defaultBlockState());
        CaptureSelection.setBounds(alice, src, src.east(2).south());
        check(command(alice, "save " + id) == 1, "save asymmetric 3x2 mirror fixture");

        // Opposite corners after an X flip, then 0/90/180/270 degrees. A Z
        // flip exchanges the two corners and leaves the initial facing east.
        BlockPos[] x = {target.east(2), target.east().south(2), target.south(), target};
        BlockPos[] z = {target.south(), target, target.east(2), target.east().south(2)};
        Direction[] facing = {Direction.WEST, Direction.NORTH, Direction.EAST, Direction.SOUTH};
        for (boolean flipX : new boolean[]{true, false}) {
            for (int i = 0; i < 4; i++) {
                BlockPos steps = flipX ? x[i] : z[i];
                BlockPos gold = flipX ? z[i] : x[i];
                BlockPos gap = i % 2 == 0 ? target.east() : target.south();
                // Mirror alone changes the facing here: undo must still take a snapshot.
                world.setBlock(steps, stair, 2 | 16);
                world.setBlockAndUpdate(gold, Blocks.STONE.defaultBlockState());
                world.setBlockAndUpdate(gap, Blocks.EMERALD_BLOCK.defaultBlockState());
                String flags = (i == 0 ? "" : " " + 90 * i) + (flipX ? " mirrorx noair" : " noair mirrorz");
                Direction expected = flipX ? facing[i] : facing[i].getOpposite();
                check(command(alice, "place " + id + flags) == 1
                        && world.getBlockState(steps) == stair.setValue(StairsBlock.FACING, expected)
                        && world.getBlockState(gold).is(Blocks.GOLD_BLOCK)
                        && world.getBlockState(gap).is(Blocks.EMERALD_BLOCK), "mirror placement" + flags);
                check(command(alice, "unplace") == 1 && world.getBlockState(steps) == stair
                        && world.getBlockState(gold).is(Blocks.STONE), "mirror undo" + flags);
            }
        }
        check(command(alice, "place " + id + " mirrorx mirrorz") == 0
                && command(alice, "place " + id + " mirrory") == 0
                && command(alice, "place " + id + " 90 180") == 0
                && !PlacementUndo.available(alice), "reject ambiguous or unknown transforms before placement");
    }

    private void history() throws Exception {
        ResourceLocation id = id("history");
        for (int i = 1; i <= 23; i++) {
            save(alice, id, (i - 1) % 10 + 1);
        }
        List<String> versions = CaptureBackups.versions(server, id, false);
        List<String> library = CaptureBackups.versions(server, id, true);
        check(versions.size() == 20 && library.size() == 20 && command(alice, "history " + id) == 40,
                "20 versions per folder via command");
        String oldest = versions.get(19);
        String restore = "restore " + id + " ";
        check(command(alice, restore + versions.get(0)) == 1 && width(data(id)) == 2
                && width(lib(id)) == 2 && TemplateExport.load(server, id).getSize().getX() == 2,
                "history restore updates world, library and cache");
        checkUndo("undo a version restore", alice, id, 1, 3);
        check(command(alice, restore + oldest) == 0 && width(data(id)) == 3,
                "expired selection is rejected instead of shifting to another version");
        String last = CaptureBackups.versions(server, id, false).get(19);
        check(command(alice, restore + last) == 1 && width(data(id)) == 4 && width(lib(id)) == 4,
                "oldest version survives the backup made during restore");
        StructureActions.delete(alice, id);
        check(command(alice, restore + library.get(0)) == 1 && width(data(id)) == 2 && width(lib(id)) == 2,
                "library history recovers a deleted capture");
        check(command(alice, restore + "unknown") == 0 && width(data(id)) == 2,
                "unknown history token does not change current version");
        save(alice, id, 5);
        Files.write(CaptureSelection.last(alice).backup(), new byte[]{1, 2, 3});
        check(command(alice, restore + CaptureBackups.versions(server, id, false).get(0)) == 0
                && width(data(id)) == 5 && width(lib(id)) == 5, "unreadable version refused");
    }

    private void placements() throws Exception {
        ResourceLocation id = id("air");
        world.setBlockAndUpdate(start.east(), Blocks.AIR.defaultBlockState());
        save(alice, id, 3);
        for (int rotation : new int[]{0, 90, 180, 270}) {
            boolean turns = rotation == 90 || rotation == 270;
            BlockPos middle = turns ? target.south() : target.east();
            BlockPos end = turns ? target.south(2) : target.east(2);
            world.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
            world.setBlockAndUpdate(middle, Blocks.EMERALD_BLOCK.defaultBlockState());
            world.setBlockAndUpdate(end, Blocks.DIAMOND_BLOCK.defaultBlockState());
            String place = "place " + id + (rotation == 0 ? "" : " " + rotation);
            check(command(alice, place + " noair") == 1
                    && world.getBlockState(target).is(Blocks.GOLD_BLOCK)
                    && world.getBlockState(middle).is(Blocks.EMERALD_BLOCK)
                    && world.getBlockState(end).is(Blocks.GOLD_BLOCK), "noair rotation " + rotation);
            world.setBlockAndUpdate(middle, Blocks.IRON_BLOCK.defaultBlockState());
            check(command(alice, "unplace") == 1 && world.getBlockState(target).is(Blocks.STONE)
                    && world.getBlockState(middle).is(Blocks.IRON_BLOCK)
                    && world.getBlockState(end).is(Blocks.DIAMOND_BLOCK), "sparse undo " + rotation);
            check(command(alice, place) == 1 && world.getBlockState(middle).isAir()
                    && command(alice, "unplace") == 1 && world.getBlockState(middle).is(Blocks.IRON_BLOCK),
                    "default air replacement and recovery " + rotation);
        }
        check(command(alice, "unplace") == 0 && command(bob, "unplace") == 0, "single use, separate players");
        world.setBlockAndUpdate(target, Blocks.CHEST.defaultBlockState());
        ChestTileEntity chest = (ChestTileEntity) world.getBlockEntity(target);
        chest.setItem(0, new ItemStack(Items.DIAMOND, 8));
        check(command(alice, "place " + id) == 1 && world.getBlockEntity(target) == chest
                && chest.getItem(0).getCount() == 8 && world.getBlockState(target.east(2)).is(Blocks.GOLD_BLOCK)
                && command(alice, "unplace") == 1 && world.getBlockEntity(target) == chest,
                "default protection leaves chest intact while pasting and undoing neighbors");
        check(command(alice, "place " + id + " replacecontainers") == 1, "explicit inventory replacement");
        check(command(bob, "unplace") == 0 && PlacementUndo.available(alice), "other player cannot undo placement");
        check(world.getEntitiesOfClass(ItemEntity.class, new AxisAlignedBB(target)).isEmpty(),
                "no duplicate inventory drops on placement");
        world.setBlockAndUpdate(target.east(2), Blocks.COAL_BLOCK.defaultBlockState());
        check(command(alice, "unplace") == 0 && world.getBlockState(target).is(Blocks.GOLD_BLOCK)
                && world.getBlockState(target.east(2)).is(Blocks.COAL_BLOCK), "conflict blocks the entire terrain undo");
        world.setBlockAndUpdate(target.east(2), Blocks.GOLD_BLOCK.defaultBlockState());
        check(command(alice, "unplace") == 1 && world.getBlockEntity(target) instanceof ChestTileEntity
                && ((ChestTileEntity) world.getBlockEntity(target)).getItem(0).getCount() == 8,
                "tile entity inventory recovered");
        checkUndo("file undo independent of terrain", alice, id, 1, -1);
        ResourceLocation storage = id("storage");
        CaptureSelection.setBounds(alice, target, target);
        command(alice, "save " + storage);
        BlockPos container = target.south(5);
        world.setBlockAndUpdate(container, Blocks.STONE.defaultBlockState());
        StructureActions.place(alice, storage, 0, container, false);
        ChestTileEntity copy = (ChestTileEntity) world.getBlockEntity(container);
        copy.setItem(0, new ItemStack(Items.DIAMOND, 7));
        check(command(alice, "unplace") == 0 && copy.getItem(0).getCount() == 7,
                "inventory edits prevent rollback even with an identical block state");
        copy.setItem(0, new ItemStack(Items.DIAMOND, 8));
        check(command(alice, "unplace") == 1 && world.getBlockState(container).is(Blocks.STONE),
                "retry after restoring inventory contents");
        world.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        world.setBlockAndUpdate(target.east(2), Blocks.STONE.defaultBlockState());
        ArmorStandEntity stand = new ArmorStandEntity(world, 0.5, 181, 0.5);
        world.addFreshEntity(stand);
        CaptureSelection.setBounds(alice, start, start.above().east(2));
        command(alice, "save " + id);
        AxisAlignedBB box = new AxisAlignedBB(target.above()).inflate(0.25);
        PlacementImpact survey = survey(id, target, PlacementMode.SKIP_AIR);
        check(survey.replaced == 2 && world.getEntitiesOfClass(ArmorStandEntity.class, box).isEmpty()
                && world.getBlockState(target).is(Blocks.STONE), "read-only survey spawns no template entities");
        check(command(alice, "place " + id + " aironly") == 0
                && world.getEntitiesOfClass(ArmorStandEntity.class, box).isEmpty(), "aironly does not duplicate entities");
        command(alice, "place " + id + " noair");
        List<ArmorStandEntity> copies = world.getEntitiesOfClass(ArmorStandEntity.class, box);
        check(copies.size() == 1 && command(alice, "unplace") == 1 && copies.get(0).removed && !stand.removed,
                "only the spawned copy is removed");
        AxisAlignedBB rowBox = new AxisAlignedBB(target.above()).expandTowards(0, 0, 2);
        int placed = command(alice, "place " + id + " south=3 noair");
        // The previous undo ran in this same tick. Removed stands still live in the chunk index.
        List<ArmorStandEntity> row = world.getEntitiesOfClass(ArmorStandEntity.class, rowBox, entity -> !entity.removed);
        Set<BlockPos> positions = new HashSet<>();
        for (ArmorStandEntity entity : row) positions.add(entity.blockPosition());
        check(placed == 1 && row.size() == 3 && positions.containsAll(Arrays.asList(target.above(),
                target.above().south(), target.above().south(2))), "one entity per tile, none from preflight: " + positions);
        check(command(alice, "unplace") == 1 && row.size() == 3 && row.stream().allMatch(entity -> entity.removed)
                && !stand.removed, "row undo removes all copies and leaves source entity alone");
        stand.remove();
        ResourceLocation large = id("overflow");
        save(alice, large, 10);
        BlockPos dest = target.above(10);
        world.setBlockAndUpdate(dest, Blocks.GOLD_BLOCK.defaultBlockState());
        survey = survey(large, dest, PlacementMode.SKIP_AIR);
        check(survey.limit == 8 && survey.added == 8 && !survey.overflow(), "exact undo limit excludes matching blocks");
        world.setBlockAndUpdate(dest, Blocks.STONE.defaultBlockState());
        check(StructureActions.place(alice, large, 0, dest, true) == StructureActions.PlaceStatus.UNDO_LIMIT
                && world.getBlockState(dest).is(Blocks.STONE) && world.getBlockState(dest.east(2)).isAir()
                && !PlacementUndo.available(alice), "changed terrain exceeds limit: no partial paste");
        survey = survey(large, dest, PlacementMode.SKIP_AIR);
        check(survey.overflow() && survey.replaced == 1 && survey.added == 8, "overflow counted before placement");
        check(command(alice, "place " + large + " noair") == 0 && command(alice, "place " + large + " noair noundo") == 1
                && !PlacementUndo.available(alice), "explicit over-limit placement has no partial undo");
    }

    private PlacementImpact survey(ResourceLocation id, BlockPos pos, PlacementMode mode) {
        PlacementImpact impact = new PlacementImpact(BuildCaptureConfig.CAPTURE_UNDO_MAX_BLOCKS.get());
        PlacementRequest request = new PlacementRequest(PlacementTransform.IDENTITY, pos, mode,
                Collections.emptyMap(), false, false);
        if (StructureActions.place(alice, id, request, impact) != StructureActions.PlaceStatus.SURVEYED)
            throw new AssertionError("Survey failed: " + id);
        return impact;
    }

    private void safePlacement() throws Exception {
        ResourceLocation id = id("safe");
        BlockPos src = start.above(20);
        world.setBlockAndUpdate(src, Blocks.STONE.defaultBlockState());
        world.setBlockAndUpdate(src.east(2), Blocks.GOLD_BLOCK.defaultBlockState());
        world.setBlockAndUpdate(src.east(3), Blocks.GLASS.defaultBlockState());
        CaptureSelection.setBounds(alice, src, src.east(3));
        command(alice, "save " + id);
        world.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
        world.setBlockAndUpdate(target.east(), Blocks.BRICKS.defaultBlockState());
        world.setBlockAndUpdate(target.east(2), Blocks.BARREL.defaultBlockState());
        world.setBlockAndUpdate(target.east(3), Blocks.WATER.defaultBlockState());
        PlacementImpact full = survey(id, target, PlacementMode.INCLUDE_AIR);
        check(full.added == 1 && full.replaced == 2 && full.protectedCount == 1 && full.unknown == 0
                && full.protectedBlocks.contains(target.east(2)) && full.replacements.contains(target.east())
                && full.replacements.contains(target.east(3)), "survey includes air clears, fluids and protected barrels");
        PlacementImpact skip = survey(id, target, PlacementMode.SKIP_AIR);
        check(skip.added == 1 && skip.replaced == 1 && skip.protectedCount == 1,
                "skip air excludes clears from impact");
        PlacementImpact only = survey(id, target, PlacementMode.AIR_ONLY);
        check(only.added == 1 && only.replaced == 0 && only.skipped == 1 && only.protectedCount == 1,
                "air only skips water and tracks protection separately");
        check(command(alice, "place " + id + " aironly noair") == 0
                && command(alice, "place " + id + " replacecontainers aironly") == 0, "ambiguous modes rejected");
        check(command(alice, "place " + id + " aironly") == 1 && world.getBlockState(target).is(Blocks.STONE)
                && world.getBlockState(target.east()).is(Blocks.BRICKS) && world.getBlockState(target.east(2)).is(Blocks.BARREL)
                && world.getBlockState(target.east(3)).is(Blocks.WATER), "aironly fills gaps without touching other cells");
        world.setBlockAndUpdate(target.east(3), Blocks.CHEST.defaultBlockState());
        check(command(alice, "place " + id + " aironly") == 0 && command(alice, "unplace") == 1
                && world.getBlockState(target).isAir() && world.getBlockState(target.east(3)).is(Blocks.CHEST),
                "empty paste preserves previous undo and skipped blocks stay editable");
        world.setBlockAndUpdate(target.east(), Blocks.CHEST.defaultBlockState());
        check(command(alice, "place " + id) == 1 && world.getBlockState(target.east()).is(Blocks.CHEST)
                && world.getBlockState(target.east(3)).is(Blocks.CHEST) && command(alice, "unplace") == 1,
                "new containers protected after survey under both air and solid template cells");
        PlacementRequest mirror = new PlacementRequest(new PlacementTransform(1, net.minecraft.util.Mirror.FRONT_BACK),
                target, PlacementMode.SKIP_AIR, Collections.singletonMap(Blocks.STONE, Blocks.DIAMOND_BLOCK), false, false);
        world.setBlockAndUpdate(target.south(3), Blocks.DIAMOND_BLOCK.defaultBlockState());
        PlacementImpact rotated = new PlacementImpact(8);
        check(StructureActions.place(alice, id, mirror, rotated) == StructureActions.PlaceStatus.SURVEYED
                && !rotated.replacements.contains(target.south(3)) && !rotated.replacements.contains(target.south(2))
                && rotated.added + rotated.replaced == 2, "mirrored survey compares final palette after rotation");
    }

    private void materials() {
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState();
        BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        BlockState single = Blocks.SPRUCE_SLAB.defaultBlockState();
        BlockState snow = Blocks.SNOW.defaultBlockState();
        BlockState plant = Blocks.ROSE_BUSH.defaultBlockState();
        BlockState[] states = {
                door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER),
                door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
                bed.setValue(BlockStateProperties.BED_PART, BedPart.FOOT),
                bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD),
                single.setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE),
                snow.setValue(BlockStateProperties.LAYERS, 6),
                Blocks.OAK_SIGN.defaultBlockState(), Blocks.OAK_WALL_SIGN.defaultBlockState(),
                Blocks.POTTED_POPPY.defaultBlockState(), Blocks.WATER.defaultBlockState(),
                Blocks.SEA_PICKLE.defaultBlockState().setValue(BlockStateProperties.PICKLES, 3),
                Blocks.TURTLE_EGG.defaultBlockState().setValue(BlockStateProperties.EGGS, 4),
                plant.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER),
                plant.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
                bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD)
        };
        int[] pos = new int[states.length];
        for (int i = 0; i < pos.length; i++) pos[i] = PreviewPacking.pack(i, 0, 0);
        pos[1] = PreviewPacking.pack(0, 1, 0);
        pos[2] = PreviewPacking.pack(4, 1, 0);
        pos[3] = PreviewPacking.pack(3, 1, 0);
        pos[13] = PreviewPacking.pack(12, 1, 0);
        pos[14] = PreviewPacking.pack(1023, 1, 0);
        Map<Integer, Integer> index = new HashMap<>();
        for (int i = 0; i < pos.length; i++) index.put(pos[i], i);
        BlueprintMaterials plan = new BlueprintMaterials(2, pos, i -> states[i], p -> index.getOrDefault(p, -1));
        Map<IItemProvider, Integer> all = plan.counts.quantities(MaterialCounts.ALL, true);
        Map<IItemProvider, Integer> remaining = plan.counts.quantities(MaterialCounts.ALL, false);
        check(remaining.isEmpty() && all.get(Items.SPRUCE_SLAB) == 2 && all.get(Items.SNOW) == 6
                && all.get(Items.TURTLE_EGG) == 4 && all.get(Items.SEA_PICKLE) == 3,
                "design counts multi-item cells before any chunk is checked");
        check(all.get(Items.SPRUCE_DOOR) == 1 && all.get(Items.ROSE_BUSH) == 1 && all.get(Items.RED_BED) == 2
                && plan.counts.quantities(1, true).equals(Collections.singletonMap(Items.RED_BED, 2)),
                "paired doors, tall plants and west-facing beds count once; isolated head still counted");
        check(all.get(Items.OAK_SIGN) == 2 && all.get(Items.POPPY) == 1 && all.get(Items.FLOWER_POT) == 1
                && all.get(Blocks.WATER) == 1 && !all.containsKey(Items.AIR),
                "combine sign variants, split potted plants and name non-item blocks");
        for (int i = 0; i < pos.length; i++) plan.observe(i, Blocks.AIR.defaultBlockState());
        check(remaining.equals(all), "empty destination requires full material list");
        plan.observe(4, single);
        plan.observe(5, snow.setValue(BlockStateProperties.LAYERS, 3));
        plan.observe(8, Blocks.FLOWER_POT.defaultBlockState());
        check(remaining.get(Items.SPRUCE_SLAB) == 1 && remaining.get(Items.SNOW) == 3
                && remaining.get(Items.POPPY) == 1 && !remaining.containsKey(Items.FLOWER_POT),
                "subtract existing half slab, snow layers and empty pot");
        plan.observe(5, snow.setValue(BlockStateProperties.LAYERS, 5));
        plan.observe(0, door.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        plan.observe(8, Blocks.POTTED_POPPY.defaultBlockState());
        check(remaining.get(Items.SNOW) == 1 && !remaining.containsKey(Items.SPRUCE_DOOR)
                && !remaining.containsKey(Items.POPPY), "partial progress updates even while adjustment state persists");
        plan.observe(6, null);
        plan.observe(7, Blocks.OAK_WALL_SIGN.defaultBlockState());
        check(!remaining.containsKey(Items.OAK_SIGN) && all.get(Items.OAK_SIGN) == 2,
                "unloading removes only the observed demand, not the design");
        PackingList<IItemProvider> list = new PackingList<>(all, Collections.singletonMap(Items.OAK_SIGN, 1),
                key -> key.asItem() == Items.AIR ? 0 : new ItemStack(key).getMaxStackSize(),
                Comparator.comparing(Object::toString), false);
        check(list.unmapped == 1 && list.rows.stream().anyMatch(row -> row.material == Items.RED_BED && row.capacity == 1)
                && list.rows.stream().anyMatch(row -> row.material == Items.OAK_SIGN && row.capacity == 16 && row.bring == 1)
                && list.rows.stream().anyMatch(row -> row.material == Items.SPRUCE_SLAB && row.capacity == 64),
                "real Minecraft item capacities and combined sign inventory");
        for (int i = 0; i < pos.length; i++) plan.observe(i, states[i]);
        check(remaining.isEmpty() && !all.isEmpty() && plan.counts.quantities(0, false).isEmpty()
                && plan.counts.quantities(1, false).isEmpty(), "finished plan clears outstanding totals on both layers");
    }

    private void tiledPlacement() throws Exception {
        ResourceLocation id = id("tiles");
        BlockPos src = start.above(28);
        world.setBlockAndUpdate(src, Blocks.GOLD_BLOCK.defaultBlockState());
        world.setBlockAndUpdate(src.east(2), Blocks.OAK_PLANKS.defaultBlockState());
        CaptureSelection.setBounds(alice, src, src.east(2));
        check(command(alice, "save " + id) == 1, "save asymmetric tile");
        byte[] original = Files.readAllBytes(data(id));
        String place = "place " + id + " noair ";
        for (String invalid : new String[]{"east=1", "west=-2", "up=0", "east=65", "down=999999999999",
                "east=2 west=2", "north=2 north=3", "east=2 up=2 north=2", "up=9 east=8", "bad=2"}) {
            check(command(alice, place + invalid) == 0, "reject invalid tiling: " + invalid);
        }
        for (BlockPos p : BlockPos.betweenClosed(target.west(3), target.east(2).above())) {
            world.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        }
        world.setBlockAndUpdate(target.west(2).above(), Blocks.IRON_BLOCK.defaultBlockState());
        check(command(alice, place + "up=2 mirrorx west=2") == 1
                && world.getBlockState(target).is(Blocks.OAK_PLANKS)
                && world.getBlockState(target.east(2)).is(Blocks.GOLD_BLOCK)
                && world.getBlockState(target.west(3).above()).is(Blocks.OAK_PLANKS)
                && world.getBlockState(target.west(2).above()).is(Blocks.IRON_BLOCK)
                && world.getBlockState(target.west().above()).is(Blocks.GOLD_BLOCK),
                "command pastes a mirrored wall at the exact combined undo limit");
        world.setBlockAndUpdate(target.west().above(), Blocks.BRICKS.defaultBlockState());
        check(command(alice, "unplace") == 0 && world.getBlockState(target).is(Blocks.OAK_PLANKS),
                "conflict in the last tile prevents undo of the first tile");
        world.setBlockAndUpdate(target.west().above(), Blocks.GOLD_BLOCK.defaultBlockState());
        check(command(alice, "unplace") == 1 && world.getBlockState(target).isAir()
                && world.getBlockState(target.west().above()).isAir() && !PlacementUndo.available(alice),
                "one undo restores the entire wall");

        BlockPos first = target.above(30);
        BlockPos last = first.east().north(3);
        world.setBlockAndUpdate(last, Blocks.BRICKS.defaultBlockState());
        world.setBlockAndUpdate(last.south(2), Blocks.CHEST.defaultBlockState());
        ChestTileEntity storage = (ChestTileEntity) world.getBlockEntity(last.south(2));
        storage.setItem(0, new ItemStack(Items.APPLE, 4));
        PlacementRequest floor = new PlacementRequest(new PlacementTransform(1, net.minecraft.util.Mirror.FRONT_BACK),
                first, PlacementMode.AIR_ONLY, Collections.singletonMap(Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS),
                false, false, TileGrid.create(1, 0, -1));
        PlacementImpact impact = new PlacementImpact(8);
        check(StructureActions.place(alice, id, floor, impact) == StructureActions.PlaceStatus.SURVEYED
                && impact.added == 6 && impact.skipped == 1 && impact.replaced == 0 && impact.protectedCount == 1
                && impact.protectedBlocks.contains(last.south(2)) && world.getBlockState(first).isAir(),
                "survey covers all four rotated footprints, including far chest");
        check(StructureActions.place(alice, id, floor, null) == StructureActions.PlaceStatus.PLACED
                && world.getBlockState(first).is(Blocks.SPRUCE_PLANKS) && world.getBlockState(first.south(2)).is(Blocks.GOLD_BLOCK)
                && world.getBlockState(first.north(3)).is(Blocks.SPRUCE_PLANKS) && world.getBlockState(first.east()).is(Blocks.SPRUCE_PLANKS)
                && world.getBlockState(last).is(Blocks.BRICKS) && world.getBlockEntity(last.south(2)) == storage,
                "rotated stride, mirror, palette and aironly apply to each tile");
        storage.setItem(0, new ItemStack(Items.APPLE, 2));
        check(StructureActions.place(alice, id, floor, null) == StructureActions.PlaceStatus.UNCHANGED
                && command(alice, "unplace") == 1 && storage.getItem(0).getCount() == 2
                && world.getBlockState(first).isAir() && world.getBlockState(first.north(3)).isAir(),
                "empty grid preserves undo, including changes to protected storage");

        BlockPos edge = target.above(75);
        PlacementRequest ceiling = new PlacementRequest(PlacementTransform.IDENTITY, edge, PlacementMode.SKIP_AIR,
                Collections.emptyMap(), false, true, TileGrid.create(0, 1, 0));
        check(StructureActions.place(alice, id, ceiling, null) == StructureActions.PlaceStatus.OUT_OF_WORLD
                && world.getBlockState(edge).isAir(), "last tile over build height rejects whole array");
        PlacementRequest far = new PlacementRequest(PlacementTransform.IDENTITY, alice.blockPosition().east(254),
                PlacementMode.SKIP_AIR, Collections.emptyMap(), false, true, TileGrid.create(1, 0, 0));
        check(StructureActions.place(alice, id, far, null) == StructureActions.PlaceStatus.TOO_FAR,
                "distance is checked at every tile origin");
        BlockPos prior = target.above(40);
        check(StructureActions.place(alice, id, 0, prior, true) == StructureActions.PlaceStatus.PLACED,
                "remember previous paste before rejected row");
        BlockPos fifth = target.east(12);
        for (int i = 0; i < 12; i++) world.setBlockAndUpdate(target.east(i), Blocks.AIR.defaultBlockState());
        world.setBlockAndUpdate(fifth, Blocks.GOLD_BLOCK.defaultBlockState());
        world.setBlockAndUpdate(fifth.east(2), Blocks.OAK_PLANKS.defaultBlockState());
        PlacementRequest row = new PlacementRequest(PlacementTransform.IDENTITY, target, PlacementMode.SKIP_AIR,
                Collections.emptyMap(), false, false, TileGrid.create(4, 0, 0));
        PlacementImpact atLimit = new PlacementImpact(8);
        check(StructureActions.place(alice, id, row, atLimit) == StructureActions.PlaceStatus.SURVEYED
                && atLimit.added == 8 && !atLimit.overflow(), "matching end tile excluded from combined undo budget");
        world.setBlockAndUpdate(fifth, Blocks.BRICKS.defaultBlockState());
        check(command(alice, place + "east=5") == 0 && world.getBlockState(target).isAir()
                && world.getBlockState(target.east(9)).isAir() && world.getBlockState(fifth).is(Blocks.BRICKS)
                && command(alice, "unplace") == 1 && world.getBlockState(prior).isAir(),
                "last tile grows beyond undo limit: no partial row, previous undo preserved");
        check(command(alice, place + "east=5 noundo") == 1 && world.getBlockState(target).is(Blocks.GOLD_BLOCK)
                && world.getBlockState(fifth).is(Blocks.GOLD_BLOCK) && !PlacementUndo.available(alice),
                "explicit noundo places the complete over-limit row");
        check(Arrays.equals(original, Files.readAllBytes(data(id))) && Arrays.equals(original, Files.readAllBytes(lib(id))),
                "tile operations leave both NBT files byte-identical");
    }
}
