package com.projectzero.gates.red.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Terraced marble cliff city rising out of the northern lagoon with waterfalls pouring from
 * carved arches, physical stairways (no teleports!), and the open-air High Hall throne arena
 * where The Last Magistrate holds court (§9).
 * TODO(claude-art): ornate terraced marble facades, verdigris domes, and sculpted throne details.
 */
public final class TerracedCliffCityPiece {
    private TerracedCliffCityPiece() {}

    /**
     * Builds the 3-tier cliff city centered at {@code baseCenter} (facing south toward the lagoon, +Z)
     * and returns the floor center of the High Hall throne arena.
     */
    public static BlockPos build(ServerLevel level, BlockPos baseCenter, RedWorldPalette pal) {
        int bx = baseCenter.getX();
        int by = baseCenter.getY();
        int bz = baseCenter.getZ();

        // Tier 1 (lower harbor terrace): y = by..by+8, width 56, depth 24
        buildTerrace(level, bx, by, bz, 28, 12, 8, pal, true);
        // Tier 2 (middle plaza): y = by+8..by+18, width 46, depth 22, stepped north (-Z)
        buildTerrace(level, bx, by + 8, bz - 16, 23, 11, 10, pal, true);
        // Tier 3 (High Hall cliff crown): y = by+18..by+28, width 38, depth 30, stepped north (-Z)
        buildTerrace(level, bx, by + 18, bz - 36, 19, 15, 10, pal, false);

        // Grand physical marble stairways connecting lagoon -> Tier 1 -> Tier 2 -> High Hall (zero teleports!)
        buildStairs(level, bx, by, bz + 13, 8, 5, pal);           // Lagoon pier up to Tier 1 (y+8)
        buildStairs(level, bx, by + 8, bz - 4, 10, 5, pal);       // Tier 1 up to Tier 2 (y+18)
        buildStairs(level, bx, by + 18, bz - 20, 10, 5, pal);     // Tier 2 up to High Hall (y+28)

        // High Hall arena floor at y = by + 28, centered around (bx, by + 28, bz - 36)
        BlockPos hallCenter = new BlockPos(bx, by + 28, bz - 36);
        int hrX = 16, hrZ = 14;
        for (int dx = -hrX; dx <= hrX; dx++) {
            for (int dz = -hrZ; dz <= hrZ; dz++) {
                boolean rim = Math.abs(dx) == hrX || Math.abs(dz) == hrZ;
                boolean aisle = Math.abs(dx) <= 2;
                level.setBlock(hallCenter.offset(dx, 0, dz),
                        rim ? pal.verdigris() : (aisle ? pal.marbleTrim() : pal.marble()), Block.UPDATE_CLIENTS);
                for (int clearY = 1; clearY <= 16; clearY++) {
                    level.setBlock(hallCenter.offset(dx, clearY, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }

        // Tall perimeter colonnade framing the High Hall
        for (int dx = -hrX + 1; dx <= hrX - 1; dx += 4) {
            for (int dz : new int[]{-hrZ + 1, hrZ - 1}) {
                if (dz == hrZ - 1 && Math.abs(dx) <= 4) continue; // Open southern entrance
                for (int y = 1; y <= 11; y++) {
                    level.setBlock(hallCenter.offset(dx, y, dz), pal.marblePillar(), Block.UPDATE_CLIENTS);
                }
                level.setBlock(hallCenter.offset(dx, 12, dz), pal.verdigris(), Block.UPDATE_CLIENTS);
            }
        }
        for (int dz = -hrZ + 1; dz <= hrZ - 1; dz += 4) {
            for (int dx : new int[]{-hrX + 1, hrX - 1}) {
                for (int y = 1; y <= 11; y++) {
                    level.setBlock(hallCenter.offset(dx, y, dz), pal.marblePillar(), Block.UPDATE_CLIENTS);
                }
                level.setBlock(hallCenter.offset(dx, 12, dz), pal.verdigris(), Block.UPDATE_CLIENTS);
            }
        }

        // The Throne & Grand Waterfall Arch directly behind it (north wall of High Hall)
        // The Last Magistrate tears this waterfall at 30% HP into a pushing water curtain!
        BlockPos throne = hallCenter.offset(0, 1, -hrZ + 4);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                level.setBlock(throne.offset(dx, 0, dz), pal.marbleTrim(), Block.UPDATE_CLIENTS);
            }
        }
        for (int y = 1; y <= 5; y++) {
            level.setBlock(throne.offset(-2, y, -2), pal.verdigris(), Block.UPDATE_CLIENTS);
            level.setBlock(throne.offset(2, y, -2), pal.verdigris(), Block.UPDATE_CLIENTS);
            level.setBlock(throne.offset(0, y, -2), pal.marbleBrick(), Block.UPDATE_CLIENTS);
        }
        level.setBlock(throne.offset(0, 1, -1), pal.verdigrisAccent(), Block.UPDATE_CLIENTS);

        // Tall Waterfall Arch right behind the throne (dz = -hrZ)
        for (int dx = -6; dx <= 6; dx++) {
            for (int y = 1; y <= 14; y++) {
                boolean archEdge = Math.abs(dx) >= 5 || y >= 13;
                if (archEdge) {
                    level.setBlock(hallCenter.offset(dx, y, -hrZ), pal.marbleBrick(), Block.UPDATE_CLIENTS);
                } else if (y == 12) {
                    level.setBlock(hallCenter.offset(dx, y, -hrZ), pal.water(), Block.UPDATE_CLIENTS);
                } else if (Math.abs(dx) <= 3 && y >= 2) {
                    level.setBlock(hallCenter.offset(dx, y, -hrZ), pal.water(), Block.UPDATE_CLIENTS);
                }
            }
        }
        // Catch basin behind throne so waterfall doesn't flood the hall prematurely
        for (int dx = -4; dx <= 4; dx++) {
            level.setBlock(hallCenter.offset(dx, 0, -hrZ + 1), pal.lagoonBed(), Block.UPDATE_CLIENTS);
            level.setBlock(hallCenter.offset(dx, 0, -hrZ), pal.water(), Block.UPDATE_CLIENTS);
        }

        // Side cliff waterfalls pouring from arches down to the lagoon
        for (int side : new int[]{-1, 1}) {
            int wx = bx + side * 16;
            for (int y = by + 18; y >= by; y--) {
                level.setBlock(new BlockPos(wx, y, bz - 4), pal.water(), Block.UPDATE_CLIENTS);
                level.setBlock(new BlockPos(wx + side, y, bz - 4), pal.water(), Block.UPDATE_CLIENTS);
            }
            for (int y = by + 8; y >= by; y--) {
                level.setBlock(new BlockPos(bx + side * 22, y, bz + 12), pal.water(), Block.UPDATE_CLIENTS);
            }
        }

        return hallCenter;
    }

    private static void buildTerrace(ServerLevel level, int cx, int baseY, int cz,
                                     int halfW, int halfD, int height, RedWorldPalette pal, boolean addArches) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -halfW; dx <= halfW; dx++) {
            for (int dz = -halfD; dz <= halfD; dz++) {
                boolean edge = Math.abs(dx) == halfW || Math.abs(dz) == halfD;
                for (int y = 0; y <= height; y++) {
                    if (y == height) {
                        level.setBlock(m.set(cx + dx, baseY + y, cz + dz),
                                edge ? pal.marbleTrim() : pal.marble(), Block.UPDATE_CLIENTS);
                    } else if (edge) {
                        // Carved open arches along the south-facing cliff facade
                        boolean inArch = addArches && dz == halfD && Math.abs(dx) > 5
                                && Math.floorMod(Math.abs(dx), 8) >= 2 && Math.floorMod(Math.abs(dx), 8) <= 5
                                && y >= 1 && y <= height - 2;
                        level.setBlock(m.set(cx + dx, baseY + y, cz + dz),
                                inArch ? Blocks.AIR.defaultBlockState() : pal.marbleBrick(), Block.UPDATE_CLIENTS);
                    } else {
                        level.setBlock(m.set(cx + dx, baseY + y, cz + dz), pal.marbleBrick(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static void buildStairs(ServerLevel level, int cx, int startY, int startZ,
                                    int rise, int halfWidth, RedWorldPalette pal) {
        for (int step = 0; step <= rise; step++) {
            int y = startY + step;
            int z = startZ - step;
            for (int dx = -halfWidth; dx <= halfWidth; dx++) {
                boolean rail = Math.abs(dx) == halfWidth;
                for (int fillY = startY; fillY <= y; fillY++) {
                    level.setBlock(new BlockPos(cx + dx, fillY, z),
                            rail ? pal.marbleTrim() : pal.marble(), Block.UPDATE_CLIENTS);
                }
                if (rail) {
                    level.setBlock(new BlockPos(cx + dx, y + 1, z), pal.verdigris(), Block.UPDATE_CLIENTS);
                } else {
                    for (int airY = 1; airY <= 6; airY++) {
                        level.setBlock(new BlockPos(cx + dx, y + airY, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }
}
