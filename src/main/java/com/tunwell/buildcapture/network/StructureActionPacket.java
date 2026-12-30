package com.tunwell.buildcapture.network;

import com.tunwell.buildcapture.capture.CaptureBackups;
import com.tunwell.buildcapture.capture.CaptureExporter;
import com.tunwell.buildcapture.capture.MaterialPalette;
import com.tunwell.buildcapture.capture.PlacementImpact;
import com.tunwell.buildcapture.capture.PlacementMode;
import com.tunwell.buildcapture.capture.PlacementRequest;
import com.tunwell.buildcapture.capture.PlacementTransform;
import com.tunwell.buildcapture.capture.StructureActions;
import com.tunwell.buildcapture.command.CaptureCommand;
import com.tunwell.buildcapture.config.BuildCaptureConfig;
import com.tunwell.buildcapture.core.TileGrid;
import net.minecraft.block.Block;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** One click in the structure browser: refresh, place, delete or undo. */
public final class StructureActionPacket {
    public enum Action {
        LIST,
        PLACE,
        DELETE,
        UNDO,
        SURVEY,
        UNPLACE,
        HISTORY,
        RESTORE,
        RENAME
    }

    private final Action action;
    @Nullable
    private final String id;
    @Nullable private final PlacementRequest placement;
    private final int serial;
    private final String token;

    private StructureActionPacket(Action action, @Nullable String id) {
        this(action, id, null, 0, "");
    }

    private StructureActionPacket(Action action, @Nullable String id, @Nullable PlacementRequest placement,
                                  int serial, String token) {
        this.action = action;
        this.id = id;
        this.placement = placement;
        this.serial = serial;
        this.token = token;
    }

    public static StructureActionPacket list() {
        return new StructureActionPacket(Action.LIST, null);
    }

    public static StructureActionPacket place(String id, PlacementRequest request, int serial) {
        return new StructureActionPacket(Action.PLACE, id, request, serial, "");
    }

    public static StructureActionPacket survey(String id, PlacementRequest request, int serial) {
        return new StructureActionPacket(Action.SURVEY, id, request, serial, "");
    }

    public static StructureActionPacket unplace() {
        return new StructureActionPacket(Action.UNPLACE, null);
    }

    public static StructureActionPacket history(String id) {
        return new StructureActionPacket(Action.HISTORY, id);
    }

    public static StructureActionPacket restore(String id, String token) {
        return new StructureActionPacket(Action.RESTORE, id, null, 0, token);
    }

    public static StructureActionPacket rename(String id, String destination) {
        return new StructureActionPacket(Action.RENAME, id, null, 0, destination);
    }

    public static StructureActionPacket delete(String id) {
        return new StructureActionPacket(Action.DELETE, id);
    }

    public static StructureActionPacket undo() {
        return new StructureActionPacket(Action.UNDO, null);
    }

    public static void encode(StructureActionPacket message, PacketBuffer buffer) {
        buffer.writeByte(message.action.ordinal());
        buffer.writeUtf(message.id == null ? "" : message.id, 256);
        if (message.action == Action.RENAME) {
            buffer.writeUtf(message.token, 256);
        } else if (message.action == Action.RESTORE) {
            buffer.writeUtf(message.token, 20);
        } else if (message.placement != null) {
            PlacementRequest request = message.placement;
            buffer.writeVarInt(message.serial);
            buffer.writeByte(request.transform.steps);
            buffer.writeByte(request.transform.mirror.ordinal());
            buffer.writeBlockPos(request.origin);
            buffer.writeByte(request.mode.ordinal());
            buffer.writeBoolean(request.allowOverflow);
            for (int axis = 0; axis < 3; axis++) buffer.writeByte(request.grid.steps(axis));
            buffer.writeVarInt(request.changes.size());
            request.changes.forEach((from, to) -> {
                buffer.writeResourceLocation(Registry.BLOCK.getKey(from));
                buffer.writeResourceLocation(Registry.BLOCK.getKey(to));
            });
        }
    }

