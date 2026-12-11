package com.projectzero.gates.red;

import com.projectzero.gates.GateRank;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;

/**
 * Tuning knobs and gamerule for Red Gate Worlds (DESIGN-DOCUMENT.md §9, ROADMAP item 14).
 */
public final class RedGateRules {
    private RedGateRules() {}

    public static GameRules.Key<GameRules.BooleanValue> RULE_RED_GATES;

    /** Spacing between generated Red Gate World regions inside {@code projectzero:red_gate}. */
    public static final int REGION_STRIDE = 4096;

    /** Default sea level in The Drowned Colonnade. */
    public static final int LAGOON_WATER_Y = 64;

    /** Default playable radius of a red gate world (~1000 blocks across, data-driven in red_worlds JSON). */
    public static final int DEFAULT_WORLD_RADIUS = 500;

    /** Chunk streaming radius around each player inside a chunked red gate world. */
    public static final int STREAM_CHUNK_RADIUS = 6;

    /** Initial chunk radius built synchronously around arrival/teleport spots so entry never freezes. */
    public static final int ENTRY_SYNC_CHUNK_RADIUS = 2;

    /** Maximum chunks built per server tick while streaming a red gate world. */
    public static final int CHUNKS_PER_TICK_BUDGET = 3;

    /** Chunk radius pre-built around each landmark (temple tree, High Court, sky fragments) in the background. */
    public static final int LANDMARK_CHUNK_RADIUS = 3;

    /** Player proximity radius (blocks) that triggers lazy district mob-zone spawning. */
    public static final double MOB_ZONE_WAKE_RADIUS = 104.0;

    /** Approach radius in blocks for the System red-gate warning. */
    public static final double APPROACH_WARNING_RADIUS = 22.0;

    /** Number of sequential health bars for The Last Magistrate (via FloorBossController). */
    public static final int MAGISTRATE_BARS = 3;

    /** Final-bar HP fraction at which The Last Magistrate tears the waterfall behind its throne. */
    public static final float MAGISTRATE_WATERFALL_HP_RATIO = 0.30F;

    /** Duration (ticks) of the knee-deep hall flood during Tide Verdict. */
    public static final int TIDE_VERDICT_FLOOD_TICKS = 160;

    /** Interval (ticks) between waterfall curtain push pulses in Magistrate's 30% phase. */
    public static final int WATERFALL_CURTAIN_INTERVAL = 50;

    /** Probability that a newly spawned C+ gate becomes a Red Gate. */
    public static double redGateChance(GateRank rank) {
        return switch (rank) {
            case E, D -> 0.0;
            case C -> 0.03;
            case B -> 0.05;
            case A -> 0.08;
            case S -> 0.10;
        };
    }

    public static boolean rollRedGate(GateRank rank, RandomSource random) {
        double chance = redGateChance(rank);
        return chance > 0.0 && random.nextDouble() < chance;
    }

    /** Boss effective rank inside a Red Gate: A rank in C/B gates, S rank in A/S gates. */
    public static GateRank bossRankFor(GateRank gateRank) {
        return switch (gateRank) {
            case E, D, C, B -> GateRank.A;
            case A, S -> GateRank.S;
        };
    }

    public static void init() {
        if (RULE_RED_GATES == null) {
            RULE_RED_GATES = GameRules.register("projectzero:redGates", GameRules.Category.MISC,
                    GameRules.BooleanValue.create(true));
        }
    }
}
