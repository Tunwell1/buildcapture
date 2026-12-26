package com.tunwell.buildcapture.network;

import com.tunwell.buildcapture.core.IsometricImage;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/** Only RGB pixels travel to the browser, never block entities or template data. */
public final class ThumbnailPacket {
    private final int request;
    private final int[] pixels;

    public ThumbnailPacket(int request, int[] pixels) {
        this.request = request;
        this.pixels = pixels;
    }

    public static void encode(ThumbnailPacket message, PacketBuffer buffer) {
        buffer.writeVarInt(message.request);
        buffer.writeVarIntArray(message.pixels);
    }

    public static ThumbnailPacket decode(PacketBuffer buffer) {
        return new ThumbnailPacket(buffer.readVarInt(), buffer.readVarIntArray(IsometricImage.SIDE * IsometricImage.SIDE));
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.tunwell.buildcapture.client.Thumbnails.receive(request, pixels)));
        context.setPacketHandled(true);
    }
}
