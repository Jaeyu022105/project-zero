package com.projectzero.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A plant or mineral that belongs to one biome (DESIGN-DOCUMENT.md §15 "Unique blocks"). It holds on to any
 * solid ground, because our biomes stand on limestone, sinter, packed ice and mud as often as on dirt.
 */
public class BiomeFloraBlock extends BushBlock {
    public static final MapCodec<BiomeFloraBlock> CODEC = simpleCodec(p -> new BiomeFloraBlock(p, 6, 12));

    private final VoxelShape shape;

    /** @param halfWidth half the outline's width in pixels, {@code height} its height in pixels. */
    public BiomeFloraBlock(Properties properties, double halfWidth, double height) {
        super(properties);
        this.shape = box(8 - halfWidth, 0, 8 - halfWidth, 8 + halfWidth, height, 8 + halfWidth);
    }

    @Override protected MapCodec<? extends BushBlock> codec() { return CODEC; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Vec3 offset = state.getOffset(level, pos);
        return shape.move(offset.x, offset.y, offset.z);
    }

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return holds(ground, level, pos);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        // BushBlock sends dirt-like ground through Forge's plant types, which would refuse bare stone.
        return holds(level.getBlockState(pos.below()), level, pos.below());
    }

    static boolean holds(BlockState ground, BlockGetter level, BlockPos pos) {
        return ground.isFaceSturdy(level, pos, Direction.UP) && !ground.is(BlockTags.LEAVES);
    }
}
