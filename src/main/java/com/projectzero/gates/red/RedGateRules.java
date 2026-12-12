package com.projectzero.gates.red;

import com.projectzero.gates.GateRank;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;

/**
 * Tuning knobs and gamerules for Red Gate Worlds (DESIGN-DOCUMENT.md §9, Red gate rules v2).
 */
public final class RedGateRules {
    private RedGateRules() {}

    public static GameRules.Key<GameRules.BooleanValue> RULE_RED_GATES;
    /** Ratio of inside red-gate time to outside time (default 24: 1 inside day = 1 outside hour). */
    public static GameRules.Key<GameRules.IntegerValue> RULE_RED_GATE_TIME_RATIO;
    /** Number of inside days before an uncleared sealed red gate breaks (default 7). */
    public static GameRules.Key<GameRules.IntegerValue> RULE_RED_GATE_BREAK_DAYS;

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

    /** 10-second party follow window after the first hunter enters, before the gate turns red and seals. */
    public static final int FOLLOW_WINDOW_TICKS = 200;

    /** Outside delay (~1 real minute) after the last hunter inside dies before a lost red gate breaks. */
    public static final int LOST_RAID_BREAK_DELAY_TICKS = 1200;

    /** Standard full Minecraft day length for a red gate's own inside clock (24000 ticks = ~20 real min). */
    public static final long DAY_TICKS = 24000L;

    /** Inside clock dusk-to-dawn night bounds (vanilla-equivalent dusk at 13000, dawn at 23000). */
    public static final long NIGHT_START_TICK = 13000L;
    public static final long NIGHT_END_TICK = 23000L;

    /** Default time ratio (1 inside day = 1 outside hour). */
    public static final int DEFAULT_TIME_RATIO = 24;

    /** Default inside days until a sealed red gate breaks if uncleared. */
    public static final int DEFAULT_BREAK_DAYS = 7;

    /** Hunger drains about twice as fast inside a red gate. */
    public static final double HUNGER_MULTIPLIER = 2.0;

    /** Warmth search radius around hunters for the chill hazard (lit campfire, fire, lava). */
    public static final int CHILL_WARMTH_RADIUS = 6;

    /** Maximum +level bonus red-world monsters accumulate (+1 per inside day, capped at +7). */
    public static final int MAX_DAY_LEVEL_BONUS = 7;

    /** Ticks between nocturnal patrol reinforcement spawns near hunters. */
    public static final long NIGHT_PATROL_INTERVAL_TICKS = 600L;

    /** Number of sequential health bars for The Last Magistrate (via FloorBossController). */
    public static final int MAGISTRATE_BARS = 3;

    /** Final-bar HP fraction at which The Last Magistrate tears the waterfall behind its throne. */
    public static final float MAGISTRATE_WATERFALL_HP_RATIO = 0.30F;

    /** Duration (ticks) of the knee-deep hall flood during Tide Verdict. */
    public static final int TIDE_VERDICT_FLOOD_TICKS = 160;

    /** Interval (ticks) between waterfall curtain push pulses in Magistrate's 30% phase. */
    public static final int WATERFALL_CURTAIN_INTERVAL = 50;

    /**
     * Probability that a newly spawned gate becomes a Red Gate (§9 Red gate rules v2).
     * E, D and C = 0; B = 5%; A = 8%; S = 10%.
     */
    public static double chance(GateRank rank) {
        return switch (rank) {
            case E, D, C -> 0.0;
            case B -> 0.05;
            case A -> 0.08;
            case S -> 0.10;
        };
    }

    /** Backwards-compatible alias for {@link #chance(GateRank)}. */
    public static double redGateChance(GateRank rank) {
        return chance(rank);
    }

    public static boolean rollRedGate(GateRank rank, RandomSource random) {
        double c = chance(rank);
        return c > 0.0 && random.nextDouble() < c;
    }

    /** Boss effective rank inside a Red Gate: A rank in C/B gates, S rank in A/S gates. */
    public static GateRank bossRankFor(GateRank gateRank) {
        return switch (gateRank) {
            case E, D, C, B -> GateRank.A;
            case A, S -> GateRank.S;
        };
    }

    /** Number of standard Aurelline monsters in a red gate break surge (plus 1 elite captain). */
    public static int breakSurgeCount(GateRank rank) {
        return switch (rank) {
            case E, D -> 5;
            case C -> 7;
            case B -> 9;
            case A -> 12;
            case S -> 15;
        };
    }

    public static void init() {
        if (RULE_RED_GATES == null) {
            RULE_RED_GATES = GameRules.register("projectzero:redGates", GameRules.Category.MISC,
                    GameRules.BooleanValue.create(true));
        }
        if (RULE_RED_GATE_TIME_RATIO == null) {
            RULE_RED_GATE_TIME_RATIO = GameRules.register("projectzero:redGateTimeRatio", GameRules.Category.MISC,
                    GameRules.IntegerValue.create(DEFAULT_TIME_RATIO));
        }
        if (RULE_RED_GATE_BREAK_DAYS == null) {
            RULE_RED_GATE_BREAK_DAYS = GameRules.register("projectzero:redGateBreakDays", GameRules.Category.MISC,
                    GameRules.IntegerValue.create(DEFAULT_BREAK_DAYS));
        }
    }
}
