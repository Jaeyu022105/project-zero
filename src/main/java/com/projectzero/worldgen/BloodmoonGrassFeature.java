package com.projectzero.worldgen;

import com.projectzero.registry.ModNature;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Short and tall crimson grasses, scattered in a compact patch within the origin chunk's neighbours. */
public final class BloodmoonGrassFeature extends Feature<NoneFeatureConfiguration> {
    public BloodmoonGrassFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos origin = ctx.origin();
        int attempts = 12 + random.nextInt(9);
        boolean placed = false;
        for (int i = 0; i < attempts; i++) {
            BlockPos ground = origin.offset(random.nextInt(11) - 5, 0, random.nextInt(11) - 5);
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    ground.getX(), ground.getZ());
            BlockPos plant = new BlockPos(ground.getX(), y, ground.getZ());
            if (!level.getBlockState(plant.below()).is(BlockTags.DIRT) || !level.getBlockState(plant).canBeReplaced()) continue;
            if (random.nextInt(5) == 0 && level.getBlockState(plant.above()).canBeReplaced()) {
                DoublePlantBlock.placeAt(level, ModNature.TALL_BLOOD_GRASS.get().defaultBlockState(), plant, 2);
            } else {
                BlockState grass = ModNature.BLOOD_GRASS.get().defaultBlockState();
                if (grass.canSurvive(level, plant)) level.setBlock(plant, grass, 2);
            }
            placed = true;
        }
        return placed;
    }
}
