package com.projectzero.client.map;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.util.Mth;

/** Shared loaded-chunk-only terrain colors for the minimap and world map. */
public final class MapTerrainSampler {
    private MapTerrainSampler() {}
    public static final int UNAVAILABLE = 0xFF071321;

    public static int sample(Level level, int x, int z, boolean caveLayer, int layerY) {
        BlockPos probe = new BlockPos(x, level.getMaxBuildHeight() - 1, z);
        if (!level.hasChunkAt(probe)) return UNAVAILABLE;
        int surfaceY;
        BlockPos surface;
        if (caveLayer) {
            int floorY = layerY - 1;
            while (floorY >= Math.max(level.getMinBuildHeight(), layerY - 12)
                    && level.getBlockState(new BlockPos(x, floorY, z)).isAir()) floorY--;
            if (floorY < Math.max(level.getMinBuildHeight(), layerY - 12)) return UNAVAILABLE;
            surfaceY = floorY + 1;
            surface = new BlockPos(x, floorY, z);
        } else {
            surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            if (surfaceY <= level.getMinBuildHeight()) return UNAVAILABLE;
            surface = new BlockPos(x, surfaceY - 1, z);
        }
        BlockState state = level.getBlockState(surface);
        int color = state.getMapColor(level, surface).col | 0xFF000000;
        if (state.getFluidState().isEmpty()) {
            if (state.is(BlockTags.LEAVES)) {
                color = multiplyRgb(color, BiomeColors.getAverageFoliageColor(level, surface));
            } else if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.SHORT_GRASS)
                    || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)) {
                color = multiplyRgb(color, BiomeColors.getAverageGrassColor(level, surface));
            }
        } else {
            color = multiplyRgb(color, BiomeColors.getAverageWaterColor(level, surface));
        }
        if (state.getFluidState().isSource()) {
            int depth = 1;
            for (int y = surfaceY - 2; y >= Math.max(level.getMinBuildHeight(), surfaceY - 12); y--) {
                if (level.getBlockState(new BlockPos(x, y, z)).getFluidState().isEmpty()) break;
                depth++;
            }
            color = scaleRgb(color, Math.max(100, 255 - (depth - 1) * 13) / 255F);
        }
        return scaleRgb(color, caveLayer ? heightShadeCave(level, x, z, layerY) : heightShade(level, x, z, surfaceY));
    }

    /** Height of the top of the ground {@link #sample} colours, or {@link MapTileCache#NO_HEIGHT}. */
    public static short height(Level level, int x, int z, boolean caveLayer, int layerY) {
        if (!level.hasChunkAt(new BlockPos(x, level.getMinBuildHeight(), z))) return MapTileCache.NO_HEIGHT;
        int y = caveLayer ? caveFloor(level, x, z, layerY) + 1 : level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        return y <= level.getMinBuildHeight() ? MapTileCache.NO_HEIGHT : (short) y;
    }

    private static float heightShadeCave(Level level, int x, int z, int layerY) {
        int light = caveFloor(level, x, z - 1, layerY) + caveFloor(level, x - 1, z, layerY)
                - caveFloor(level, x, z + 1, layerY) - caveFloor(level, x + 1, z, layerY);
        return Mth.clamp(1F + light * 0.035F, 0.68F, 1.22F);
    }

    private static int caveFloor(Level level, int x, int z, int layerY) {
        if (!level.hasChunkAt(new BlockPos(x, layerY, z))) return layerY;
        for (int y = layerY - 1; y >= Math.max(level.getMinBuildHeight(), layerY - 12); y--) {
            if (!level.getBlockState(new BlockPos(x, y, z)).isAir()) return y;
        }
        return layerY;
    }

    private static float heightShade(Level level, int x, int z, int height) {
        int light = loadedHeight(level, x, z - 1, height) + loadedHeight(level, x - 1, z, height)
                - loadedHeight(level, x, z + 1, height) - loadedHeight(level, x + 1, z, height);
        float shade = Mth.clamp(1F + light * 0.05F, 0.60F, 1.28F);
        // A drop of two or more to the south or east draws a dark line, so roofs, cliffs and tree tops keep an edge.
        int drop = height - Math.min(loadedHeight(level, x, z + 1, height), loadedHeight(level, x + 1, z, height));
        return drop >= 2 ? shade * (drop >= 4 ? 0.70F : 0.82F) : shade;
    }

    private static int loadedHeight(Level level, int x, int z, int fallback) {
        if (!level.hasChunkAt(new BlockPos(x, level.getMinBuildHeight(), z))) return fallback;
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
    }

    private static int multiplyRgb(int base, int tint) {
        int r = ((base >> 16) & 255) * ((tint >> 16) & 255) / 255;
        int g = ((base >> 8) & 255) * ((tint >> 8) & 255) / 255;
        int b = (base & 255) * (tint & 255) / 255;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int scaleRgb(int color, float scale) {
        int r = Math.min(255, (int) (((color >> 16) & 255) * scale));
        int g = Math.min(255, (int) (((color >> 8) & 255) * scale));
        int b = Math.min(255, (int) ((color & 255) * scale));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
