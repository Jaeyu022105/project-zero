package com.projectzero.worldgen.rail;

import com.projectzero.worldgen.continent.Continent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.List;

/**
 * Overworld decoration feature ({@code top_layer_modification}) that lays the overland railway between
 * towns, one chunk at a time (DESIGN-DOCUMENT §16f "Connected rail lines"). Which lines cross a chunk is
 * worked out from the structure grids alone ({@link RailNetwork}), so no far chunk is ever read.
 */
public final class RailLineFeature extends Feature<NoneFeatureConfiguration> {
    public RailLineFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        ServerLevel server = level.getLevel();
        if (server == null || !Continent.isContinent(server)) return false;
        ChunkPos chunk = new ChunkPos(ctx.origin());
        List<RailLine> lines = RailNetwork.linesNearIfReady(server, chunk);
        if (lines == null) return false;                      // laid live once the region is known
        for (RailLine line : lines) {
            RailLineBuilder.build(level, server, line, chunk.getMinBlockX(), chunk.getMinBlockZ(), false);
        }
        for (RailLine line : RailNetwork.known(server, chunk.x, chunk.z)) {
            if (line.near(chunk.getMinBlockX(), chunk.getMinBlockZ(), 19)) RailLineBuilder.tidyRound(level, server, line, chunk.x, chunk.z);
        }
        return true;
    }
}
