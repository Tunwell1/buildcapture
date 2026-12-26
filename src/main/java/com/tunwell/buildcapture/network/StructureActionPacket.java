package com.tunwell.buildcapture.network;

import com.tunwell.buildcapture.capture.CaptureBackups;
import com.tunwell.buildcapture.capture.CaptureExporter;
import com.tunwell.buildcapture.capture.MaterialPalette;
import com.tunwell.buildcapture.capture.StructureActions;
import com.tunwell.buildcapture.command.CaptureCommand;
import net.minecraft.block.Block;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.Collections;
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
        PLACE_NO_AIR,
        UNPLACE,
        HISTORY,
        RESTORE
    }

    private final Action action;
    @Nullable
    private final String id;
    private final int rotation;
    private final BlockPos pos;
    private final String token;
    private final Map<Block, Block> changes;

    private StructureActionPacket(Action action, @Nullable String id, int rotation, BlockPos pos) {
        this(action, id, rotation, pos, "", Collections.emptyMap());
    }

    private StructureActionPacket(Action action, @Nullable String id, int rotation, BlockPos pos, String token,
                                  Map<Block, Block> changes) {
        this.action = action;
        this.id = id;
        this.rotation = rotation;
        this.pos = pos;
        this.token = token;
        this.changes = changes;
    }

    public static StructureActionPacket list() {
        return new StructureActionPacket(Action.LIST, null, 0, BlockPos.ZERO);
    }

    public static StructureActionPacket place(String id, int rotationSteps, BlockPos pos, boolean skipAir,
                                              Map<Block, Block> changes) {
        return new StructureActionPacket(skipAir ? Action.PLACE_NO_AIR : Action.PLACE, id, rotationSteps, pos,
                "", changes);
    }

    public static StructureActionPacket unplace() {
        return new StructureActionPacket(Action.UNPLACE, null, 0, BlockPos.ZERO);
    }

    public static StructureActionPacket history(String id) {
        return new StructureActionPacket(Action.HISTORY, id, 0, BlockPos.ZERO);
    }

    public static StructureActionPacket restore(String id, String token) {
        return new StructureActionPacket(Action.RESTORE, id, 0, BlockPos.ZERO, token, Collections.emptyMap());
    }

    public static StructureActionPacket delete(String id) {
        return new StructureActionPacket(Action.DELETE, id, 0, BlockPos.ZERO);
    }

    public static StructureActionPacket undo() {
        return new StructureActionPacket(Action.UNDO, null, 0, BlockPos.ZERO);
    }

    public static void encode(StructureActionPacket message, PacketBuffer buffer) {
        buffer.writeByte(message.action.ordinal());
        buffer.writeUtf(message.id == null ? "" : message.id, 256);
        buffer.writeVarInt(message.rotation);
        buffer.writeBlockPos(message.pos);
        if (message.action == Action.RESTORE) {
            buffer.writeUtf(message.token, 20);
        } else if (message.action == Action.PLACE || message.action == Action.PLACE_NO_AIR) {
            buffer.writeVarInt(message.changes.size());
            message.changes.forEach((from, to) -> {
                buffer.writeResourceLocation(Registry.BLOCK.getKey(from));
                buffer.writeResourceLocation(Registry.BLOCK.getKey(to));
            });
        }
    }

    public static StructureActionPacket decode(PacketBuffer buffer) {
        int ordinal = buffer.readUnsignedByte();
        String id = buffer.readUtf(256);
        int rotation = buffer.readVarInt();
        BlockPos pos = buffer.readBlockPos();
        if (ordinal >= Action.values().length) {
            throw new IllegalArgumentException("Unknown structure action: " + ordinal);
        }
        Action action = Action.values()[ordinal];
        Map<Block, Block> changes = Collections.emptyMap();
        if (action == Action.PLACE || action == Action.PLACE_NO_AIR) {
            int count = buffer.readVarInt();
            if (count < 0 || count > MaterialPalette.MAX_CHANGES) throw new IllegalArgumentException("Palette size");
            changes = new HashMap<>();
            for (int i = 0; i < count; i++) {
                Block from = Registry.BLOCK.get(buffer.readResourceLocation());
                Block to = Registry.BLOCK.get(buffer.readResourceLocation());
                changes.put(from, to);
            }
        }
        return new StructureActionPacket(action, id.isEmpty() ? null : id,
                rotation, pos, action == Action.RESTORE ? buffer.readUtf(20) : "", changes);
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
                return;
            }
            ResourceLocation parsed = id == null ? null : ResourceLocation.tryParse(id);
            switch (action) {
                case LIST:
                    StructureActions.sendList(player);
                    break;
                case PLACE:
                case PLACE_NO_AIR:
                    CaptureCommand.placeAt(player, parsed, rotation, pos, action == Action.PLACE_NO_AIR, changes);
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
                case UNDO:
                    StructureActions.undo(player);
                    break;
                default:
                    break;
            }
        });
        context.setPacketHandled(true);
    }
}
