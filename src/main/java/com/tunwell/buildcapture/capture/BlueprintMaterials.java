package com.tunwell.buildcapture.capture;

import com.tunwell.buildcapture.core.MaterialCounts;
import com.tunwell.buildcapture.core.PreviewPacking;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.DoublePlantBlock;
import net.minecraft.block.FlowerPotBlock;
import net.minecraft.block.SeaPickleBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.SnowBlock;
import net.minecraft.block.TurtleEggBlock;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.state.properties.BedPart;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.state.properties.SlabType;
import net.minecraft.util.Direction;
import net.minecraft.util.IItemProvider;

import javax.annotation.Nullable;
import java.util.BitSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;

/** Resolve the final palette to placement items. Counts never include container contents or recipes. */
public final class BlueprintMaterials {
    public final MaterialCounts<IItemProvider> counts;
    private final int[] positions;
    private final Cost[] costs;
    private final byte[] outstanding;
    private final BitSet pots = new BitSet();

    private static final class Cost {
        final Block block;
        final IItemProvider material;
        final int amount;
        final boolean potted;

        Cost(BlockState state) {
            block = state.getBlock();
            Block content = block instanceof FlowerPotBlock ? ((FlowerPotBlock) block).getContent() : Blocks.AIR;
            potted = content != Blocks.AIR;
            Block source = potted ? content : block;
            Item item = source.asItem();
            // Keep blocks without an item as separate named rows, never one fictitious stack of air.
            material = item == Items.AIR ? source : item;
            amount = units(state);
        }
    }

    public BlueprintMaterials(int height, int[] positions, IntFunction<BlockState> stateAt, IntUnaryOperator indexAt) {
        this.positions = positions;
        counts = new MaterialCounts<>(height);
        costs = new Cost[positions.length];
        outstanding = new byte[positions.length];
        Map<BlockState, Cost> palette = new IdentityHashMap<>();
        for (int i = 0; i < positions.length; i++) {
            BlockState state = stateAt.apply(i);
            if (pairedChild(state, positions[i], stateAt, indexAt)) continue;
            Cost cost = palette.computeIfAbsent(state, Cost::new);
            costs[i] = cost;
            int layer = PreviewPacking.y(positions[i]);
            counts.record(layer, cost.material, cost.amount);
            if (cost.potted) counts.record(layer, Items.FLOWER_POT, 1);
        }
    }

    /** An isolated half in a partial capture still needs an item. Never wrap a packed coordinate. */
    private static boolean pairedChild(BlockState state, int pos, IntFunction<BlockState> stateAt, IntUnaryOperator indexAt) {
        Block block = state.getBlock();
        Direction offset;
        if ((block instanceof DoorBlock || block instanceof DoublePlantBlock)
                && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            offset = Direction.DOWN;
        } else if (block instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD) {
            offset = BedBlock.getConnectedDirection(state);
        } else return false;
        int x = PreviewPacking.x(pos) + offset.getStepX();
        int y = PreviewPacking.y(pos) + offset.getStepY();
        int z = PreviewPacking.z(pos) + offset.getStepZ();
        if (x < 0 || y < 0 || z < 0 || x >= PreviewPacking.MAX_AXIS || z >= PreviewPacking.MAX_AXIS) return false;
        int index = indexAt.applyAsInt(PreviewPacking.pack(x, y, z));
        if (index < 0) return false;
        BlockState owner = stateAt.apply(index);
        if (owner.getBlock() != block) return false;
        return block instanceof BedBlock ? owner.getValue(BedBlock.PART) == BedPart.FOOT
                && BedBlock.getConnectedDirection(owner) == offset.getOpposite()
                : owner.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER;
    }

    private static int units(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE) return 2;
        if (block instanceof SnowBlock) return state.getValue(SnowBlock.LAYERS);
        if (block instanceof SeaPickleBlock) return state.getValue(SeaPickleBlock.PICKLES);
        if (block instanceof TurtleEggBlock) return state.getValue(TurtleEggBlock.EGGS);
        return 1;
    }

    /** Null means unloaded, not empty. A partial cell can change quantity without changing its HUD state. */
    public void observe(int index, @Nullable BlockState actual) {
        Cost cost = costs[index];
        if (cost == null) return;
        int needed = 0;
        if (actual != null) {
            if (actual.getBlock() == cost.block) needed = Math.max(0, cost.amount - units(actual));
            else if (cost.block != Blocks.FLOWER_POT || !(actual.getBlock() instanceof FlowerPotBlock)) needed = cost.amount;
        }
        int layer = PreviewPacking.y(positions[index]);
        counts.update(layer, cost.material, outstanding[index], needed);
        outstanding[index] = (byte) needed;
        if (cost.potted) {
            boolean needPot = actual != null && !(actual.getBlock() instanceof FlowerPotBlock);
            counts.update(layer, Items.FLOWER_POT, pots.get(index) ? 1 : 0, needPot ? 1 : 0);
            pots.set(index, needPot);
        }
    }
}
