package com.projectzero.gates.red.world;

import com.projectzero.gates.GateRank;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * One Sealed Vault ruin on the western reef holding the richest rank-scaled loot chests in the world,
 * guarded by a mini-boss (§9).
 * TODO(claude-art): sculpted Aurelline vault doors, gilded bronze trim, and vault rune pillars.
 */
public final class SealedVaultPiece {
    private SealedVaultPiece() {}

    /** Builds the vault chamber and returns the mini-boss guard spawn position in front of the vault. */
    public static BlockPos build(ServerLevel level, BlockPos center, GateRank rank, RedWorldPalette pal, RandomSource rng) {
        int rx = 7, rz = 7, h = 7;
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                boolean wall = Math.abs(dx) == rx || Math.abs(dz) == rz;
                boolean door = dz == rz && Math.abs(dx) <= 1;
                level.setBlock(center.offset(dx, 0, dz), wall ? pal.verdigris() : pal.marble(), Block.UPDATE_CLIENTS);
                level.setBlock(center.offset(dx, h, dz), pal.marbleBrick(), Block.UPDATE_CLIENTS);
                for (int y = 1; y < h; y++) {
                    if (wall && !(door && y <= 3)) {
                        level.setBlock(center.offset(dx, y, dz),
                                (Math.abs(dx) == rx && Math.abs(dz) == rz) ? pal.verdigris() : pal.marbleBrick(),
                                Block.UPDATE_CLIENTS);
                    } else {
                        level.setBlock(center.offset(dx, y, dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        // Verdigris bronze archway framing the vault entrance
        for (int y = 1; y <= 4; y++) {
            level.setBlock(center.offset(-2, y, rz), pal.verdigris(), Block.UPDATE_CLIENTS);
            level.setBlock(center.offset(2, y, rz), pal.verdigris(), Block.UPDATE_CLIENTS);
        }
        for (int dx = -2; dx <= 2; dx++) {
            level.setBlock(center.offset(dx, 4, rz), pal.verdigris(), Block.UPDATE_CLIENTS);
        }
        level.setBlock(center.offset(0, h - 1, 0), pal.lightBlock(), Block.UPDATE_CLIENTS);

        // Two rich rank-scaled vault chests inside
        RedGateLoot.placeCache(level, center.offset(-3, 1, -4), rank, true, rng);
        RedGateLoot.placeCache(level, center.offset(3, 1, -4), rank, true, rng);

        // Forecourt plaza where the mini-boss stands watch
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = rz + 1; dz <= rz + 7; dz++) {
                level.setBlock(center.offset(dx, 0, dz), pal.marble(), Block.UPDATE_CLIENTS);
            }
        }
        return center.offset(0, 1, rz + 4);
    }
}
