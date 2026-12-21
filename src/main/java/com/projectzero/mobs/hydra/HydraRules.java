package com.projectzero.mobs.hydra;

/**
 * Balance, geometry, phase, regrowth, capstone, and arena constants for
 * Vashra, the Mire Hydra (DESIGN-DOCUMENT.md §33d).
 */
public final class HydraRules {
    private HydraRules() {}

    // ---- Body & head dimensions (§17d, §33f) ----
    public static final float BODY_WIDTH = 10.0F;
    public static final float BODY_HEIGHT = 4.0F;
    public static final float HEAD_REACH_HEIGHT = 8.0F;
    public static final float ORDINARY_HEAD_SIZE = 2.0F;
    public static final float ELDER_HEAD_SIZE = 2.6F;

    // ---- Combat stats (B-rank biome lord) ----
    public static final double BASE_HP = 420.0;
    public static final double BASE_ATTACK = 14.0;
    public static final double BASE_ARMOR = 9.0;
    public static final double BASE_SPEED = 0.22;
    public static final int XP_REWARD = 260;

    // ---- Head regrowth mechanics (§33d) ----
    /** Each ordinary head has 8% of the body's max HP. */
    public static final float HEAD_HP_FRACTION = 0.08F;
    public static final float ELDER_HEAD_HP_FRACTION = 0.14F;
    public static final int START_HEADS = 5; // 1 Elder + 4 ordinary
    public static final int MAX_HEADS = 9;
    /** Body takes 0.5x damage while more than 3 heads are alive. */
    public static final int GUARD_HEAD_THRESHOLD = 3;
    public static final float BODY_GUARD_MULT = 0.5F;
    /** 12 s before an uncauterised stump regrows two heads (6 s in Phase 3). */
    public static final int REGROW_TICKS = 240;
    public static final int PHASE3_REGROW_TICKS = 120;
    /** Animation lead-in ticks while state reads REGROWING before heads pop out. */
    public static final int REGROWING_TELL_TICKS = 40;
    /** At 9 heads regrowth stops and attacks speed up by 20%. */
    public static final float CAP_ATTACK_SPEED_MULT = 1.20F;

    // ---- Phases & Elder Head sealing (§33d) ----
    public static final float PHASE2_HP_FRACTION = 0.60F;
    public static final float PHASE3_HP_FRACTION = 0.25F;
    /** Elder Head cannot be severed until body is below 15% HP. */
    public static final float ELDER_SEVER_HP_FRACTION = 0.15F;
    /** 20 s for players to channel a capstone before Elder Head revives the hydra to 40%. */
    public static final int ELDER_REGROW_TICKS = 400;
    public static final float ELDER_REGROW_HP_FRACTION = 0.40F;
    /** 2 s capstone channel time (40 ticks) interrupted by damage. */
    public static final int CAPSTONE_CHANNEL_TICKS = 40;
    public static final double CAPSTONE_MAX_DIST = 6.5;

    // ---- Attacks & arena mechanics ----
    public static final int POOL_SPLASH_TELL_TICKS = 18;
    public static final int BRAZIER_IGNITE_TICKS = 200; // 10 s lit weapon
    public static final int BOG_SPIT_PUDDLE_TICKS = 120; // 6 s poison puddle
    public static final int DRAG_UNDER_TICKS = 40; // 2 s grab into pool
    public static final int DRAG_UNDER_REGRAB_CD = 120;
    public static final double REARING_CRASH_RADIUS = 12.0;

    // ---- Drowned temple arena layout (60 across, §17d) ----
    public static final int ARENA_RADIUS = 30;
    public static final int CENTRE_POOL_RADIUS = 8;
    public static final int SIDE_POOL_COUNT = 5;
    public static final int SIDE_POOL_OFFSET = 19;
    public static final int SIDE_POOL_RADIUS = 4;
    public static final int BRAZIER_COUNT = 6;
    public static final int CAPSTONE_COUNT = 3;

    // ---- Elder Hydra Eye trophy accessory ----
    public static final int ELDER_EYE_DELAY_TICKS = 40;
    public static final int ELDER_EYE_DURATION_TICKS = 100;
    public static final float ELDER_EYE_HEAL_PER_SEC = 1.0F;
}
