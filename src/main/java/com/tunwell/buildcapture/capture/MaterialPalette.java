package com.tunwell.buildcapture.capture;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.state.Property;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.Registry;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A substitution is applied once, before rotating the original block state, on both sides. */
public final class MaterialPalette {
    public static final int MAX_CHANGES = 64;
    private static final Pattern WOOD = Pattern.compile("(stripped_)?(oak|dark_oak|spruce|birch|acacia|jungle|crimson|warped)_"
            + "(planks|stairs|slab|log|wood|stem|hyphae|door|trapdoor|fence|fence_gate|button|pressure_plate)");

    private MaterialPalette() { }

    public static boolean selectable(Block block) {
        return block != null && block != Blocks.STRUCTURE_VOID && block.asItem() != Items.AIR && !block.defaultBlockState().isAir()
                && !block.defaultBlockState().hasTileEntity();
    }

    public static boolean compatible(Block from, Block to) {
        return selectable(from) && selectable(to) && from.defaultBlockState().getValues().keySet()
                .equals(to.defaultBlockState().getValues().keySet());
    }

    public static boolean valid(Map<Block, Block> changes) {
        if (changes.size() > MAX_CHANGES) return false;
        for (Map.Entry<Block, Block> entry : changes.entrySet()) {
            if (!compatible(entry.getKey(), entry.getValue())) return false;
        }
        return true;
    }

    /** Expand a wood-to-wood choice to matching pieces actually present in this capture. */
    public static Map<Block, Block> family(Iterable<Block> sources, Block from, Block to) {
        if (from == null || to == null) return Collections.emptyMap();
        ResourceLocation sourceId = Registry.BLOCK.getKey(from);
        ResourceLocation targetId = Registry.BLOCK.getKey(to);
        if (!sourceId.getNamespace().equals("minecraft") || !targetId.getNamespace().equals("minecraft")) {
            return Collections.emptyMap();
        }
        Matcher old = WOOD.matcher(sourceId.getPath());
        Matcher next = WOOD.matcher(targetId.getPath());
        if (!old.matches() || !next.matches() || old.group(2).equals(next.group(2))) return Collections.emptyMap();
        String wood = next.group(2);
        boolean nether = wood.equals("crimson") || wood.equals("warped");
        Map<Block, Block> result = new HashMap<>();
        for (Block block : sources) {
            ResourceLocation id = Registry.BLOCK.getKey(block);
            Matcher part = WOOD.matcher(id.getPath());
            if (!id.getNamespace().equals("minecraft") || !part.matches() || !part.group(2).equals(old.group(2))) continue;
            String kind = part.group(3);
            if (kind.equals("log") || kind.equals("stem")) kind = nether ? "stem" : "log";
            if (kind.equals("wood") || kind.equals("hyphae")) kind = nether ? "hyphae" : "wood";
            String prefix = part.group(1) == null ? "" : part.group(1);
            Block target = Registry.BLOCK.get(new ResourceLocation("minecraft", prefix + wood + "_" + kind));
            if (compatible(block, target)) result.put(block, target);
        }
        // Only offer the batch action if the chosen pair itself preserves the type of piece.
        return result.get(from) == to ? result : Collections.emptyMap();
    }

    public static BlockState apply(BlockState source, Map<Block, Block> changes) {
        Block target = changes.get(source.getBlock());
        if (target == null || source.hasTileEntity()) return source;
        BlockState result = target.defaultBlockState();
        for (Property<?> property : source.getProperties()) result = copy(property, source, result);
        return result.hasTileEntity() ? source : result;
    }

    private static <T extends Comparable<T>> BlockState copy(Property<T> property, BlockState from, BlockState to) {
        return to.setValue(property, from.getValue(property));
    }
}
