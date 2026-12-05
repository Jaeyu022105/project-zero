package com.projectzero.mobs.sentinel;

/**
 * Balance numbers for the Riftbound Sentinel boss (DESIGN-DOCUMENT.md §10).
 */
public final class SentinelRules {
    private SentinelRules() {}

    /** Base max health before rank and gate-boss scaling (scaled at C-rank x4 * boss mult). */
    public static final double BASE_HEALTH = 120.0;

    /** Base melee attack damage before rank scaling (heavy, readable hits). */
    public static final double BASE_ATTACK_DAMAGE = 8.0;

    /** Deliberate heavy-armour walking speed. */
    public static final double MOVEMENT_SPEED = 0.27;

    /** High knockback resistance so regular hits don't push the Sentinel around. */
    public static final double KNOCKBACK_RESISTANCE = 0.85;

    /** Base armour value. */
    public static final double ARMOR = 6.0;

    /** Aggro follow range. */
    public static final double FOLLOW_RANGE = 40.0;

    /** Hitbox dimensions (~1.4x player height). */
    public static final float HITBOX_WIDTH = 0.9F;
    public static final float HITBOX_HEIGHT = 2.6F;

    /** Visual render scale on the placeholder HumanoidModel. */
    public static final float RENDER_SCALE = 1.4F;

    /** Health fraction that queues the phase 2 transition. */
    public static final float PHASE_TWO_HEALTH_RATIO = 0.50F;

    /** Invulnerable roar/crystal-flare transition duration in ticks (2 seconds). */
    public static final int TRANSITION_TICKS = 40;

    /** Phase 2 speeds up Phase 1 opening poses by this many ticks (harder via timing, not damage). */
    public static final int PHASE_TWO_WINDUP_REDUCTION = 2;

    /** Radius in blocks for the outdoor boss bar and phase-transition [System] notice. */
    public static final double BOSS_BAR_RADIUS = 48.0;

    /** Preferred melee standoff distance while circling between attacks. */
    public static final double PREFERRED_RANGE = 3.4;
}
