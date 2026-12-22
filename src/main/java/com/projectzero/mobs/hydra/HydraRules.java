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
    public static final float HEAD_REACH_HEIGHT = 12.0F;
    public static final float ORDINARY_HEAD_SIZE = 2.0F;
    public static final float ELDER_HEAD_SIZE = 2.6F;

    // ---- Where the heads sit (Claude 2026-12-22: Jaime found the old heads low and bunched on one side) ----
    /** Neck roots on the shoulder hump, measured from the body's feet: forward, up, and half the fan width. */
    public static final double NECK_ROOT_FORWARD = 4.6, NECK_ROOT_UP = 5.8, NECK_ROOT_HALF_WIDTH = 2.6;
    /** Ordinary heads rear this far forward and up; the Elder Head sits highest in the middle. */
    public static final double HEAD_FORWARD = 9.5, HEAD_UP = 9.6, ELDER_FORWARD = 8.6, ELDER_UP = 12.0;
    /** Stumps droop just past the neck roots. */
    public static final double STUMP_FORWARD = 6.8, STUMP_UP = 6.0;
    /** Heads risen out of a side pool in phase 2 stand this high over the water. */
    public static final double POOL_HEAD_UP = 6.0;

    /**
     * Fan angle (radians off the body's facing) of ordinary head slot i (1..8). The first four, the starting
     * heads, sit two each side of the Elder Head; regrown heads fill the outside and the gaps.
     */
    public static double headFan(int i) {
        return switch (i) {
            case 1 -> -0.42; case 2 -> 0.42; case 3 -> -0.84; case 4 -> 0.84;
            case 5 -> -1.2; case 6 -> 1.2; case 7 -> -0.63; case 8 -> 0.63;
            default -> 0.0;
        };
    }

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
