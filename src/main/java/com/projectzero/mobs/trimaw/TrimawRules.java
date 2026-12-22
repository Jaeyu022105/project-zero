package com.projectzero.mobs.trimaw;

/**
 * Balance numbers for Trimaw, Warden of the Scalding Gate, the Geyser Basin world boss
 * (DESIGN-DOCUMENT.md §22e, §17d, §26e). Base values before {@code MobScaling} at S rank.
 */
public final class TrimawRules {
    private TrimawRules() {}

    /** Shared out evenly: each head holds a third, and the boss falls with its last head. */
    public static final double BASE_HEALTH = 690.0;
    public static final double BASE_ATTACK_DAMAGE = 14.0;
    public static final double MOVEMENT_SPEED = 0.27;
    public static final double KNOCKBACK_RESISTANCE = 1.0;
    public static final double ARMOR = 12.0;
    public static final double FOLLOW_RANGE = 64.0;
    public static final float STEP_HEIGHT = 2.6F;

    /** Renderer scale over the model: ~9 blocks at the shoulder (§17d). */
    public static final float SCALE = 5.0F;
    public static final float HITBOX_WIDTH = 6.0F;
    public static final float HITBOX_HEIGHT = 9.0F;
    public static final float HEAD_SIZE = 3.4F;
    public static final float LIMB_SIZE = 5.0F;
    public static final double FORE_FORWARD = 3.0;
    public static final double HIND_BACK = 4.5;

    // ---- damage: the heads are the fight
    /** A hit on a head with the element it fears. */
    public static final float WEAK_MULT = 1.75F;
    /** A hit on a head with its own element. */
    public static final float OWN_ELEMENT_MULT = 0.3F;
    /** The crusted body passes this much of a hit on to a head while it stands. */
    public static final float BODY_MULT = 0.45F;
    public static final float STAGGER_HEAD_MULT = 1.4F;

    public static final int TURN_SPEED = 10;
    public static final double PREFERRED_RANGE = 10.0;
    public static final double FRONT_HALF_ANGLE = 75.0;
    public static final double BEHIND_MIN_ANGLE = 110.0;

    // ---- a head dies: the body reels, then rages
    public static final int HEAD_DEATH_TICKS = 60;
    public static final int ENRAGE_WINDUP_REDUCTION = 3;
    public static final double ENRAGE_SPEED_BONUS = 0.18;

    // ---- the attacks the entity runs itself
    /** Flame breath: a narrow jet that sweeps from one side to the other while the strike lasts. */
    public static final double BREATH_RANGE = 20.0;
    public static final double BREATH_SWEEP_DEGREES = 34.0;
    public static final double BREATH_HALF_WIDTH_DEGREES = 11.0;
    public static final float BREATH_DAMAGE = 0.75F;
    /** Geysers: marked under each player, erupting after the warning. */
    public static final int GEYSER_WARNING_TICKS = 28;
    public static final double GEYSER_RADIUS = 2.4;
    public static final int GEYSERS_PER_PLAYER = 3;
    public static final double GEYSER_SCATTER = 7.0;
    public static final double GEYSER_LIFT = 0.95;
    public static final float GEYSER_DAMAGE = 0.8F;
    /** Sulfur clouds spat where players stand. */
    public static final int CLOUDS = 3;
    public static final float CLOUD_RADIUS = 3.6F;
    public static final int CLOUD_TICKS = 140;
    public static final int CLOUD_WAIT_TICKS = 16;

    public static final double POUNCE_SPEED = 1.0;
    public static final double POUNCE_LIFT = 0.7;
    public static final double CHARGE_SPEED = 1.3;
    /** Poise it loses, as a share of its maximum, when a charge ends in the cavern wall. */
    public static final double WALL_CRASH_POISE = 0.6;

    public static final double ARENA_RADIUS = 48.0;
    /** Anyone higher above its heart than this is out on the surface and not in the fight. */
    public static final double ARENA_HEADROOM = 40;
    /** Its feet stay within this of its spot, short of the cavern wall and the gate. */
    public static final double ROAM_RADIUS = 36.0;
    /** How far above its floor a player still counts as in the cavern (the ground above the lair does not). */
    public static final double ARENA_HEIGHT = 34.0;
}
