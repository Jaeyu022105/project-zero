package com.projectzero.city;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Glowing neon tube (DESIGN-DOCUMENT §16j, Tier 4 night look): a 4-pixel glass rod along its axis, like an end rod
 * that joins end to end. Glass hardness and sound; it breaks like glass and needs Silk Touch to keep.
 */
public class NeonTubeBlock extends RotatedPillarBlock {
    private static final VoxelShape Y = Block.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape X = Block.box(0, 6, 6, 16, 10, 10);
    private static final VoxelShape Z = Block.box(6, 6, 0, 10, 10, 16);

    public NeonTubeBlock(Properties props) {
        super(props);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Direction.Axis a = state.getValue(AXIS);
        return a == Direction.Axis.X ? X : a == Direction.Axis.Z ? Z : Y;
    }
}
