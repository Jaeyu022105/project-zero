package com.projectzero.gates;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates a rare ancient gate with the terrain (placed by the {@code projectzero:ancient_gate}
 * biome modifier). Skips water, rivers and oceans, and slopes too steep for the plinth to sit on.
 * The portal has no dungeon yet; one is allocated the first time a player steps through.
 */
public class AncientGateFeature extends Feature<NoneFeatureConfiguration> {
    /** Largest height difference across the footprint before we give up on the spot. */
    private static final int MAX_SLOPE = 3;
    private static final int SLOPE_REACH = 10;

    public AncientGateFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos origin = ctx.origin();

        var biome = level.getBiome(origin);
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_DEEP_OCEAN) || biome.is(BiomeTags.IS_RIVER)) {
            return false;
        }

        if (com.projectzero.worldgen.civ.TownZones.touchesTown(ctx, ctx.origin(), AncientGatePlan.REACH + 3)) return false;

        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        // Sample across the widest ring (LARGE reaches about 11 blocks from its centre).
        for (int dx = -SLOPE_REACH; dx <= SLOPE_REACH; dx += SLOPE_REACH / 2) {
            for (int dz = -SLOPE_REACH; dz <= SLOPE_REACH; dz += SLOPE_REACH / 2) {
                int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + dx, origin.getZ() + dz);
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX() + dx, origin.getZ() + dz);
                if (surface > y) return false;   // water (or ice) on top: not here
                min = Math.min(min, y);
                max = Math.max(max, y);
            }
        }
        if (max - min > MAX_SLOPE) return false;

        // Sit on the high side so the foundation, not terrain excavation, absorbs the slope.
        BlockPos ground = new BlockPos(origin.getX(), max - 1, origin.getZ());
        if (ground.getY() <= level.getMinBuildHeight() + 4 || ground.getY() > level.getMaxBuildHeight() - 24) return false;

        GateRank rank = com.projectzero.continent.BandRanks.worldgenGate(com.projectzero.worldgen.continent.Continent.of(ctx.chunkGenerator()), random);
        GateSize size = GateRules.randomSize(random);
        boolean alongX = random.nextBoolean();
        AncientGatePlan plan = AncientGate.plan(size, random, null);
        BlockPos base = AncientGate.baseFromGround(ground, size, alongX, plan);

        AncientGate.placeUnlinkedPortal(level, base, rank, size, alongX, level.getLevelData().getGameTime());
        AncientGate.build(level, base, rank, size, alongX, AncientGate.paletteFor(level.getBiome(ground), ground),
                random, true, plan);
        return true;
    }
}
