package com.projectzero.mobs.sentinel;

/**
 * Balance numbers for the Riftbound Sentinel boss (DESIGN-DOCUMENT.md §10).
 */
public final class SentinelRules {
    private SentinelRules() {}

    /** Base max health before rank and gate-boss scaling (scaled at C-rank x4 * boss mult). */
    public static final double BASE_HEALTH = 135.0;

    /** Base melee attack damage before rank scaling (heavy, readable hits). */
    public static final double BASE_ATTACK_DAMAGE = 9.0;

    /** Deliberate heavy-armour walking speed (slightly faster for longer strides). */
    public static final double MOVEMENT_SPEED = 0.30;

    /** High knockback resistance so regular hits don't push the Sentinel around. */
    public static final double KNOCKBACK_RESISTANCE = 0.94;

    /** Base armour value. */
    public static final double ARMOR = 6.0;

    /** Aggro follow range. */
    public static final double FOLLOW_RANGE = 44.0;

    /** Scale multiplier over the original 2.6-block Sentinel (reaches ~5.67 blocks tall). */
    public static final float SCALE = 2.18F;

    /** Hitbox dimensions (~5.67 blocks tall). */
    public static final float HITBOX_WIDTH = 0.9F * SCALE;
    public static final float HITBOX_HEIGHT = 2.6F * SCALE;

    /** Visual render scale on the placeholder HumanoidModel (1.4 * 2.18 = 3.052). */
    public static final float RENDER_SCALE = 1.4F * SCALE;

    /** Step height so a towering construct strides cleanly over 1-block ledges. */
    public static final float STEP_HEIGHT = 1.6F;

    /** Slower deliberate turn rate for a 5.6-block armoured boss. */
    public static final int TURN_SPEED = 18;

    /** Health fraction that queues the phase 2 transition. */
    public static final float PHASE_TWO_HEALTH_RATIO = 0.50F;

    /** Invulnerable roar/crystal-flare transition duration in ticks (2 seconds). */
    public static final int TRANSITION_TICKS = 40;

    /** Phase 2 speeds up Phase 1 opening poses by this many ticks (harder via timing, not damage). */
    public static final int PHASE_TWO_WINDUP_REDUCTION = 2;

    /** Radius in blocks for the outdoor boss bar and phase-transition [System] notice. */
    public static final double BOSS_BAR_RADIUS = 56.0;

    /** Preferred melee standoff distance while circling between attacks. */
    public static final double PREFERRED_RANGE = 5.8;
}
