package com.projectzero.mobs.scavenger;

/**
 * Balance numbers for the Rift Scavenger gate monster (DESIGN-DOCUMENT.md §10).
 */
public final class ScavengerRules {
    private ScavengerRules() {}

    /** Base max health before rank scaling (lean, quick skirmisher). */
    public static final double BASE_HEALTH = 18.0;

    /** Base melee attack damage before rank scaling. */
    public static final double BASE_ATTACK_DAMAGE = 4.0;

    /** Fast prowling movement speed. */
    public static final double MOVEMENT_SPEED = 0.34;

    /** Aggro follow range. */
    public static final double FOLLOW_RANGE = 28.0;

    /** Hitbox dimensions (lean, hunched predator). */
    public static final float HITBOX_WIDTH = 0.65F;
    public static final float HITBOX_HEIGHT = 1.45F;

    /** Placeholder model scale. */
    public static final float RENDER_SCALE = 0.88F;

    /** At most this many scavengers near the same target may attack concurrently; the rest circle. */
    public static final int MAX_CONCURRENT_ATTACKERS = 2;

    /** Radius around the target checked for concurrent attacking scavengers. */
    public static final double PACK_CHECK_RADIUS = 16.0;

    /** Preferred circling distance while idle or waiting its turn in a pack. */
    public static final double CIRCLE_DISTANCE = 4.2;

    /** Ticks to back off after whiffing a pounce. */
    public static final int WHIFF_BACKOFF_TICKS = 16;

    /** Back-off velocity impulse applied after a whiffed pounce. */
    public static final double WHIFF_BACKOFF_IMPULSE = 0.42;
}
