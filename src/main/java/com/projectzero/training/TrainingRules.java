package com.projectzero.training;

/**
 * Numbers for the training yard, the game's tutorial (owner idea 2026-12-20): straw dummies to test weapons on,
 * sparring posts that swing back so a new hunter can learn to guard, parry and roll, and the Yard Master who
 * hands out the beginner kit and walks the player through each lesson.
 */
public final class TrainingRules {
    private TrainingRules() {}

    /** Effectively unkillable: every hit is undone at once, this only keeps one huge hit from killing it. */
    public static final double DUMMY_HEALTH = 1000.0;
    /** Rolling window the dummy reports damage over, so a player can compare weapons. */
    public static final int DAMAGE_WINDOW_TICKS = 100;

    // ---- sparring post swing (read by the model too): a slow, readable cycle for beginners ----
    /** Draw-back tell. A beginner needs time to see it; most monsters give less. */
    public static final int SWING_WINDUP_TICKS = 14;
    /** The sweep through the front. The hit lands on its middle tick. */
    public static final int SWING_STRIKE_TICKS = 5;
    public static final int SWING_HIT_TICK = 2;
    public static final int SWING_RECOVER_TICKS = 16;
    /** Quiet beat between swings while someone stands in front. */
    public static final int SWING_REST_TICKS = 24;
    /** A player this close, in front, wakes the post up. */
    public static final double SPAR_WAKE_RANGE = 5.0;
    /** The club reaches about this far from the post. */
    public static final double SPAR_REACH = 3.2;
    /** Half-angle of the sweep in front of the post. */
    public static final double SPAR_ARC_DEGREES = 80.0;
    /** Two hearts: it should sting, never kill (players at 3 HP or less are never hit). */
    public static final float SPAR_DAMAGE = 4.0F;
    public static final float SPAR_SPARE_HEALTH = 3.0F;

    // ---- lessons ----
    /** Hits on a straw dummy to pass the first lesson. */
    public static final int STRIKE_HITS = 3;
    /** The Yard Master stays within this many blocks of his post. */
    public static final double MASTER_LEASH = 7.0;

    // ---- the yard ----
    /** Yard half-size: a square 13 blocks across, fence included. */
    public static final int YARD_HALF = 6;
    /** Search ring around the starter sheds for open, gentle ground. */
    public static final int YARD_SEARCH_MIN = 10;
    public static final int YARD_SEARCH_MAX = 56;
    /** Most the ground may rise or fall across the footprint before the spot is rejected. */
    public static final int YARD_MAX_RELIEF = 4;
    /** Second try for hill towns: steeper ground, graded four blocks out. */
    public static final int YARD_MAX_RELIEF_STEEP = 9;
}
