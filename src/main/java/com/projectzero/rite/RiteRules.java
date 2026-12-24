package com.projectzero.rite;

import com.projectzero.gates.GateRank;

/** Every number of the Daily Rite and the Reckoning Ground (DESIGN-DOCUMENT §24c). */
public final class RiteRules {
    private RiteRules() {}

    /** The System stops hurrying a Monarch at this level. */
    public static final int LAST_LEVEL = 50;
    public static final int DAY = 24000;
    /** A rite handed out later in the day than this does not count against anybody at the next dawn. */
    public static final int LATE = 12000;

    // ---- the three ways to finish it; any one is enough
    public static int fights(int level, int debt) { return grown(12 + level / 5, debt); }
    public static int gathers(int level, int debt) { return grown(40 + level / 2, debt); }
    public static int steps(int level, int debt) { return grown(1500 + 10 * level, debt); }
    /** Walking away from a Reckoning makes the next rites half again as large, twice at most. */
    public static final int MAX_DEBT = 2;
    private static int grown(int goal, int debt) { return goal + goal * Math.min(MAX_DEBT, debt) / 2; }

    /** Moving faster than this in a second is not walking. */
    public static final double FASTEST_SECOND = 12;

    public static final int BASE_REWARD = 2, STREAK_STEP = 3, STREAK_REWARD_MAX = 3;
    /** Stat points for a rite, {@code streak} counting this one. */
    public static int reward(int streak) { return BASE_REWARD + Math.min(STREAK_REWARD_MAX, streak / STREAK_STEP); }

    // ---- the Reckoning Ground
    public static final int WARNING_SECONDS = 30, RECKONING_SECONDS = 90, AFTER_SECONDS = 3;
    /** Every Monarch has a stretch of the desert to themselves, on a grid with this many steps a side, this far apart. */
    public static final int PLOTS = 512, PLOT_SIZE = 4096;
    /** A Tallyback left further behind than this goes under and comes up again near its prey. */
    public static final double LEFT_BEHIND = 30;
    /** When each wave comes up (seconds in), how many small ones it has and how many great ones. */
    public static final int[] WAVE_AT = {0, 30, 60}, WAVE_SMALL = {3, 4, 2}, WAVE_GREAT = {0, 0, 1};
    public static final double SPAWN_NEAR = 7, SPAWN_FAR = 14;
    public static final int CLEARED_REWARD = 1;
    public static final double GREAT_SCALE = 1.5, GREAT_HEALTH = 1.4, GREAT_ATTACK = 0.25;

    public static final double TALLYBACK_HEALTH = 30, TALLYBACK_ATTACK = 4.8, TALLYBACK_SPEED = 0.3, TALLYBACK_ARMOR = 5;
    /** The dive: how far below its prey it looks for a floor, and how wide the ground breaks. */
    public static final int DIVE_FLOOR = 5;

    public static GateRank rankFor(int level) {
        return level <= GateRank.E.maxLevel() ? GateRank.E : level <= GateRank.D.maxLevel() ? GateRank.D : GateRank.C;
    }
}
