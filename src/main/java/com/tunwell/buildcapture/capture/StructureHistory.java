package com.tunwell.buildcapture.capture;

import com.tunwell.buildcapture.BuildCapture;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class StructureHistory {
    private StructureHistory() {
    }

    /** Read first: backing up the current version can prune the selected oldest file. */
    @Nullable
    public static CaptureExporter.Result restore(ServerPlayerEntity player, ResourceLocation id, String token) {
        MinecraftServer server = player.getServer();
        Path path = CaptureBackups.version(server, id, token);
        if (path == null) {
            return null;
        }
        CompoundNBT nbt;
        BlockPos size;
        try (InputStream in = Files.newInputStream(path)) {
            nbt = CompressedStreamTools.readCompressed(in);
            if (!nbt.contains("blocks", 9) || (!nbt.contains("palette", 9) && !nbt.contains("palettes", 9))) {
                return null;
            }
            size = server.getStructureManager().readStructure(nbt.copy()).getSize();
            if (size.getX() <= 0 || size.getY() <= 0 || size.getZ() <= 0) {
                return null;
            }
        } catch (Exception exception) {
            BuildCapture.LOGGER.warn("Could not read version {} of {}", token, id, exception);
            return null;
        }
        CaptureExporter.Result result = CaptureExporter.write(server, id, nbt, size, 0);
        if (result.status() == CaptureExporter.Status.SAVED) {
            CaptureSelection.remember(player, id, result.file(), result.backup(),
                    result.libraryFile(), result.libraryBackup());
        }
        return result;
    }
}
