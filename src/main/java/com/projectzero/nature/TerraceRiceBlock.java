package com.projectzero.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Young rice of the Ladder Fields: its feet in one block of still water, its blades above it. */
public final class TerraceRiceBlock extends BushBlock {
    public static final MapCodec<TerraceRiceBlock> CODEC = simpleCodec(TerraceRiceBlock::new);
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 12, 14);

    public TerraceRiceBlock(Properties properties) { super(properties); }

    @Override protected MapCodec<TerraceRiceBlock> codec() { return CODEC; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    /** Shallow still water, or a wet bank. */
    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        if (level.getFluidState(pos).is(FluidTags.WATER)) {
            return level.getFluidState(pos).getType() == Fluids.WATER
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        }
        return super.mayPlaceOn(ground, level, pos);
    }
}
