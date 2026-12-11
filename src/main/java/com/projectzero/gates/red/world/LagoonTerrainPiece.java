package com.projectzero.gates.red.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shallow turquoise lagoon sea, sculpted sand bars, arrival pier, and surrounding mist/fog wall
 * ringing The Drowned Colonnade (~340 blocks across, playable edge-to-edge, §9).
 * TODO(claude-art): refine lagoon sea floor variation, sea-foam banks, and custom fog-wall blocks/FX.
 */
public final class LagoonTerrainPiece {
    private LagoonTerrainPiece() {}

    public static void build(ServerLevel level, BlockPos origin, int radius, RedWorldPalette pal) {
        int ox = origin.getX();
        int wy = origin.getY();
        int oz = origin.getZ();
        int r2 = radius * radius;
        int wallOuter = (radius - 1) * (radius - 1);
        int wallInner = (radius - 2) * (radius - 2);
        int floorSealY = wy - com.projectzero.instance.InstanceRules.RED_WORLD_FLOOR_DEPTH;
        int ceilY = wy + com.projectzero.instance.InstanceRules.RED_WORLD_CEILING_OFFSET;
        BlockState boundSkin = com.projectzero.registry.ModBlocks.BOUND_STONE.get().defaultBlockState();
        BlockState skyCap = Blocks.BARRIER.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        // Base unbreakable bound_stone floor + lagoon basin + sculpted sand bars + solid fog wall + sky ceiling.
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > r2) continue;

                int x = ox + dx;
                int z = oz + dz;

                // Cardinal rim check guarantees zero discrete-circle gaps on the outer skin.
                boolean isRim = ((dx + 1) * (dx + 1) + dz * dz > r2)
                        || ((dx - 1) * (dx - 1) + dz * dz > r2)
                        || (dx * dx + (dz + 1) * (dz + 1) > r2)
                        || (dx * dx + (dz - 1) * (dz - 1) > r2);

                // Solid unbreakable outer wall ring (bound_stone) from floorSealY all the way up to ceilY.
                if (isRim || d2 >= wallOuter) {
                    for (int y = floorSealY; y <= ceilY; y++) {
                        level.setBlock(m.set(x, y, z), boundSkin, Block.UPDATE_CLIENTS);
                    }
                    continue;
                }

                // Inner misty fog wall face (playable right up to it; backed immediately by bound_stone).
                if (d2 >= wallInner) {
                    level.setBlock(m.set(x, floorSealY, z), boundSkin, Block.UPDATE_CLIENTS);
                    for (int y = floorSealY + 1; y < ceilY; y++) {
                        level.setBlock(m.set(x, y, z), pal.fogWall(), Block.UPDATE_CLIENTS);
                    }
                    level.setBlock(m.set(x, ceilY, z), skyCap, Block.UPDATE_CLIENTS);
                    continue;
                }

                // Sculpted lagoon floor & sandbars via smooth deterministic trig harmonics.
                double wave = Math.sin(dx * 0.045) * Math.cos(dz * 0.045)
                        + 0.45 * Math.sin((dx + dz) * 0.07)
                        + 0.30 * Math.cos((dx - dz) * 0.09);

                // Arrival sandbar around southern pier (dx ~ 0, dz ~ +105)
                double arrivalDist = Math.hypot(dx, dz - 105);
                // Camp island for trapped Lantern Wardens (dx ~ -42, dz ~ +35)
                double campDist = Math.hypot(dx + 42, dz - 35);
                // Temple tree island (dx ~ +52, dz ~ +18)
                double templeDist = Math.hypot(dx - 52, dz - 18);
                // Sealed Vault reef (dx ~ -62, dz ~ -42)
                double vaultDist = Math.hypot(dx + 62, dz + 42);

                int floorY;
                if (arrivalDist < 18.0) {
                    floorY = wy + (arrivalDist < 12.0 ? 1 : 0);
                } else if (campDist < 18.0) {
                    floorY = wy + (campDist < 13.0 ? 1 : 0);
                } else if (templeDist < 22.0) {
                    floorY = wy + (templeDist < 16.0 ? 2 : 1);
                } else if (vaultDist < 16.0) {
                    floorY = wy + (vaultDist < 11.0 ? 1 : 0);
                } else if (wave > 0.72) {
                    floorY = wy + 1; // Emergent sandbar
                } else if (wave > 0.35) {
                    floorY = wy - 1; // Knee/waist shallows
                } else {
                    floorY = wy - 4; // Deeper lagoon channel
                }

                // Unbreakable bound_stone seal beneath the entire lagoon + invisible sky cap overhead.
                level.setBlock(m.set(x, floorSealY, z), boundSkin, Block.UPDATE_CLIENTS);
                for (int y = floorSealY + 1; y < floorY; y++) {
                    level.setBlock(m.set(x, y, z), pal.lagoonBed(), Block.UPDATE_CLIENTS);
                }
                BlockState surface = (floorY >= wy - 1) ? pal.sandBar() : pal.lagoonBed();
                level.setBlock(m.set(x, floorY, z), surface, Block.UPDATE_CLIENTS);

                if (floorY < wy) {
                    for (int y = floorY + 1; y <= wy; y++) {
                        level.setBlock(m.set(x, y, z), pal.water(), Block.UPDATE_CLIENTS);
                    }
                }
                level.setBlock(m.set(x, ceilY, z), skyCap, Block.UPDATE_CLIENTS);
            }
        }

        // Arrival marble landing plinth at (ox, wy + 1, oz + 105)
        BlockPos arrival = new BlockPos(ox, wy + 1, oz + 105);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean rim = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                level.setBlock(arrival.offset(dx, 0, dz), rim ? pal.marbleTrim() : pal.marble(), Block.UPDATE_CLIENTS);
            }
        }
        // Four broken marble bollards framing the arrival dock
        for (int sx : new int[]{-4, 4}) {
            for (int sz : new int[]{-4, 4}) {
                level.setBlock(arrival.offset(sx, 1, sz), pal.marblePillar(), Block.UPDATE_CLIENTS);
                level.setBlock(arrival.offset(sx, 2, sz), pal.marblePillar(), Block.UPDATE_CLIENTS);
                level.setBlock(arrival.offset(sx, 3, sz), pal.verdigris(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
