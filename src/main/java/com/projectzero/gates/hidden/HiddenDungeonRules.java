package com.projectzero.gates.hidden;

import com.projectzero.gates.GateRank;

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
}
