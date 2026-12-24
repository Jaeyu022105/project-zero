package com.projectzero.worldgen;

import com.projectzero.den.DenBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Reckoning Ground (DESIGN-DOCUMENT §24c): what is left of the pillars somebody kept count on. A leaning row of two to five
 * square columns, each broken at another height and sunk in the sand, with a few courses of glowing tally stone.
 */
public class TallyRuinFeature extends Feature<NoneFeatureConfiguration> {
    public TallyRuinFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        boolean alongX = r.nextBoolean();
        int count = 2 + r.nextInt(4), gap = 4 + r.nextInt(2);
        for (int i = 0; i < count; i++) {
            int d = (i - count / 2) * gap;
            BlockPos at = ctx.origin().offset(alongX ? d : r.nextInt(2), 0, alongX ? r.nextInt(2) : d);
            BlockPos foot = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, at);
            if (level.getBlockState(foot.below()).is(BlockTags.SAND)) column(level, r, foot, r.nextInt(5) == 0 ? 1 : 3 + r.nextInt(8));
        }
        return true;
    }

    private static void column(WorldGenLevel level, RandomSource r, BlockPos foot, int high) {
        int count = 2 + r.nextInt(3), lean = r.nextInt(3) - 1;
        for (int y = -3; y < high; y++) {
            int off = high > 6 && y > high / 2 ? lean : 0;
            for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) {
                if (y >= high - 2 && r.nextInt(3) == 0) continue;                                    // the broken top
                BlockState s = y == 0 ? Blocks.CHISELED_SANDSTONE.defaultBlockState()
                        : y > 0 && y % count == 0 && r.nextInt(3) > 0 ? DenBlocks.TALLY_STONE.get().defaultBlockState()
                        : (r.nextInt(5) == 0 ? Blocks.SANDSTONE : Blocks.CUT_SANDSTONE).defaultBlockState();
                level.setBlock(foot.offset(x + off, y, z), s, 2);
            }
        }
        for (int i = 0; i < 3; i++) {                                                                // rubble at the foot
            BlockPos p = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, foot.offset(r.nextInt(7) - 3, 0, r.nextInt(7) - 3));
            if (level.getBlockState(p.below()).is(BlockTags.SAND)) level.setBlock(p, (r.nextBoolean() ? Blocks.CUT_SANDSTONE_SLAB : Blocks.SANDSTONE_SLAB).defaultBlockState(), 2);
        }
    }
}
