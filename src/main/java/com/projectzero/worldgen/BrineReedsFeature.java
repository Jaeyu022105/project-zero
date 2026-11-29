package com.projectzero.worldgen;

import com.projectzero.nature.BrineReedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Brine reeds grow along the shallow edge of the Salt Mirror Flats pools. */
public final class BrineReedsFeature extends Feature<NoneFeatureConfiguration> {
    private static final int RADIUS = 6;

    public BrineReedsFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos origin = ctx.origin();
        boolean placed = false;
        for (int attempt = 0; attempt < 36; attempt++) {
            int x = origin.getX() + random.nextInt(RADIUS * 2 + 1) - RADIUS;
            int z = origin.getZ() + random.nextInt(RADIUS * 2 + 1) - RADIUS;
            int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            BlockPos lower = new BlockPos(x, surface - 1, z);
            if (!level.getBlockState(lower).is(Blocks.WATER)
                    || !level.getBlockState(lower.below()).isFaceSturdy(level, lower.below(), Direction.UP)
                    || !level.getBlockState(lower.above()).isAir()
                    || !level.getBlockState(lower.above(2)).isAir()) continue;
            boolean poolEdge = false;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                if (!level.getBlockState(lower.relative(direction)).is(Blocks.WATER)) {
                    poolEdge = true;
                    break;
                }
            }
            if (!poolEdge) continue;
            BrineReedBlock.placeAt(level, lower, 2);
            placed = true;
        }
        return placed;
    }
}
