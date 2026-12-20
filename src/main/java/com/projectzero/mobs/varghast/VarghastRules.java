package com.projectzero.mobs.varghast;

/**
 * Balance numbers for Varghast, the Unchained Wolf, the Bloodmoon Steppe world boss
 * (DESIGN-DOCUMENT.md §22c, §17d, §26e). Base values before {@code MobScaling} at S rank.
 */
public final class VarghastRules {
    private VarghastRules() {}

    public static final double BASE_HEALTH = 600.0;
    public static final double BASE_ATTACK_DAMAGE = 14.0;
    public static final double MOVEMENT_SPEED = 0.3;
    public static final double KNOCKBACK_RESISTANCE = 1.0;
    public static final double ARMOR = 12.0;
    public static final double FOLLOW_RANGE = 96.0;
    public static final float STEP_HEIGHT = 2.6F;

    /** Renderer scale over the model: ~10 blocks at the shoulder (§17d world bosses 9–16). */
    public static final float SCALE = 5.5F;
    /** Main hitbox: the chest and barrel. The head, forequarters and haunches get their own parts. */
    public static final float HITBOX_WIDTH = 6.0F;
    public static final float HITBOX_HEIGHT = 10.0F;

    /** Head: carried high (out of sword reach); drops to the ground when it bites or is staggered. */
    public static final float HEAD_SIZE = 4.5F;
    public static final double HEAD_FORWARD = 9.5;
    public static final double HEAD_Y = 6.8;
    public static final double HEAD_LOW_FORWARD = 11.0;
    public static final double HEAD_LOW_Y = 0.8;
    public static final float HEAD_MULT = 1.25F;
    public static final float STAGGER_HEAD_MULT = 1.6F;
    /** Forequarters and haunches, so a player at the legs always has something to hit. */
    public static final float LIMB_SIZE = 5.0F;
    public static final double FORE_FORWARD = 4.5;
    public static final double HIND_BACK = 5.5;
    public static final float LIMB_MULT = 1.0F;

    public static final int TURN_SPEED = 12;
    public static final double PREFERRED_RANGE = 10.0;

    /** Chains: three anchors on the crater floor, at this radius round its home, 120 degrees apart. */
    public static final double ANCHOR_RADIUS = 24.0;
    public static final double ANCHOR_HEIGHT = 2.5;
    /** How far from home it can reach while chained: all three chains, then the two left after one snaps. */
    public static final double TETHER_PHASE_ONE = 10.0;
    public static final double TETHER_PHASE_TWO = 30.0;

    public static final float PHASE_TWO_HEALTH_RATIO = 0.66F;
    public static final float PHASE_THREE_HEALTH_RATIO = 0.33F;
    /** The strain until a chain snaps (2.5 s), and the sky howl (3.5 s); invulnerable through both. */
    public static final int STRAIN_TICKS = 50;
    public static final int HOWL_TICKS = 70;
    public static final int PHASE_WINDUP_REDUCTION = 2;

    /** Chain charge and leap: horizontal speed held through the strike (blocks/tick). */
    public static final double CHARGE_SPEED = 1.35;
    public static final double LEAP_SPEED = 1.05;
    public static final double LEAP_LIFT = 0.75;

    /** Phase 3 pack: Wargs summoned by the howl, topped up every interval while it lives. */
    public static final int PACK_SIZE = 4;
    public static final int PACK_REFILL_TICKS = 600;
    public static final double PACK_SPAWN_RADIUS = 18.0;

    public static final double FRONT_HALF_ANGLE = 80.0;
    public static final double BEHIND_MIN_ANGLE = 115.0;

    /** Open arena radius (§26e world bosses 80–150). */
    public static final double ARENA_RADIUS = 90.0;
}
