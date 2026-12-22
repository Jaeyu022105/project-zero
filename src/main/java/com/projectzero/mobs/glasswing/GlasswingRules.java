package com.projectzero.mobs.glasswing;

/**
 * Balance numbers for Glasswing, the Crystal Dragon, the Crystal Tundra world boss
 * (DESIGN-DOCUMENT.md §22e, §17d, §26e). Base values before {@code MobScaling} at S rank.
 */
public final class GlasswingRules {
    private GlasswingRules() {}

    public static final double BASE_HEALTH = 700.0;
    public static final double BASE_ATTACK_DAMAGE = 15.0;
    public static final double MOVEMENT_SPEED = 0.26;
    public static final double KNOCKBACK_RESISTANCE = 1.0;
    public static final double ARMOR = 12.0;
    public static final double FOLLOW_RANGE = 64.0;
    public static final float STEP_HEIGHT = 2.1F;

    /** Renderer scale over the model: about 13 blocks to the crest, 39 from wingtip to wingtip (§17d). */
    public static final float SCALE = 4.0F;
    public static final float HITBOX_WIDTH = 4.6F;
    public static final float HITBOX_HEIGHT = 7.0F;

    // ---- the wings: crystal, so they break
    /** Damage a wing takes before it shatters, as a share of the boss's full health. */
    public static final float WING_SHARE = 0.11F;
    /** Blunt weapons do this much to a wing's crystal. */
    public static final float BLUNT_WING_MULT = 1.8F;
    /** The rest of a blow to a wing that reaches the dragon. */
    public static final float WING_MULT = 0.7F;
    public static final float HEAD_MULT = 1.25F;
    /** The head while it lies on the ground, dazed. */
    public static final float DOWN_HEAD_MULT = 1.6F;
    public static final int BREAK_STAGGER_TICKS = 90;
    /** Broken out of the air, it lies there longer. */
    public static final int FALL_STAGGER_TICKS = 130;
    public static final int WING_REGROW_TICKS = 700;

    public static final float PHASE_TWO = 0.66F;
    public static final float PHASE_THREE = 0.33F;
    public static final int TRANSITION_TICKS = 60;
    public static final int DEATH_TICKS = 110;

    public static final double PREFERRED_RANGE = 11.0;
    public static final int TURN_SPEED = 9;
    public static final double FRONT_HALF_ANGLE = 70.0;
    public static final double BEHIND_MIN_ANGLE = 115.0;

    // ---- shard breath: a jet that sweeps from one side to the other; crystal pillars stop it
    public static final double BREATH_RANGE = 26.0;
    public static final double BREATH_SWEEP_DEGREES = 38.0;
    public static final double BREATH_HALF_WIDTH_DEGREES = 10.0;

    // ---- in the air
    public static final double HOVER_HEIGHT = 15.0;
    public static final double DIVE_HEIGHT = 19.0;
    public static final double DIVE_SPEED = 2.4;
    public static final double DIVE_RADIUS = 8.5;
    public static final int RAIN_INTERVAL = 7;
    public static final int RAIN_SHARDS = 3;
    public static final int RAIN_FALL_TICKS = 24;
    public static final double RAIN_RADIUS = 2.4;
    public static final double STRAFE_HEIGHT = 9.0;
    public static final double STRAFE_REACH = 27.0;
    public static final double STRAFE_WIDTH = 3.4;
    /** White Glare: hits everyone it can see. */
    public static final double GLARE_HEIGHT = 11.0;

    public static final double ARENA_RADIUS = 50.0;
    /** Anyone higher above its heart than this is out on the surface and not in the fight. */
    public static final double ARENA_HEADROOM = 30.0;
    /** Its feet stay within this of its spot, short of the vault's wall. */
    public static final double ROAM_RADIUS = 33.0;
}
