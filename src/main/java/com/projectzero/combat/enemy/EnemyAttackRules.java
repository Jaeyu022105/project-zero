package com.projectzero.combat.enemy;

/**
 * Shared balance and validation constants for the enemy attack framework
 * (DESIGN-DOCUMENT.md §10, game-feel §1).
 */
public final class EnemyAttackRules {
    private EnemyAttackRules() {}

    /** Minimum signal + strike reaction window for any enemy attack (~350ms at 20 TPS). */
    public static final int MIN_SIGNAL_PLUS_STRIKE_TICKS = 7;

    /** Minimum end-pose hold so players can confirm the strike ended. */
    public static final int MIN_END_POSE_TICKS = 4;

    /** Minimum ticks for a strike phase. */
    public static final int MIN_STRIKE_TICKS = 1;

    /** Never pick the exact same attack more than this many times in a row (no 3-in-a-row). */
    public static final int MAX_CONSECUTIVE_SAME_ATTACK = 2;

    /** Brief idle beat after an attack finishes before picking the next one. */
    public static final int POST_ATTACK_IDLE_TICKS = 6;

    /** Default preferred strafe/circle distance when idle between attacks. */
    public static final double DEFAULT_STRAFE_DISTANCE = 3.5;

    /** Vertical margin added to attacker/target hitboxes for melee hit checks. */
    public static final double HITBOX_VERTICAL_MARGIN = 1.1;

    /** Search radius for {@code /pz enemy debug} and {@code /pz enemy attack <id>}. */
    public static final double DEBUG_SEARCH_RADIUS = 32.0;

    /** Maximum yaw turn per tick during the opening wind-up pose (degrees). */
    public static final float WINDUP_TURN_RATE_DEG = 18.0F;
}
