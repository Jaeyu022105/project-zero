package com.projectzero.mobs.giant;

import com.projectzero.lairs.ArenaRules;

/**
 * Balance, scale, hitbox, weak-point, and open-arena constants for Mythic Giants
 * (DESIGN-DOCUMENT.md §25, §26e).
 */
public final class GiantRules {
    private GiantRules() {}

    // ---- Quarry-Gaze, the Monolith Giant (A-rank open-arena quarry boss, Construct) ----
    /** Scales the 3.25-block base model to ~9.0 blocks tall. */
    public static final float MONOLITH_SCALE = 2.77F;
    public static final float MONOLITH_BASE_WIDTH = 1.30F;
    public static final float MONOLITH_BASE_HEIGHT = 3.25F;
    public static final float MONOLITH_WIDTH = MONOLITH_BASE_WIDTH * MONOLITH_SCALE;     // 3.60 blocks
    public static final float MONOLITH_HEIGHT = MONOLITH_BASE_HEIGHT * MONOLITH_SCALE;   // 9.00 blocks
    public static final float MONOLITH_STEP_HEIGHT = 2.5F;
    public static final int MONOLITH_TURN_SPEED = 14;
    public static final double MONOLITH_HEALTH = 260.0;
    public static final double MONOLITH_ATTACK = 13.0;
    public static final double MONOLITH_ARMOR = 10.0;
    public static final double MONOLITH_KB_RESIST = 0.98;
    public static final double MONOLITH_SPEED = 0.24;
    public static final double MONOLITH_PREFERRED_RANGE = 8.5;
    public static final double MONOLITH_OPEN_ARENA_RADIUS = ArenaRules.MONOLITH_GIANT_RADIUS;
    public static final int MONOLITH_RESET_GRACE_TICKS = ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS; // 10 s (§23a)
    /** Damage multiplier when striking the cracked mana-geode eye (high hits or any hit while staggered). */
    public static final float MONOLITH_EYE_WEAKPOINT_MULT = 1.75F;
    /** Vertical fraction of hitbox above which ranged/high hits strike the geode eye. */
    public static final double MONOLITH_EYE_HEIGHT_FRAC = 0.65;

    // ---- Skyridge Colossus (S-rank mythical mountain titan, Construct) ----
    /** Scales the 4.0-block base model to ~19.5 blocks tall. */
    public static final float COLOSSUS_SCALE = 4.88F;
    public static final float COLOSSUS_BASE_WIDTH = 1.45F;
    public static final float COLOSSUS_BASE_HEIGHT = 4.00F;
    public static final float COLOSSUS_WIDTH = COLOSSUS_BASE_WIDTH * COLOSSUS_SCALE;     // 7.08 blocks
    public static final float COLOSSUS_HEIGHT = COLOSSUS_BASE_HEIGHT * COLOSSUS_SCALE;   // 19.52 blocks
    public static final float COLOSSUS_STEP_HEIGHT = 4.0F;
    public static final int COLOSSUS_TURN_SPEED = 8;
    public static final double COLOSSUS_HEALTH = 480.0;
    public static final double COLOSSUS_ATTACK = 18.0;
    public static final double COLOSSUS_ARMOR = 14.0;
    public static final double COLOSSUS_KB_RESIST = 1.00;
    public static final double COLOSSUS_SPEED = 0.21;
    public static final double COLOSSUS_PREFERRED_RANGE = 13.5;
    public static final double COLOSSUS_OPEN_ARENA_RADIUS = ArenaRules.SKYRIDGE_COLOSSUS_RADIUS;
    public static final int COLOSSUS_RESET_GRACE_TICKS = ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS; // 10 s (§23a)

    // Multipart hitbox damage multipliers (Skyridge Colossus)
    public static final float TITAN_FOOT_MULT = 1.00F;
    public static final float TITAN_TORSO_MULT = 0.85F;
    public static final float TITAN_HAND_WEAKPOINT_MULT = 1.60F;
    public static final float TITAN_CROWN_WEAKPOINT_MULT = 2.00F;
    /** Footstep shockwave radius and minor tremor damage/knockback around each stride. */
    public static final double TITAN_STEP_SHOCKWAVE_RADIUS = 6.5;
    public static final float TITAN_STEP_TREMOR_DAMAGE = 3.0F;
    public static final int TITAN_STEP_COOLDOWN_TICKS = 24;
}
