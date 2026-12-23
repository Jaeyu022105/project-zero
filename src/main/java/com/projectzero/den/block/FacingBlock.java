package com.projectzero.den.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Playhouse furniture that has a front: seats face the stage, footlights face the player who sets them down. */
public class FacingBlock extends HorizontalDirectionalBlock {
    private final MapCodec<FacingBlock> codec;
    private final VoxelShape shape;
    private final boolean towardsPlacer;

    public FacingBlock(Properties properties, VoxelShape shape, boolean towardsPlacer) {
        super(properties);
        this.shape = shape;
        this.towardsPlacer = towardsPlacer;
        this.codec = simpleCodec(p -> new FacingBlock(p, shape, towardsPlacer));
    }

    @Override protected MapCodec<FacingBlock> codec() { return codec; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var look = context.getHorizontalDirection();
        return defaultBlockState().setValue(FACING, towardsPlacer ? look.getOpposite() : look);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }
}
