package com.tunwell.buildcapture.network;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/** Successful server rename; clients migrate only their own browser metadata. */
public final class StructureRenamedPacket {
    private final String from, to;

    public StructureRenamedPacket(String from, String to) {
        this.from = from;
        this.to = to;
    }

    public static void encode(StructureRenamedPacket message, PacketBuffer buffer) {
        buffer.writeUtf(message.from, 256);
        buffer.writeUtf(message.to, 256);
    }

    public static StructureRenamedPacket decode(PacketBuffer buffer) {
        return new StructureRenamedPacket(buffer.readUtf(256), buffer.readUtf(256));
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.tunwell.buildcapture.client.CaptureScreen.renamed(from, to)));
        context.setPacketHandled(true);
    }
}
