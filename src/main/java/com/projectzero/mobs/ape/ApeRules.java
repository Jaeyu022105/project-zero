package com.projectzero.mobs.ape;

/**
 * Balance and hitbox constants for Mist Macaques and Houzhan, the Cloudstep Ape
 * (DESIGN-DOCUMENT.md §22c).
 */
public final class ApeRules {
    private ApeRules() {}

    // ---- Mist Macaque (D-rank, Beast) ----
    public static final float MACAQUE_WIDTH = 0.55F;
    public static final float MACAQUE_HEIGHT = 0.95F;
    public static final double MACAQUE_HEALTH = 16.0;
    public static final double MACAQUE_ATTACK = 3.5;
    public static final double MACAQUE_SPEED = 0.36;
    public static final double MACAQUE_THEFT_CHANCE = 0.25;
    public static final int MACAQUE_FLEE_TICKS = 200;
    public static final double MACAQUE_ESCAPE_DIST = 48.0;
    public static final double MACAQUE_RELIC_DROP_CHANCE = 0.60;

    // ---- Houzhan, the Cloudstep Ape (B-rank biome lord, Beast) ----
    /** Visual and hitbox scale factor (raises 2.75 base model to ~6.2 blocks tall). */
    public static final float HOUZHAN_SCALE = 2.25F;
    public static final float HOUZHAN_BASE_WIDTH = 1.1F;
    public static final float HOUZHAN_BASE_HEIGHT = 2.75F;
    /** Real creature size: towering 6.2-block stone-plated ape lord. */
    public static final float HOUZHAN_WIDTH = HOUZHAN_BASE_WIDTH * HOUZHAN_SCALE;
    public static final float HOUZHAN_HEIGHT = HOUZHAN_BASE_HEIGHT * HOUZHAN_SCALE;
    public static final float HOUZHAN_STEP_HEIGHT = 1.6F;
    public static final double HOUZHAN_PREFERRED_RANGE = 6.5;
    public static final int HOUZHAN_TURN_SPEED = 20;
    public static final double HOUZHAN_HEALTH = 210.0;
    public static final double HOUZHAN_ATTACK = 10.0;
    public static final double HOUZHAN_ARMOR = 8.0;
    public static final double HOUZHAN_KB_RESIST = 0.92;
    public static final double HOUZHAN_SPEED = 0.34;
    public static final float PHASE_TWO_HP_RATIO = 0.50F;
    public static final float STRETCH_PHASE_HP_RATIO = 0.20F;
    public static final int PHASE_TRANSITION_TICKS = 40;
    public static final int PHASE_TWO_WINDUP_REDUCTION = -2;
    public static final int MIST_DOUBLES_COOLDOWN_TICKS = 500;
    public static final int MIST_DOUBLE_LIFETIME_TICKS = 200;
    public static final int MIST_FOG_BLIND_TICKS = 60;
    public static final double MIST_FOG_RADIUS = 5.5;

    // ---- Player Mist Mirror decoy ----
    public static final int PLAYER_MIST_MIRROR_TICKS = 100; // 5s
    public static final double PLAYER_MIST_MIRROR_AGGRO_RADIUS = 12.0;

    // ---- Pillarstone Staff lengthened heavy thrust ----
    public static final double PILLARSTONE_HEAVY_REACH = 6.5;
    public static final int PILLARSTONE_HEAVY_COOLDOWN = 50;
}
