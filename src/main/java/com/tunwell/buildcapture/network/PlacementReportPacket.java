package com.tunwell.buildcapture.network;

import com.tunwell.buildcapture.capture.PlacementImpact;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/** A read-only survey or the outcome of a confirmed paste. Never sends block entity data. */
public final class PlacementReportPacket {
    private final int serial;
    @Nullable private final PlacementImpact impact;
    private final boolean placed;

    public PlacementReportPacket(int serial, @Nullable PlacementImpact impact, boolean placed) {
        this.serial = serial;
        this.impact = impact;
        this.placed = placed;
    }

    public static void encode(PlacementReportPacket message, PacketBuffer buffer) {
        buffer.writeVarInt(message.serial);
        PlacementImpact report = message.impact;
        buffer.writeBoolean(report != null);
        if (report == null) {
            buffer.writeBoolean(message.placed);
            return;
        }
        buffer.writeVarInt(report.limit);
        buffer.writeVarInt(report.added);
        buffer.writeVarInt(report.replaced);
        buffer.writeVarInt(report.protectedCount);
        buffer.writeVarInt(report.skipped);
        buffer.writeVarInt(report.unknown);
        writePositions(buffer, report.replacements);
        writePositions(buffer, report.protectedBlocks);
    }

    private static void writePositions(PacketBuffer buffer, List<BlockPos> positions) {
        buffer.writeVarInt(positions.size());
        for (BlockPos pos : positions) buffer.writeBlockPos(pos);
    }

    private static void readPositions(PacketBuffer buffer, List<BlockPos> positions) {
        int count = buffer.readVarInt();
        if (count < 0 || count > PlacementImpact.MAX_MARKERS) throw new IllegalArgumentException("Overlay size");
        for (int i = 0; i < count; i++) positions.add(buffer.readBlockPos());
    }

    public static PlacementReportPacket decode(PacketBuffer buffer) {
        int serial = buffer.readVarInt();
        if (!buffer.readBoolean()) return new PlacementReportPacket(serial, null, buffer.readBoolean());
        PlacementImpact report = new PlacementImpact(buffer.readVarInt());
        report.added = buffer.readVarInt();
        report.replaced = buffer.readVarInt();
        report.protectedCount = buffer.readVarInt();
        report.skipped = buffer.readVarInt();
        report.unknown = buffer.readVarInt();
        readPositions(buffer, report.replacements);
        readPositions(buffer, report.protectedBlocks);
        return new PlacementReportPacket(serial, report, false);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.tunwell.buildcapture.client.PreviewSurvey.receive(serial, impact, placed)));
        context.setPacketHandled(true);
    }
}
