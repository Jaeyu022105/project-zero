package com.projectzero.den.block;

import com.projectzero.den.DenBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A wall Orvane draws in the middle of a fight. It fades after a while, and breaks easily before that. */
public class DrawnWallBlock extends TransparentBlock {
    public DrawnWallBlock(Properties properties) { super(properties); }

    /** Draws one cell that fades after {@code ticks}. */
    public static void draw(ServerLevel level, BlockPos pos, int ticks) {
        level.setBlock(pos, DenBlocks.DRAWN_WALL.get().defaultBlockState(), Block.UPDATE_ALL);
        level.scheduleTick(pos, DenBlocks.DRAWN_WALL.get(), ticks);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.destroyBlock(pos, false);
    }
}
