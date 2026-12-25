package com.projectzero.worldgen;

import com.projectzero.worldgen.civ.TownZones;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Floods the flat treads of the Ladder Fields (DESIGN-DOCUMENT §36e): one block of water over mud wherever the ground
 * on all sides is at least as high, so a rim of grass is always left standing at the drop to the next terrace. Works
 * on one chunk at a time and decides each column from the ground alone, so neighbouring chunks agree without looking
 * at each other's water.
 */
public class RicePaddyFeature extends Feature<NoneFeatureConfiguration> {
    public RicePaddyFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        if (TownZones.touchesTown(ctx, new BlockPos(x0 + 8, ctx.origin().getY(), z0 + 8), 14)) return false;
        RandomSource r = ctx.random();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                int y = ground(level, x, z);
                if (y < 72 || y > 185 || dryField(level, x, z)) continue;
                boolean held = true;
                for (int dx = -1; dx <= 1 && held; dx++) for (int dz = -1; dz <= 1 && held; dz++) held = ground(level, x + dx, z + dz) >= y;
                if (!held) continue;
                p.set(x, y, z);
                if (!level.getBlockState(p).is(Blocks.GRASS_BLOCK) || !level.getBiome(p).is(ModBiomes.LADDER_FIELDS)
                        || !level.getBlockState(p.above()).isAir()) continue;
                level.setBlock(p, Blocks.WATER.defaultBlockState(), 2);
                level.setBlock(p.below(), Blocks.MUD.defaultBlockState(), 2);
                plant(level, p.immutable(), r);
                any = true;
            }
        }
        return any;
    }

    /** Rows of young rice, two in three rows, with gaps. */
    private static void plant(WorldGenLevel level, BlockPos p, RandomSource r) {
        if (Math.floorMod(p.getX() + p.getZ() / 24, 3) == 0 || r.nextInt(6) == 0) return;
        level.setBlock(p.above(), com.projectzero.registry.ModNature.RICE.get().defaultBlockState(), 2);
    }

    /** Some fields lie fallow or dry: whole patches, about a third of the land, and a grass path every so often. */
    private static boolean dryField(WorldGenLevel level, int x, int z) {
        long k = Math.floorDiv(x + z / 3, 29) * 734287L + Math.floorDiv(z - x / 4, 37) * 912271L + level.getSeed();
        k = (k ^ k >>> 17) * 0x9E3779B97F4A7C15L;
        return (k >>> 60) < 5 || Math.floorMod(x + z / 3, 29) == 0 || Math.floorMod(z - x / 4, 37) == 0;
    }

    private static int ground(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
    }
}
