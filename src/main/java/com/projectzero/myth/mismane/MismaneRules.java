package com.projectzero.myth.mismane;

/** Tuning constants for Mismane, the Bloodmoon Steppe lair lord (§33e). */
public final class MismaneRules {
    private MismaneRules() {}

    public static final int ARENA_RADIUS = 18;
    public static final double MAX_HEALTH = 360.0;
    public static final double ATTACK_DAMAGE = 15.0;
    public static final double MOVEMENT_SPEED = 0.28;
    /** Tail health as a fraction of max health (10%). */
    public static final float TAIL_HEALTH_RATIO = 0.10F;
    /** Weak-point multiplier when striking the serpent tail. */
    public static final float TAIL_WEAK_MULT = 1.5F;
    /** Poise required to stagger the ram head and cancel a cast. */
    public static final double RAM_STAGGER_POISE = 30.0;
    /** Ram cast cooldown in Phase 1 / Phase 2 (<= 40% HP). */
    public static final int RAM_CAST_COOLDOWN_P1 = 160;
    public static final int RAM_CAST_COOLDOWN_P2 = 80;
    public static final int RAM_CAST_TELL_TICKS = 30;
    /** Rear arc (degrees total) in which the serpent tail strikes. */
    public static final double TAIL_REAR_ARC_DEG = 120.0;
    public static final int TAIL_STRIKE_COOLDOWN = 45;
    public static final float PHASE_TWO_RATIO = 0.40F;
}
