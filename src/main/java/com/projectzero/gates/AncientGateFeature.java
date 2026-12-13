package com.projectzero.gates;

import com.projectzero.worldgen.civ.CivilizationSiteIndex;
import com.projectzero.worldgen.civ.CivilizationStructure;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.town.FrontierTownStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.Structure;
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

        if (insideTown(ctx)) return false;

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

        GateRank rank = GateRules.randomRank(random);
        GateSize size = GateRules.randomSize(random);
        boolean alongX = random.nextBoolean();
        AncientGatePlan plan = AncientGate.plan(size, random, null);
        BlockPos base = AncientGate.baseFromGround(ground, size, alongX, plan);

        AncientGate.placeUnlinkedPortal(level, base, rank, size, alongX, level.getLevelData().getGameTime());
        AncientGate.build(level, base, rank, size, alongX, AncientGate.paletteFor(level.getBiome(ground), ground),
                random, true, plan);
        return true;
    }

    /**
     * True when the ruin would touch a town (owner playtest 2026-12-13: a gate stood half inside a house). Covers
     * worldgen towns referenced by the chunks under the ruin, towns whose plan is cached (the spawn town is planned
     * before its chunks generate, so its gates are skipped too), and Tier 2-4 slices beyond vanilla's reach.
     */
    private static boolean insideTown(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        BlockPos o = ctx.origin();
        int r = SLOPE_REACH + 3;
        for (int cx = (o.getX() - r) >> 4; cx <= (o.getX() + r) >> 4; cx++) {
            for (int cz = (o.getZ() - r) >> 4; cz <= (o.getZ() + r) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                ChunkAccess chunk = level.getChunk(cx, cz);
                for (Structure s : chunk.getAllReferences().keySet()) {
                    if (s instanceof FrontierTownStructure || s instanceof CivilizationStructure) return true;
                }
            }
        }
        for (int dx = -r; dx <= r; dx += r) {
            for (int dz = -r; dz <= r; dz += r) {
                if (SettlementPlanner.findCachedPlanCovering(o.getX() + dx, o.getZ() + dz) != null) return true;
            }
        }
        ServerLevel server = level.getLevel();
        if (server != null && server.dimension().equals(Level.OVERWORLD)) {
            ChunkPos cp = new ChunkPos(o);
            if (CivilizationSiteIndex.hasCandidateBeyondReach(server, cp)
                    && !CivilizationSiteIndex.findSitesCoveringBeyondReach(server, cp, ctx.chunkGenerator(), level,
                            server.getChunkSource().randomState()).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
