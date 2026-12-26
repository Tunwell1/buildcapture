package com.tunwell.buildcapture.capture;

import com.tunwell.buildcapture.core.IsometricImage;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EmptyBlockReader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Runs on the catalog worker. Read only the file that supplied the browser row. */
final class StructureThumbnail {
    private StructureThumbnail() { }

    static int[] render(MinecraftServer server, ResourceLocation id) throws IOException {
        Path file = CaptureExporter.datapackPath(server, id);
        if (file == null || !Files.isRegularFile(file)) file = StructureLibrary.path(id);
        if (file == null || !Files.isRegularFile(file)) return new int[0];
        CompoundNBT nbt;
        try (InputStream input = Files.newInputStream(file)) {
            nbt = CompressedStreamTools.readCompressed(input);
        }
        ListNBT size = nbt.getList("size", 3);
        int width = size.getInt(0), height = size.getInt(1), length = size.getInt(2);
        if (width <= 0 || height <= 0 || length <= 0) return new int[0];
        ListNBT palette = nbt.getList("palette", 10);
        if (palette.isEmpty() && nbt.contains("palettes")) palette = nbt.getList("palettes", 9).getList(0);
        int[] colors = new int[palette.size()];
        for (int i = 0; i < colors.length; i++) {
            BlockState state = NBTUtil.readBlockState(palette.getCompound(i));
            if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) continue;
            int color = state.getMapColor(EmptyBlockReader.INSTANCE, BlockPos.ZERO).col;
            colors[i] = color == 0 ? 0xB4DCE3 : color;
        }
        IsometricImage image = new IsometricImage(width, height, length);
        ListNBT blocks = nbt.getList("blocks", 10);
        boolean visible = false;
        for (int i = 0; i < blocks.size(); i++) {
            CompoundNBT block = blocks.getCompound(i);
            int index = block.getInt("state");
            if (index < 0 || index >= colors.length || colors[index] == 0) continue;
            ListNBT pos = block.getList("pos", 3);
            int x = pos.getInt(0), y = pos.getInt(1), z = pos.getInt(2);
            if (pos.size() != 3 || x < 0 || x >= width || y < 0 || y >= height || z < 0 || z >= length) continue;
            image.block(x, y, z, colors[index]);
            visible = true;
        }
        return visible ? image.pixels() : new int[0];
    }
}
