package com.projectzero.myth.thricemaw;

/** Tuning constants for Thricemaw, the A/S Bone Ossuary gate boss (§33e). */
public final class ThricemawRules {
    private ThricemawRules() {}

    public static final double MAX_HEALTH = 420.0;
    public static final double ATTACK_DAMAGE = 16.0;
    public static final double MOVEMENT_SPEED = 0.27;
    /** Each head (cinder, rime, rot) has an independent poise meter of 30. */
    public static final double HEAD_POISE_MAX = 30.0;
    /** A staggered head goes quiet for 10 seconds. */
    public static final int HEAD_STAGGER_TICKS = 200;
    /** Bit flags for the synced stagger_mask. */
    public static final int BIT_CINDER = 1;
    public static final int BIT_RIME = 2;
    public static final int BIT_ROT = 4;
    /** HP ratio triggering the howl and undead reinforcement wave. */
    public static final float HOWL_HP_RATIO = 0.30F;
    /** Long tell duration for the howl. */
    public static final int HOWL_TELL_TICKS = 40;
    /** Number of undead summoned from the Bone Ossuary pool after howling. */
    public static final int HOWL_SUMMON_COUNT = 5;
}
