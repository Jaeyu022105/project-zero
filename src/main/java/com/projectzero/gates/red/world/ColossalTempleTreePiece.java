package com.projectzero.gates.red.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * One colossal ancient tree grown straight through a ruined pale-marble Aurelline temple (§9).
 * TODO(claude-art): bespoke gnarled bark, root buttresses, and shattered temple dome reliefs.
 */
public final class ColossalTempleTreePiece {
    private ColossalTempleTreePiece() {}

    public static void build(ServerLevel level, BlockPos center, RedWorldPalette pal) {
        // Ruined marble temple base (22x22) cracked open by the trunk
        int r = 11;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                boolean rim = Math.abs(dx) == r || Math.abs(dz) == r;
                level.setBlock(center.offset(dx, 0, dz), rim ? pal.marbleTrim() : pal.marble(), Block.UPDATE_CLIENTS);
                if (rim && (Math.abs(dx) > 3 && Math.abs(dz) > 3)) {
                    int wallH = 6 + Math.floorMod(Math.abs(dx * 5 + dz * 3), 4);
                    for (int y = 1; y <= wallH; y++) {
                        level.setBlock(center.offset(dx, y, dz), pal.marbleBrick(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        // Corner pillars with verdigris caps
        for (int sx : new int[]{-r + 2, r - 2}) {
            for (int sz : new int[]{-r + 2, r - 2}) {
                for (int y = 1; y <= 11; y++) {
                    level.setBlock(center.offset(sx, y, sz), pal.marblePillar(), Block.UPDATE_CLIENTS);
                }
                level.setBlock(center.offset(sx, 12, sz), pal.verdigris(), Block.UPDATE_CLIENTS);
            }
        }

        // Colossal twisted trunk bursting straight up through the temple roof (radius 4, height 34)
        for (int y = -2; y <= 34; y++) {
            double radius = y < 6 ? 4.4 - y * 0.25 : (y > 26 ? 2.5 : 3.0);
            int ri = (int) Math.ceil(radius);
            int twistX = (int) Math.round(Math.sin(y * 0.14) * 1.4);
            int twistZ = (int) Math.round(Math.cos(y * 0.14) * 1.4);
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    if (dx * dx + dz * dz <= radius * radius) {
                        level.setBlock(center.offset(dx + twistX, y, dz + twistZ), pal.bark(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // Four spreading surface roots gripping the broken marble floor
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            for (int step = 3; step <= 13; step++) {
                int y = Math.max(0, 4 - step / 3);
                level.setBlock(center.offset(d[0] * step, y, d[1] * step), pal.bark(), Block.UPDATE_CLIENTS);
                level.setBlock(center.offset(d[0] * step, y + 1, d[1] * step), pal.moss(), Block.UPDATE_CLIENTS);
            }
        }

        // Wide emerald-aqua canopy crowning the temple (y = 28..38)
        int crownY = 33;
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -15; dz <= 15; dz++) {
                for (int dy = -4; dy <= 5; dy++) {
                    double dist = (dx * dx + dz * dz) / 225.0 + (dy * dy) / 22.0;
                    if (dist <= 1.0 && (Math.abs(dx * 17 + dz * 31 + dy * 7) % 5 != 0)) {
                        level.setBlock(center.offset(dx, crownY + dy, dz), pal.foliage(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        // Hanging moss curtains from canopy edges
        for (int a = 0; a < 16; a++) {
            double ang = (Math.PI * 2.0 * a) / 16.0;
            int vx = (int) Math.round(Math.cos(ang) * 12.0);
            int vz = (int) Math.round(Math.sin(ang) * 12.0);
            for (int vy = 0; vy < 8; vy++) {
                level.setBlock(center.offset(vx, crownY - 4 - vy, vz), Blocks.VINE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
