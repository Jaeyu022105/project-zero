package com.projectzero.city;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A street railing that joins to its neighbours like iron bars do, in its own thickness: the promenade railing, the
 * pierced stone balustrade and the timber boardwalk rail (DESIGN-DOCUMENT §34). It stops a walker like a fence
 * (collision is a block and a half tall), so nobody steps off a quay by accident.
 */
public class RailingBlock extends IronBarsBlock {
    private final VoxelShape[] outline;
    private final VoxelShape[] collision;

    /**
     * @param postHalf half the post's width in pixels
     * @param railHalf half the rail's width in pixels
     */
    public RailingBlock(Properties props, double postHalf, double railHalf) {
        super(props);
        this.outline = shapes(postHalf, railHalf, 16);
        this.collision = shapes(postHalf, railHalf, 24);
    }

    private static VoxelShape[] shapes(double post, double rail, double height) {
        VoxelShape[] out = new VoxelShape[16];
        double a = 8 - rail, b = 8 + rail;
        for (int i = 0; i < 16; i++) {
            VoxelShape s = Block.box(8 - post, 0, 8 - post, 8 + post, height, 8 + post);
            if ((i & 1) != 0) s = Shapes.or(s, Block.box(a, 0, 0, b, height, 8));
            if ((i & 2) != 0) s = Shapes.or(s, Block.box(8, 0, a, 16, height, b));
            if ((i & 4) != 0) s = Shapes.or(s, Block.box(a, 0, 8, b, height, 16));
            if ((i & 8) != 0) s = Shapes.or(s, Block.box(0, 0, a, 8, height, b));
            out[i] = s.optimize();
        }
        return out;
    }

    private static int index(BlockState s) {
        return (s.getValue(NORTH) ? 1 : 0) | (s.getValue(EAST) ? 2 : 0) | (s.getValue(SOUTH) ? 4 : 0) | (s.getValue(WEST) ? 8 : 0);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return outline[index(state)];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return collision[index(state)];
    }
}