    public static StructureActionPacket decode(PacketBuffer buffer) {
        int ordinal = buffer.readUnsignedByte();
        String id = buffer.readUtf(256);
        if (ordinal >= Action.values().length) {
            throw new IllegalArgumentException("Unknown structure action: " + ordinal);
        }
        Action action = Action.values()[ordinal];
        if (action == Action.PLACE || action == Action.SURVEY) {
            int serial = buffer.readVarInt();
            int steps = buffer.readUnsignedByte();
            int mirror = buffer.readUnsignedByte();
            if (steps > 3 || mirror >= Mirror.values().length) {
                throw new IllegalArgumentException("Invalid placement transform");
            }
            PlacementTransform transform = new PlacementTransform(steps, Mirror.values()[mirror]);
            BlockPos pos = buffer.readBlockPos();
            int mode = buffer.readUnsignedByte();
            if (mode >= PlacementMode.values().length) throw new IllegalArgumentException("Invalid placement mode");
            boolean allowOverflow = buffer.readBoolean();
            TileGrid grid = TileGrid.create(buffer.readByte(), buffer.readByte(), buffer.readByte());
            if (grid == null) throw new IllegalArgumentException("Invalid tile grid");
            int count = buffer.readVarInt();
            if (count < 0 || count > MaterialPalette.MAX_CHANGES) throw new IllegalArgumentException("Palette size");
            Map<Block, Block> changes = new HashMap<>();
            for (int i = 0; i < count; i++) {
                Block from = Registry.BLOCK.get(buffer.readResourceLocation());
                Block to = Registry.BLOCK.get(buffer.readResourceLocation());
                changes.put(from, to);
            }
            PlacementRequest request = new PlacementRequest(transform, pos, PlacementMode.values()[mode],
                    changes, false, allowOverflow, grid);
            return new StructureActionPacket(action, id, request, serial, "");
        }
        if (action == Action.RESTORE) return restore(id, buffer.readUtf(20));
        if (action == Action.RENAME) return rename(id, buffer.readUtf(256));
        return new StructureActionPacket(action, id.isEmpty() ? null : id);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayerEntity player = context.getSender();
        if (player == null) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> {
            if (!player.hasPermissions(2)) {
                player.sendMessage(new TranslationTextComponent(
                        "buildcapture.capture.need_op"), Util.NIL_UUID);
                if (placement != null) reply(player, null, false);
                return;
            }
            ResourceLocation parsed = id == null ? null : ResourceLocation.tryParse(id);
            switch (action) {
                case LIST:
                    StructureActions.sendList(player);
                    break;
                case PLACE:
                    reply(player, null, CaptureCommand.placeAt(player, parsed, placement) == 1);
                    break;
                case SURVEY:
                    PlacementImpact report = new PlacementImpact(BuildCaptureConfig.CAPTURE_UNDO_MAX_BLOCKS.get());
                    boolean ok = StructureActions.place(player, parsed, placement, report) == StructureActions.PlaceStatus.SURVEYED;
                    reply(player, ok ? report : null, false);
                    break;
                case UNPLACE:
                    CaptureCommand.unplace(player);
                    StructureActions.sendList(player);
                    break;
                case HISTORY:
                    if (parsed != null && CaptureExporter.isSafeId(parsed)) {
                        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                                new HistoryPacket(id, CaptureBackups.versions(player.getServer(), parsed, false),
                                        CaptureBackups.versions(player.getServer(), parsed, true)));
                    }
                    break;
                case RESTORE:
                    CaptureCommand.restore(player, parsed, token);
                    StructureActions.sendList(player);
                    break;
                case DELETE:
                    StructureActions.delete(player, parsed);
                    break;
                case RENAME:
                    CaptureCommand.rename(player, parsed, ResourceLocation.tryParse(token));
                    break;
                case UNDO:
                    StructureActions.undo(player);
                    break;
                default:
                    break;
            }
        });
        context.setPacketHandled(true);
    }

    private void reply(ServerPlayerEntity player, @Nullable PlacementImpact report, boolean placed) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PlacementReportPacket(serial, report, placed));
    }
}
