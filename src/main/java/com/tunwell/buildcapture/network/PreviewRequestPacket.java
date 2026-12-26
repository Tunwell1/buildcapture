package com.tunwell.buildcapture.network;

import com.tunwell.buildcapture.capture.StructureActions;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/** Asks the server for the block list of a structure so it can be ghosted. */
public final class PreviewRequestPacket {
    private final String id;
    private final int thumbnail;

    public PreviewRequestPacket(String id) {
        this(id, 0);
    }

    public PreviewRequestPacket(String id, int thumbnail) {
        this.id = id;
        this.thumbnail = thumbnail;
    }

    public static void encode(PreviewRequestPacket message, PacketBuffer buffer) {
        buffer.writeUtf(message.id, 256);
        buffer.writeVarInt(message.thumbnail);
    }

    public static PreviewRequestPacket decode(PacketBuffer buffer) {
        return new PreviewRequestPacket(buffer.readUtf(256), buffer.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayerEntity player = context.getSender();
        if (player == null) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> {
            if (player.hasPermissions(2)) {
                if (thumbnail == 0) StructureActions.sendPreview(player, ResourceLocation.tryParse(id));
                else StructureActions.sendThumbnail(player, ResourceLocation.tryParse(id), thumbnail);
            }
        });
        context.setPacketHandled(true);
    }
}
