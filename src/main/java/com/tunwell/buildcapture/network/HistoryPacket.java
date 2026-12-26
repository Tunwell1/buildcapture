package com.tunwell.buildcapture.network;

import com.tunwell.buildcapture.capture.CaptureBackups;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class HistoryPacket {
    private final String id;
    private final List<String> world;
    private final List<String> library;

    public HistoryPacket(String id, List<String> world, List<String> library) {
        this.id = id;
        this.world = world;
        this.library = library;
    }

    public static void encode(HistoryPacket message, PacketBuffer buffer) {
        buffer.writeUtf(message.id, 256);
        write(buffer, message.world);
        write(buffer, message.library);
    }

    private static void write(PacketBuffer buffer, List<String> versions) {
        buffer.writeVarInt(versions.size());
        for (String token : versions) {
            buffer.writeUtf(token, 20);
        }
    }

    public static HistoryPacket decode(PacketBuffer buffer) {
        return new HistoryPacket(buffer.readUtf(256), read(buffer), read(buffer));
    }

    private static List<String> read(PacketBuffer buffer) {
        int count = buffer.readVarInt();
        if (count < 0 || count > CaptureBackups.KEEP) {
            throw new IllegalArgumentException("Invalid history length");
        }
        List<String> versions = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String token = buffer.readUtf(20);
            if (token.matches("[wl][0-9]{8}-[0-9]{6}-[0-9]{3}")) {
                versions.add(token);
            }
        }
        return versions;
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.tunwell.buildcapture.client.HistoryScreen.receive(id, world, library)));
        context.setPacketHandled(true);
    }
}
