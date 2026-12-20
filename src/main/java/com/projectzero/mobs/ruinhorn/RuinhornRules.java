package com.projectzero.mobs.ruinhorn;

/**
 * Balance numbers for Ruinhorn, the Gatebreaker, the A/S gate boss (DESIGN-DOCUMENT.md §10, §17d).
 * Base values before {@code MobScaling} rank scaling and the gate-boss health multiplier.
 */
public final class RuinhornRules {
    private RuinhornRules() {}

    public static final double BASE_HEALTH = 220.0;
    public static final double BASE_ATTACK_DAMAGE = 11.0;
    public static final double MOVEMENT_SPEED = 0.27;
    public static final double KNOCKBACK_RESISTANCE = 1.0;
    public static final double ARMOR = 10.0;
    public static final double FOLLOW_RANGE = 48.0;
    public static final float STEP_HEIGHT = 1.6F;

    /** Renderer scale over the model (a ~6.6-block shoulder hump, horn crown to ~8; §17d A–S band 6–9). */
    public static final float SCALE = 3.4F;
    /** Main hitbox: the barrel and shoulders. The head and tail club get their own parts. */
    public static final float HITBOX_WIDTH = 4.4F;
    public static final float HITBOX_HEIGHT = 6.4F;

    /** Head part: forward of the centre, at brow height. Hits here are the weak point. */
    public static final float HEAD_SIZE = 3.0F;
    public static final double HEAD_FORWARD = 4.6;
    public static final double HEAD_Y = 2.8;
    public static final double STAGGER_HEAD_FORWARD = 5.2;
    public static final double STAGGER_HEAD_Y = 0.6;
    public static final float HEAD_MULT = 1.2F;
    /** While staggered the head lies on the ground: the punish window pays more. */
    public static final float STAGGER_HEAD_MULT = 1.5F;

    /** Tail club part behind it; the stone club shrugs off part of a blow. */
    public static final float TAIL_SIZE = 2.0F;
    public static final double TAIL_BACK = 5.0;
    public static final double TAIL_Y = 1.2;
    public static final float TAIL_MULT = 0.8F;

    public static final int TURN_SPEED = 14;
    public static final double PREFERRED_RANGE = 6.5;

    public static final float PHASE_TWO_HEALTH_RATIO = 0.50F;
    /** Rear-up roar between phases, invulnerable (2.5 s). */
    public static final int TRANSITION_TICKS = 50;
    /** Phase 2 shortens phase-1 wind-ups by this much; S rank shortens every wind-up by one more. */
    public static final int PHASE_TWO_WINDUP_REDUCTION = 2;
    public static final int S_RANK_WINDUP_REDUCTION = 1;

    /** Attacks that need the target in front, or behind (degrees from its facing). */
    public static final double FRONT_HALF_ANGLE = 100.0;
    public static final double BEHIND_MIN_ANGLE = 110.0;

    /** Rift breath leaves a short weakness. */
    public static final int BREATH_WEAKNESS_TICKS = 80;

    public static final double BOSS_BAR_RADIUS = 64.0;
}
