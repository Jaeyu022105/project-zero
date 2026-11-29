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
            Block.box(5, 2, 3, 11, 12, 5), Block.box(5, 2, 11, 11, 12, 13),
            Block.box(3, 2, 5, 5, 12, 11), Block.box(11, 2, 5, 13, 12, 11),
            Block.box(4, 12, 2, 12, 14, 4), Block.box(4, 12, 12, 12, 14, 14),
            Block.box(2, 12, 4, 4, 14, 12), Block.box(12, 12, 4, 14, 14, 12));

    public ReedBasketBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
}
