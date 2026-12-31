package com.projectzero.mobs.elder;

import com.projectzero.den.shade.ShadeRules;

/**
 * Balance numbers for the four ancient dragons (DESIGN-DOCUMENT.md §22k, ROADMAP 32): world bosses, one to a continent,
 * and the only dragons that answer the Umbral Monarch. Base values before {@code MobScaling} at S rank. Distances named
 * "body" are in blocks at size 1 and grow with the dragon.
 */
public final class AncientDragonRules {
    private AncientDragonRules() {}

    public static final float WIDTH = 1.3F, HEIGHT = 2.4F;
    /** About 13 blocks to the crest, 41 from nose to tail and 50 from wingtip to wingtip (§17d). */
    public static final float SIZE = 5.0F;
    /** Raised it has to land where its Monarch stands; it grows a little with each grade. */
    public static final float RAISED_SIZE = 1.9F, RAISED_PER_GRADE = 0.12F;

    public static final double BASE_HEALTH = 820.0, BASE_ATTACK_DAMAGE = 16.0, ARMOR = 13.0, MOVEMENT_SPEED = 0.30;
    public static final float STEP_HEIGHT = 2.6F;

    public static final float HEAD_MULT = 1.25F, DOWN_HEAD_MULT = 1.6F, WING_MULT = 0.85F, TAIL_MULT = 0.7F;

    public static final float PHASE_TWO = 0.68F, PHASE_THREE = 0.34F;
    public static final int TRANSITION_TICKS = 60, DEATH_TICKS = 110;

    // ---- the place it fights in
    public static final double ARENA_RADIUS = 58.0, ARENA_HEADROOM = 60.0;
    /** Its feet stay within this of its heart. */
    public static final double ROAM_RADIUS = 34.0;
    public static final double PREFERRED_RANGE = 12.0;
    public static final double FRONT_HALF_ANGLE = 65.0, BEHIND_MIN_ANGLE = 115.0;

    // ---- shot out of the sky
    /** Hurt this much (share of full health) in one flight, it falls. */
    public static final float FALL_SHARE = 0.045F;
    public static final int FALL_STAGGER_TICKS = 130;

    // ---- its breath on the ground: a stream that sweeps from one side to the other
    public static final double BREATH_RANGE = 34.0, BREATH_SWEEP_DEGREES = 42.0, BREATH_HALF_WIDTH_DEGREES = 9.0;

    // ---- in the air
    public static final double DIVE_HEIGHT = 24.0, DIVE_SPEED = 2.6, DIVE_RADIUS = 10.0;
    public static final double HOVER_HEIGHT = 17.0, HOVER_RING = 16.0;
    public static final int RAIN_INTERVAL = 9, RAIN_FALL_TICKS = 26;
    public static final double RAIN_RADIUS = 3.0;
    public static final double STRAFE_HEIGHT = 11.0, STRAFE_REACH = 32.0, STRAFE_WIDTH = 4.2;
    /** Its last word: the whole arena, but for the places it leaves clear. */
    public static final double DOOM_HEIGHT = 18.0, REFUGE_RADIUS = 4.5, REFUGE_RING = 20.0;
    public static final int REFUGES = 3;

    // ---- what stays on the ground
    public static final int POOL_TICKS_FIRE = 100, POOL_TICKS_VENOM = 200;
    public static final double POOL_RADIUS = 3.0;
    public static final float POOL_DAMAGE = 0.22F;

    // ---- its own art
    public static final int ERUPTION_DELAY = 24, BOLT_DELAY = 26, BOLT_LOCK = 9;
    public static final double ERUPTION_RADIUS = 3.4, BOLT_RADIUS = 2.6;
    /** Two people this close share a bolt. */
    public static final double BOLT_ARC = 5.0;
    public static final double RING_SPEED = 0.85, RING_MAX = 34.0;

    // ---- raised
    public static final int RISE_TICKS = 34, SINK_TICKS = 26, CATCH_TICKS = 60;
    /** Room it needs overhead to come. */
    public static final int CALL_HEADROOM = 9;

    public static double raisedSize(ShadeRules.Grade grade) { return RAISED_SIZE + RAISED_PER_GRADE * grade.ordinal(); }

    /** A body this long can be called from anywhere beside it, not only from its middle. */
    public static final double BODY_REACH = 13;
}
