package com.projectzero.myth.marblewidow;

/** Tuning constants for Marblewidow, the Salt Mirror Flats lair lord (§33e). */
public final class MarblewidowRules {
    private MarblewidowRules() {}

    public static final int ARENA_RADIUS = 20;
    public static final double MAX_HEALTH = 260.0;
    public static final double ATTACK_DAMAGE = 12.0;
    public static final double MOVEMENT_SPEED = 0.25;
    /** Gaze cycle cooldown range (15 to 20 seconds). */
    public static final int GAZE_COOLDOWN_MIN_TICKS = 300;
    public static final int GAZE_COOLDOWN_MAX_TICKS = 400;
    /** Tell while reaching for the mask before it comes off. */
    public static final int GAZE_TELL_TICKS = 20;
    /** Duration the mask stays off. */
    public static final int GAZE_ACTIVE_TICKS = 120;
    /** Gaze half-angle cone from the player's view toward Marblewidow's eye (degrees). */
    public static final double GAZE_HALF_ANGLE_DEG = 25.0;
    /** Max gaze range in blocks. */
    public static final double GAZE_RANGE = 24.0;
    /** Petrify buildup per tick while looking at the unmasked face. */
    public static final int PETRIFY_BUILD_PER_TICK = 4;
    /** Petrify decay per tick when looking away or shielded. */
    public static final int PETRIFY_DECAY_PER_TICK = 3;
    /** Root duration at full Petrify (3 seconds). */
    public static final int PETRIFY_ROOT_TICKS = 60;
    /** Stagger window when reflected by Mirrorwall (4 seconds). */
    public static final int MIRROR_STAGGER_TICKS = 80;
    /** Damage multiplier while staggered by Mirrorwall. */
    public static final float STAGGER_DAMAGE_MULT = 1.5F;
    /** Number of statue plinths that turn into loot chests on death. */
    public static final int STATUE_COUNT = 10;
}
