package com.projectzero.transport.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Blocks that are pieces of one big thing, told apart by a column and a row (train fronts, driver's cabs). */
final class TrainGrid {
    private TrainGrid() {}

    /**
     * The piece for a block put at {@code pos}: it carries on from a piece of the same thing beside, over or under it,
     * so building outward from the lower left corner gives the whole thing. {@code left}: toward column 0.
     */
    static BlockState join(BlockGetter level, BlockPos pos, BlockState state, Direction left, IntegerProperty col, IntegerProperty row) {
        Direction[] from = {left, left.getOpposite(), Direction.DOWN, Direction.UP};
        int[] dc = {1, -1, 0, 0}, dr = {0, 0, 1, -1};
        for (int i = 0; i < 4; i++) {
            BlockState n = level.getBlockState(pos.relative(from[i]));
            Block b = state.getBlock();
            if (!n.is(b) || n.getValue(HorizontalDirectionalBlock.FACING) != state.getValue(HorizontalDirectionalBlock.FACING)) continue;
            int c = n.getValue(col) + dc[i], r = n.getValue(row) + dr[i];
            if (col.getPossibleValues().contains(c) && row.getPossibleValues().contains(r)) return state.setValue(col, c).setValue(row, r);
        }
        return state;
    }
}
