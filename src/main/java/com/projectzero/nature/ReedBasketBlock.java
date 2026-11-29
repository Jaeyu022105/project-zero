package com.projectzero.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Open-top outline and collision leave the basket's cavity visible and usable. */
public final class ReedBasketBlock extends Block {
    public static final MapCodec<ReedBasketBlock> CODEC = simpleCodec(ReedBasketBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(3, 0, 3, 13, 2, 13),
            Block.box(3, 2, 3, 13, 13, 5), Block.box(3, 2, 11, 13, 13, 13),
            Block.box(3, 2, 5, 5, 13, 11), Block.box(11, 2, 5, 13, 13, 11));

    public ReedBasketBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
}
