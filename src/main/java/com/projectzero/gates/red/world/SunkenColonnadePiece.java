package com.projectzero.gates.red.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Pale marble colonnades half sunk in the turquoise lagoon, with broken lintels, moss caps,
 * and sunken platforms holding chests & Mural Tablets (§9).
 * TODO(claude-art): fluted Aurelline marble columns, weathered capitals, and submerged relief slabs.
 */
public final class SunkenColonnadePiece {
    private SunkenColonnadePiece() {}

    public static void build(ServerLevel level, BlockPos center, int rows, int cols, RedWorldPalette pal) {
        int halfX = (cols - 1) * 3;
        int halfZ = (rows - 1) * 3;

        // Half-submerged marble pavement
        for (int dx = -halfX - 2; dx <= halfX + 2; dx++) {
            for (int dz = -halfZ - 2; dz <= halfZ + 2; dz++) {
                boolean rim = Math.abs(dx) == halfX + 2 || Math.abs(dz) == halfZ + 2;
                int hash = Math.abs(dx * 31 + dz * 17);
                if (hash % 11 == 0) continue; // Broken missing tiles showing lagoon below
                level.setBlock(center.offset(dx, 0, dz),
                        rim ? pal.marbleTrim() : (hash % 7 == 0 ? pal.moss() : pal.marble()), Block.UPDATE_CLIENTS);
                level.setBlock(center.offset(dx, -1, dz), pal.marbleBrick(), Block.UPDATE_CLIENTS);
            }
        }

        // Columns around the perimeter with varied intact/broken heights
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                boolean edge = r == 0 || r == rows - 1 || c == 0 || c == cols - 1;
                if (!edge) continue;
                int x = -halfX + c * 6;
                int z = -halfZ + r * 6;
                int h = 5 + Math.floorMod(r * 7 + c * 5, 5); // 5..9 blocks tall
                for (int y = 1; y <= h; y++) {
                    level.setBlock(center.offset(x, y, z),
                            (y == h ? pal.marbleTrim() : pal.marblePillar()), Block.UPDATE_CLIENTS);
                }
                if (h >= 8) {
                    // Verdigris bronze capital and broken lintel stub
                    level.setBlock(center.offset(x, h + 1, z), pal.verdigris(), Block.UPDATE_CLIENTS);
                    for (int lx = -2; lx <= 2; lx++) {
                        if (Math.abs(x + lx) <= halfX) {
                            level.setBlock(center.offset(x + lx, h + 1, z), pal.marbleBrick(), Block.UPDATE_CLIENTS);
                        }
                    }
                } else if (h <= 6) {
                    level.setBlock(center.offset(x, h + 1, z), pal.moss(), Block.UPDATE_CLIENTS);
                }
            }
        }

        // Shallow turquoise reflection pool in the middle
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                level.setBlock(center.offset(dx, 0, dz), pal.water(), Block.UPDATE_CLIENTS);
                level.setBlock(center.offset(dx, -1, dz), pal.lagoonBed(), Block.UPDATE_CLIENTS);
            }
        }
        level.setBlock(center.offset(0, -1, 0), pal.lightBlock(), Block.UPDATE_CLIENTS);
        level.setBlock(center.offset(0, 1, 0), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
