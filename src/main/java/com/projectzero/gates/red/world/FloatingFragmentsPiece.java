package com.projectzero.gates.red.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Floating broken fragments of the old Aurelline city suspended in the sky above the lagoon,
 * trailing vines and slender waterfalls (§9).
 * TODO(claude-art): shattered floating arches, rune-lit undersides, and hanging garden terraces.
 */
public final class FloatingFragmentsPiece {
    private FloatingFragmentsPiece() {}

    public static void build(ServerLevel level, BlockPos center, int radius, boolean withWaterfall, RedWorldPalette pal) {
        // Tapered rocky/marble underside + flat ruined marble courtyard top
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > radius) continue;
                int depth = (int) Math.round((1.0 - dist / radius) * (radius * 0.85));
                for (int dy = -depth; dy <= 0; dy++) {
                    level.setBlock(center.offset(dx, dy, dz),
                            dy == 0 ? (dist > radius - 1.5 ? pal.moss() : pal.marble()) : pal.marbleBrick(),
                            Block.UPDATE_CLIENTS);
                }
            }
        }

        // Ruined marble arch standing atop the floating fragment
        int span = Math.max(3, radius / 2);
        for (int y = 1; y <= 6; y++) {
            level.setBlock(center.offset(-span, y, 0), pal.marblePillar(), Block.UPDATE_CLIENTS);
            level.setBlock(center.offset(span, y, 0), pal.marblePillar(), Block.UPDATE_CLIENTS);
        }
        for (int dx = -span; dx <= span; dx++) {
            if (Math.abs(dx) <= 1) continue; // Broken apex gap
            level.setBlock(center.offset(dx, 7, 0), pal.marbleTrim(), Block.UPDATE_CLIENTS);
        }
        level.setBlock(center.offset(-span, 8, 0), pal.verdigris(), Block.UPDATE_CLIENTS);
        level.setBlock(center.offset(span, 8, 0), pal.verdigris(), Block.UPDATE_CLIENTS);

        // Trailing vines from underside
        for (int a = 0; a < 6; a++) {
            double ang = (Math.PI * 2.0 * a) / 6.0;
            int vx = (int) Math.round(Math.cos(ang) * (radius - 1));
            int vz = (int) Math.round(Math.sin(ang) * (radius - 1));
            for (int vy = 1; vy <= 6; vy++) {
                level.setBlock(center.offset(vx, -vy, vz), Blocks.VINE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        if (withWaterfall) {
            level.setBlock(center.offset(0, 0, radius - 1), pal.water(), Block.UPDATE_CLIENTS);
            for (int y = 1; y <= 36; y++) {
                BlockPos wp = center.offset(0, -y, radius);
                if (wp.getY() <= 64) break;
                level.setBlock(wp, pal.water(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
