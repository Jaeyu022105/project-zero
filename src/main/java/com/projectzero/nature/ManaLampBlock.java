package com.projectzero.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Crystal lamp outline and collision follow the plinth, crystal support and open frame. */
public final class ManaLampBlock extends Block {
    public static final MapCodec<ManaLampBlock> CODEC = simpleCodec(ManaLampBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2, 0, 2, 14, 3, 14),
            Block.box(5, 3, 5, 11, 5, 11),
            Block.box(6, 5, 6, 10, 12, 10),
            Block.box(4, 5, 4, 5, 12, 5), Block.box(11, 5, 4, 12, 12, 5),
            Block.box(4, 5, 11, 5, 12, 12), Block.box(11, 5, 11, 12, 12, 12),
            Block.box(5, 11, 4, 11, 12, 5), Block.box(5, 11, 11, 11, 12, 12),
            Block.box(4, 11, 5, 5, 12, 11), Block.box(11, 11, 5, 12, 12, 11));

    public ManaLampBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
}
