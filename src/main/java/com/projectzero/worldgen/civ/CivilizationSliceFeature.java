package com.projectzero.worldgen.civ;

import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;

/**
 * Overworld decoration feature ({@code top_layer_modification}) that builds the outer chunks
 * (Chebyshev distance {@code > 8} chunks from the start chunk) of Tier 2–4
 * {@link CivilizationStructure}s (DESIGN-DOCUMENT.md §16a).
 *
 * <p>Chunks within 8 chunks of the start chunk are built by {@link SettlementStructurePieces} during
 * {@code surface_structures}; chunks farther out are built here using the exact same cached
 * {@link SettlementPlan} and static slice helpers, strictly clipped to this chunk's {@link BoundingBox},
 * so nothing is ever built twice and no far chunks are ever read.
 */
public final class CivilizationSliceFeature extends Feature<NoneFeatureConfiguration> {
    public CivilizationSliceFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        ServerLevel serverLevel = level.getLevel();
        if (serverLevel == null || !Continent.isContinent(serverLevel)) {
            return false;
        }

        BlockPos origin = ctx.origin();
        ChunkPos chunkPos = new ChunkPos(origin);
        ChunkGenerator generator = ctx.chunkGenerator();
        RandomState randomState = serverLevel.getChunkSource().randomState();

        List<CivilizationStructure.EvaluatedSite> sites = CivilizationSiteIndex.findSitesCoveringBeyondReach(
                serverLevel, chunkPos, generator, level, randomState);
        if (sites.isEmpty()) {
            return false;
        }

        BoundingBox box = new BoundingBox(
                chunkPos.getMinBlockX(), level.getMinBuildHeight(), chunkPos.getMinBlockZ(),
                chunkPos.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunkPos.getMaxBlockZ());

        for (CivilizationStructure.EvaluatedSite site : sites) {
            SettlementPlan plan = site.plan();
            // 1. Vegetation guard + terrain grading + roads/bridges/walls/footpaths/planted trees clipped to chunk
            SettlementStructurePieces.placeTerrainSlice(
                    level, plan, site.anchor(), site.townName(), site.townSeed(), site.tierNumber(), box, chunkPos);

            // 2. Every building lot intersecting this chunk, clipped to chunk (same order as BuildingPiece)
            for (SettlementPlan.BuildingLot lot : plan.lots) {
                if (lot.worldBounds().intersects(box)) {
                    SettlementStructurePieces.placeBuildingSlice(level, lot, plan.paletteId, box);
                }
            }
        }
        return true;
    }
}
