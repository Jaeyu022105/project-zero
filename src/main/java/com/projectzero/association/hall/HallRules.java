package com.projectzero.association.hall;

import com.projectzero.association.HunterRank;

/** Every number behind the services of the bigger Association halls (DESIGN-DOCUMENT.md §16c). */
public final class HallRules {
    private HallRules() {}

    // ---- material exchange: what a bigger hall pays over the appraiser downstairs ----
    /** Hall tier 2, 3, 4. */
    private static final double[] EXCHANGE_BONUS = {1.10, 1.15, 1.20};
    /** Materials the hall wants today pay this much more on top. */
    public static final double DEMAND_BONUS = 1.35;
    public static final int DEMAND_COUNT = 4;
    /** Boss trophies are never "in demand": they are already dear. */
    public static final int DEMAND_MAX_VALUE = 90;

    public static double exchangeBonus(int hallTier) {
        return EXCHANGE_BONUS[Math.max(2, Math.min(4, hallTier)) - 2];
    }

    // ---- butchery ----
    /** A carcass is opened with twice the care a knife in a dark field allows. */
    public static final int BUTCHER_ROLL_FACTOR = 2;
    /** Chance cap per roll on the block (0.70 in the field). */
    public static final float BUTCHER_MAX_CHANCE = 0.85F;
    /** Working "for a share": the hall keeps this part of what comes off. */
    public static final float BUTCHER_SHARE = 0.30F;
    /** Working for Marks: part of the extra value, per carcass. */
    public static final double BUTCHER_FEE_PART = 0.25;
    public static final long SLING_PRICE = 60;

    // ---- training hall ----
    public static final int DRILL_STRIKES = 30;
    public static final int DRILL_STRIKE_TICKS = 20 * 30;
    public static final int DRILL_GUARDS = 6;
    public static final int DRILL_GUARD_TICKS = 20 * 45;
    /** Practice for one passed drill, by hall tier 2, 3, 4. Adept takes 2,500 and Master 15,000. */
    private static final int[] DRILL_PRACTICE = {200, 300, 400};
    public static final int DRILL_XP_PER_RANK = 40;
    /** The dummies a drill counts stand within this many blocks of the trainer. */
    public static final double DRILL_RANGE = 24.0;

    public static int drillPractice(int hallTier) {
        return DRILL_PRACTICE[Math.max(2, Math.min(4, hallTier)) - 2];
    }

    // ---- briefing room ----
    /** Gates the scouts know about, by hall tier 2, 3, 4. */
    private static final int[] BRIEFING_RANGE = {1_500, 3_000, 6_000};
    public static final int BRIEFING_GATES = 4;
    /** A mark on the map is gone once its hunter is this close. */
    public static final double MARK_REACHED = 24.0;

    public static int briefingRange(int hallTier) {
        return BRIEFING_RANGE[Math.max(2, Math.min(4, hallTier)) - 2];
    }

    // ---- the Association Master ----
    /** The Master's own contracts are for hunters of this rank and up, one a day. */
    public static final HunterRank MASTER_MIN_RANK = HunterRank.B;
    public static final int RANKING_LINES = 5;
}
