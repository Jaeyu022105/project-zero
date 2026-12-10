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

    // ---- Mistfall Cave & Houzhan fight staging (§22c, §23a) ----
    /** Cave horizontal radius (~40 blocks across for 6.2-block Houzhan). */
    public static final int CAVE_RADIUS = 20;
    /** Cave interior ceiling height (24 blocks tall for leaps and pillars). */
    public static final int CAVE_HEIGHT = 24;
    /** Distance from Houzhan at which crossing into the arena triggers the entrance beat. */
    public static final double INTRO_TRIGGER_RADIUS = 19.0;
    /** Non-locking intro beat duration in ticks (2.5 seconds; both sides invulnerable). */
    public static final int INTRO_TICKS = 50;
    /** Scripted death beat duration in ticks (2.5 seconds: stagger, kneel, staff shrink, mist clear). */
    public static final int DEATH_BEAT_TICKS = 50;
    /** Open-arena radius once Houzhan smashes the mist curtain onto the Pillar Way (<20% HP). */
    public static final double STRETCH_OPEN_RADIUS = 48.0;
    /** Open-arena grace ticks (10 seconds) when all players leave before boss resets (§23a). */
    public static final int OPEN_ARENA_RESET_GRACE_TICKS = 200;
    /** How long cracked-stone floor decals persist after a Pillar Slam before fading back. */
    public static final int FLOOR_CRACK_DURATION_TICKS = 160;
    /** Radius of cracked-stone decals around a Pillar Slam impact. */
    public static final int FLOOR_CRACK_RADIUS = 5;
    /** Number of Mist Macaques perched inside Mistfall Cave before the fight begins. */
    public static final int CAVE_MACAQUE_COUNT = 5;

    // ---- Houzhan signature moves (§22c, §22i) ----
    /** Phase 1 wall-to-wall hop count for Ledge Relay. */
    public static final int LEDGE_HOPS_PHASE_ONE = 3;
    /** Phase 2 min/max wall-to-wall hop count for Ledge Relay (4 to 5 hops). */
    public static final int LEDGE_HOPS_PHASE_TWO_MIN = 4;
    public static final int LEDGE_HOPS_PHASE_TWO_MAX = 5;
    /** Ticks Houzhan clings to each wall anchor (10 to 16 ticks). */
    public static final int LEDGE_CLING_MIN_TICKS = 10;
    public static final int LEDGE_CLING_MAX_TICKS = 16;
    /** Minimum distance in blocks between consecutive wall anchors. */
    public static final double LEDGE_MIN_HOP_DIST = 12.0;
    /** Flight duration in ticks for each wall-to-wall leap. */
    public static final int LEDGE_LEAP_TICKS = 11;
    /** Duration in ticks of the temporary wall scuff decal on each anchor. */
    public static final int LEDGE_SCUFF_DURATION_TICKS = 70;
    /** Poise threshold from ranged/spell hits while clinging to knock Houzhan off the wall. */
    public static final double LEDGE_KNOCKDOWN_POISE = 12.0;
    /** Multiplier turning raw damage into cling-knockdown poise for ranged/spell hits. */
    public static final double LEDGE_RANGED_POISE_PER_DAMAGE = 2.0;
    /** Stagger duration (ticks) when knocked off a wall anchor. */
    public static final int LEDGE_KNOCKDOWN_STAGGER_TICKS = 70;
    /** Shockwave ring visual radius on Plunging Staff impact. */
    public static final double PLUNGE_SHOCKWAVE_RADIUS = 5.5;
    /** Straight-line dive speed (blocks/tick) during Plunging Staff. */
    public static final double PLUNGE_DIVE_SPEED = 2.6;

    /** Staff Wheel horizontal reach (blocks) at Houzhan's scaled size. */
    public static final double STAFF_WHEEL_REACH = 4.5;

    /** Tip Perch vertical staff extension height (blocks above ground). */
    public static final double TIP_PERCH_HEIGHT = 8.0;
    /** Ticks spent balanced on the staff tip tracking the player before striking (20 to 30 ticks). */
    public static final int TIP_PERCH_MIN_TICKS = 20;
    public static final int TIP_PERCH_MAX_TICKS = 30;
    /** Ticks to plant and extend the staff upward before balance begins. */
    public static final int TIP_PERCH_CLIMB_TICKS = 10;
    /** Minimum raw hit damage to count as a "heavy" strike when hitting the staff base with a non-blunt weapon. */
    public static final float TIP_PERCH_HEAVY_DAMAGE = 8.0F;
    /** Minimum melee poise damage to count as a heavy strike against the staff base. */
    public static final double TIP_PERCH_HEAVY_POISE = 10.0;
    /** Horizontal radius around the staff foot for AoE/skill hits that shake him off the perch. */
    public static final double TIP_PERCH_BASE_CHECK_RADIUS = 3.2;
    /** Stagger duration (ticks) when shaken off Tip Perch. */
    public static final int TIP_PERCH_STAGGER_TICKS = 75;
    /** Felled-staff line length (blocks) and half-width (blocks) for Tip Perch's tree-fall finisher. */
    public static final double TIP_PERCH_FELL_LENGTH = 12.0;
    public static final double TIP_PERCH_FELL_HALF_WIDTH = 2.1;
}
