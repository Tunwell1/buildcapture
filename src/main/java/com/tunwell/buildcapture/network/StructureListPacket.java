package com.tunwell.buildcapture.network;

import com.tunwell.buildcapture.capture.StructureCatalog;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Sends the structure browser contents from the server to one client. */
public final class StructureListPacket {
    public static final int MAX_ENTRIES = 4096;
    private final List<StructureCatalog.Entry> entries;
    private final String libraryPath;
    private final boolean canUndo;
    private final int undoDepth;
    private final int total;

    public StructureListPacket(List<StructureCatalog.Entry> entries, String libraryPath,
                               boolean canUndo, int undoDepth, int total) {
        this.entries = entries;
        this.libraryPath = libraryPath;
        this.canUndo = canUndo;
        this.undoDepth = undoDepth;
        this.total = total;
    }

    public static void encode(StructureListPacket message, PacketBuffer buffer) {
        buffer.writeVarInt(message.entries.size());
        for (StructureCatalog.Entry entry : message.entries) {
            buffer.writeUtf(entry.id().toString(), 256);
            buffer.writeBoolean(entry.inWorld());
            buffer.writeBoolean(entry.inLibrary());
            buffer.writeVarInt(entry.size().getX());
            buffer.writeVarInt(entry.size().getY());
            buffer.writeVarInt(entry.size().getZ());
            buffer.writeVarInt((int) Math.min(Integer.MAX_VALUE, entry.bytes()));
            buffer.writeLong(entry.modified());
        }
        buffer.writeUtf(message.libraryPath, 512);
        buffer.writeBoolean(message.canUndo);
        buffer.writeVarInt(message.undoDepth);
        buffer.writeVarInt(message.total);
    }

    public static StructureListPacket decode(PacketBuffer buffer) {
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_ENTRIES) throw new IllegalArgumentException("Catalog size");
        List<StructureCatalog.Entry> entries = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            ResourceLocation id = ResourceLocation.tryParse(buffer.readUtf(256));
            boolean world = buffer.readBoolean();
            boolean library = buffer.readBoolean();
            int x = buffer.readVarInt();
            int y = buffer.readVarInt();
            int z = buffer.readVarInt();
            int bytes = buffer.readVarInt();
            long modified = buffer.readLong();
            if (id != null) {
                entries.add(new StructureCatalog.Entry(id, world, library,
                        new BlockPos(x, y, z), bytes, modified));
            }
        }
        String libraryPath = buffer.readUtf(512);
        boolean canUndo = buffer.readBoolean();
        int undoDepth = buffer.readVarInt();
        int total = buffer.readVarInt();
        if (undoDepth < 0 || undoDepth > 32 || total < count) throw new IllegalArgumentException("Catalog metadata");
        return new StructureListPacket(entries, libraryPath, canUndo, undoDepth, total);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.tunwell.buildcapture.client.ClientStructureList
                        .set(this.entries, this.libraryPath, this.canUndo, this.undoDepth, this.total)));
        context.setPacketHandled(true);
    }
}
