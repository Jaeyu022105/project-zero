package com.projectzero.worldgen.rail;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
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
        if (server == null || !server.dimension().equals(Level.OVERWORLD)) return false;
        ChunkPos chunk = new ChunkPos(ctx.origin());
        List<RailLine> lines = RailNetwork.linesNearIfReady(server, chunk);
        if (lines == null || lines.isEmpty()) return false;   // null: laid live once the region is known
        for (RailLine line : lines) {
            RailLineBuilder.build(level, server, line, chunk.getMinBlockX(), chunk.getMinBlockZ(), false);
        }
        return true;
    }
}
