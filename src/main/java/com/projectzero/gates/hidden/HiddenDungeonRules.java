package com.projectzero.gates.hidden;

import com.projectzero.gates.GateRank;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/**
 * Balance & roll rules for Hidden Ruin Seals and Double Dungeons ("a dungeon inside a dungeon",
 * DESIGN-DOCUMENT.md §9, ROADMAP.md item 9).
 */
public final class HiddenDungeonRules {
    private HiddenDungeonRules() {}

    /** Rank jump when a double dungeon awakens behind a cleared dungeon boss (+2 ranks, capped at S). */
    public static final int DOUBLE_DUNGEON_RANK_BOOST = 2;

    /** Mana Crystal Shards needed to unseal a dormant overworld ruin Hidden Seal. */
    public static final int OVERWORLD_SEAL_SHARD_COST = 3;

    /** Extra surge bonus inside hidden dungeons so they feel distinctly more dangerous. */
    public static final int HIDDEN_DUNGEON_SURGE_BONUS = 2;

    /** Roll chance that clearing a normal dungeon awakens a Double Dungeon seal behind the boss. */
    public static double doubleDungeonChance(GateRank clearedRank) {
        return switch (clearedRank) {
            case E -> 0.05;
            case D -> 0.08;
            case C -> 0.12;
            case B -> 0.18;
            case A -> 0.25;
            case S -> 0.35;
        };
    }

    /** Returns {@code base} boosted by {@link #DOUBLE_DUNGEON_RANK_BOOST}, capped at S. */
    public static GateRank boostedRank(GateRank base) {
        GateRank[] vals = GateRank.values();
        int idx = Math.min(vals.length - 1, base.ordinal() + DOUBLE_DUNGEON_RANK_BOOST);
        return vals[idx];
    }

    /** Search radius around the boss's death spot for a free place to put the Double Dungeon seal. */
    public static final int SEAL_SEARCH_RADIUS = 8;
    /** Preferred distance from the death spot, so the seal does not land under the dropped loot. */
    public static final int SEAL_PREFERRED_DISTANCE = 4;

    /**
     * Finds a spot in the boss cavern for the seal: an air block with two air blocks above it and a
     * solid floor below, closest to {@link #SEAL_PREFERRED_DISTANCE} from the boss. Never inside a wall
     * or floating in the air. Returns null when the cavern has no such spot (then no seal appears).
     */
    public static @Nullable BlockPos findSealSpot(ServerLevel level, BlockPos center) {
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        int r = SEAL_SEARCH_RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -3, -r), center.offset(r, 3, r))) {
            double horiz = Math.sqrt(p.distSqr(new BlockPos(center.getX(), p.getY(), center.getZ())));
            if (horiz < 2.0 || horiz > r) continue;
            if (!level.getBlockState(p).isAir()) continue;
            if (!level.getBlockState(p.above()).isAir() || !level.getBlockState(p.above(2)).isAir()) continue;
            var floor = level.getBlockState(p.below());
            if (!floor.isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)) continue;
            if (floor.is(Blocks.LAVA) || floor.is(Blocks.MAGMA_BLOCK)) continue;
            double score = Math.abs(horiz - SEAL_PREFERRED_DISTANCE) + Math.abs(p.getY() - center.getY()) * 0.5;
            if (score < bestScore) {
                bestScore = score;
                best = p.immutable();
            }
        }
        return best;
    }
}
