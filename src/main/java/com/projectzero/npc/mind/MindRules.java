package com.projectzero.npc.mind;

/**
 * Tunable constants for the NPC mind system (DESIGN-DOCUMENT.md §26c):
 * personality rolls, need decay/refill rates, schedule bending, memories,
 * reactions, price hooks, and work-loop pacing.
 */
public final class MindRules {
    private MindRules() {}

    // ---- Thinking cadence & player activation range ----
    public static final int THINK_MIN_TICKS = 40;
    public static final int THINK_MAX_TICKS = 80;
    public static final double ACTIVE_PLAYER_RANGE = 64.0;
    public static final double ACTIVE_PLAYER_RANGE_SQR = ACTIVE_PLAYER_RANGE * ACTIVE_PLAYER_RANGE;

    // ---- Personality clamps ----
    public static final float GUARD_MIN_NERVE = 0.30F;
    public static final float SMITH_MIN_NERVE = 0.30F;

    // ---- Needs (0..100) ----
    public static final float NEED_MIN = 0.0F;
    public static final float NEED_MAX = 100.0F;
    /** Hunger drains 100 -> 0 in ~1 in-game day (24,000 ticks). */
    public static final float HUNGER_DECAY_PER_TICK = 100.0F / 24000.0F;
    /** Rest drains 100 -> 0 in ~1 in-game day (24,000 ticks). */
    public static final float REST_DECAY_PER_TICK = 100.0F / 24000.0F;
    /** Company base drain (~72 points/day), scaled up for warm NPCs and down for cold ones. */
    public static final float COMPANY_DECAY_BASE_PER_TICK = 72.0F / 24000.0F;
    public static final float COMPANY_WARMTH_SCALE = 0.50F;

    /** Need refill rates per tick during meal, sleep, or socialising. */
    public static final float EAT_REFILL_PER_TICK = 0.18F;
    public static final float SLEEP_REFILL_PER_TICK = 0.16F;
    public static final float CHAT_REFILL_PER_TICK = 0.12F;
    public static final float PEER_GREET_COMPANY_GAIN = 6.0F;
    public static final float DIALOGUE_COMPANY_GAIN = 8.0F;

    // ---- Schedule-bending thresholds (shifted by Drive) ----
    public static final float HUNGER_LOW_THRESHOLD = 25.0F;
    public static final float HUNGER_URGENT_THRESHOLD = 14.0F;
    public static final float COMPANY_LOW_THRESHOLD = 25.0F;
    public static final float REST_LOW_THRESHOLD = 20.0F;
    public static final float REST_URGENT_THRESHOLD = 10.0F;
    /** Maximum shift applied to thresholds by personality drive (+drive waits longer). */
    public static final float DRIVE_THRESHOLD_SHIFT = 7.0F;
    /** Maximum time by which needs bend a schedule boundary (1 in-game hour = 1000 ticks). */
    public static final long SCHEDULE_BEND_TICKS = 1000L;

    // ---- Memory ----
    public static final int MAX_MEMORIES = 8;
    /** Memories fade after 7 in-game days. */
    public static final long MEMORY_FADE_TICKS = 7L * 24000L;
    public static final double GATE_MEMORY_RADIUS = 160.0;
    public static final double NEIGHBOUR_LOST_RADIUS = 96.0;

    // ---- Nearby reactions ----
    public static final double THREAT_RADIUS = 12.0;
    public static final double STARE_RADIUS = 4.0;
    public static final int STARE_REACT_TICKS = 60;   // 3 s
    public static final int STARE_MEMORY_TICKS = 100; // 5 s
    public static final double PEER_GREET_RADIUS = 3.0;
    public static final float PEER_GREET_CHANCE = 0.30F;
    public static final long PEER_GREET_COOLDOWN_TICKS = 300L;
    public static final double SHOP_ENTER_RADIUS = 5.0;
    public static final double FLEE_DOOR_SEARCH_RADIUS = 18.0;

    // ---- Shop price hook (±10% cap) ----
    public static final double MAX_PRICE_MOD = 0.10;
    public static final double WARMTH_PRICE_WEIGHT = 0.04;
    public static final double MEMORY_PRICE_WEIGHT = 0.06;

    // ---- Visible work-loop pacing (8-20 s per step) ----
    public static final int WORK_STEP_MIN_TICKS = 160;
    public static final int WORK_STEP_MAX_TICKS = 400;
}
