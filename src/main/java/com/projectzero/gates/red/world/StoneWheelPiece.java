package com.projectzero.gates.red.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Great carved stone wheels half-sunk in the sandbars and lagoon shallows, overgrown with vines (§9).
 * TODO(claude-art): carved spoke reliefs, verdigris axle hubs, and custom overgrowth blocks.
 */
public final class StoneWheelPiece {
    private StoneWheelPiece() {}

    public static void build(ServerLevel level, BlockPos center, int radius, boolean alongX, RedWorldPalette pal) {
        int rOuter2 = radius * radius;
        int rInner2 = (radius - 2) * (radius - 2);
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                int d2 = a * a + b * b;
                boolean isRim = d2 <= rOuter2 && d2 >= rInner2;
                boolean isHub = d2 <= 4;
                boolean isSpoke = d2 < rInner2 && (Math.abs(a) <= 1 || Math.abs(b) <= 1 || Math.abs(Math.abs(a) - Math.abs(b)) <= 1);
                if (!isRim && !isHub && !isSpoke) continue;

                // Sink bottom third into the lagoon/sandbar
                int yOff = b + radius / 3;
                if (yOff < -3) continue;

                for (int t = -1; t <= 1; t++) {
                    if (isSpoke && !isRim && !isHub && t != 0) continue;
                    BlockPos p = alongX ? center.offset(a, yOff, t) : center.offset(t, yOff, a);
                    boolean mossPatch = Math.abs(a * 13 + b * 7) % 6 == 0 && yOff > 2;
                    level.setBlock(p, isHub ? pal.verdigris() : (mossPatch ? pal.moss() : pal.marbleBrick()), Block.UPDATE_CLIENTS);
                }

                if (isRim && yOff > 4 && Math.abs(a * 5 + b * 11) % 7 == 0) {
                    BlockPos vp = alongX ? center.offset(a, yOff - 1, 2) : center.offset(2, yOff - 1, a);
                    level.setBlock(vp, Blocks.VINE.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }
}
