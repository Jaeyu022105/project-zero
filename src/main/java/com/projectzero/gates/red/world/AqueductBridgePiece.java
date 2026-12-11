package com.projectzero.gates.red.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Broken arched marble aqueducts and bridges spanning sea channels across The Drowned Colonnade (§9).
 * TODO(claude-art): custom carved marble arches, weathered moldings, and hanging moss trims.
 */
public final class AqueductBridgePiece {
    private AqueductBridgePiece() {}

    /**
     * Builds a broken arched aqueduct / bridge along the Z axis (or X axis when {@code alongX} is true)
     * with deliberate collapsed gaps, flowing water channel on top, and mossy piers.
     */
    public static void build(ServerLevel level, BlockPos start, int length, int deckHeight,
                             boolean alongX, boolean carryWater, RedWorldPalette pal) {
        int span = 10;
        for (int i = 0; i < length; i++) {
            // Leave a dramatic collapsed gap in the middle-third of long aqueducts
            boolean collapsed = length >= 48 && i >= length / 2 - 4 && i <= length / 2 + 2;
            int local = i % span;
            boolean isPier = local == 0 || local == span - 1;

            for (int w = -2; w <= 2; w++) {
                BlockPos base = alongX ? start.offset(i, 0, w) : start.offset(w, 0, i);

                // Piers go down into the lagoon floor
                if (isPier && (Math.abs(w) == 2 || w == 0)) {
                    for (int y = -5; y <= deckHeight; y++) {
                        if (collapsed && y > 1) continue;
                        level.setBlock(base.offset(0, y, 0),
                                (y == deckHeight ? pal.marbleTrim() : pal.marblePillar()), Block.UPDATE_CLIENTS);
                    }
                }

                if (collapsed) continue;

                // Arch curve underside between piers
                int archLift = Math.min(local, span - 1 - local);
                int archBottom = deckHeight - Math.max(1, 4 - archLift);
                if (Math.abs(w) == 2) {
                    for (int y = archBottom; y <= deckHeight; y++) {
                        level.setBlock(base.offset(0, y, 0), pal.marbleBrick(), Block.UPDATE_CLIENTS);
                    }
                    // Low balustrade / parapet
                    if (i % 3 != 0) {
                        level.setBlock(base.offset(0, deckHeight + 1, 0),
                                (i % 5 == 0 ? pal.moss() : pal.marble()), Block.UPDATE_CLIENTS);
                    }
                } else {
                    // Road deck or aqueduct trough
                    level.setBlock(base.offset(0, deckHeight, 0), pal.marble(), Block.UPDATE_CLIENTS);
                    if (carryWater && w == 0) {
                        level.setBlock(base.offset(0, deckHeight + 1, 0), pal.water(), Block.UPDATE_CLIENTS);
                    } else if (i % 7 == 0 && w == 1) {
                        level.setBlock(base.offset(0, deckHeight + 1, 0), pal.moss(), Block.UPDATE_CLIENTS);
                    }
                }
            }
            // Small waterfall spilling where a water-carrying aqueduct breaks!
            if (carryWater && length >= 48 && (i == length / 2 - 5 || i == length / 2 + 3)) {
                BlockPos spill = alongX ? start.offset(i, deckHeight + 1, 0) : start.offset(0, deckHeight + 1, i);
                for (int y = 0; y <= deckHeight + 1; y++) {
                    level.setBlock(spill.offset(0, -y, 0), pal.water(), Block.UPDATE_CLIENTS);
                }
            }
        }
        // Keep sea channel clear of stray blocks under collapsed break
        if (length >= 48) {
            BlockPos mid = alongX ? start.offset(length / 2, 1, 0) : start.offset(0, 1, length / 2);
            level.setBlock(mid.above(2), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}
