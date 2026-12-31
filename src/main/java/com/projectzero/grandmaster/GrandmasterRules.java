package com.projectzero.grandmaster;

/**
 * All tunable numbers for Grandmaster Paths and the Martial Sum 6th stat (DESIGN-DOCUMENT.md §22i).
 */
public final class GrandmasterRules {
    private GrandmasterRules() {}

    public static final String PATH_HANGING_MIST = "hanging_mist";

    /** The sixth stat a path gives. */
    public static String statOf(String pathId) {
        return switch (pathId) {
            case PATH_ELVES -> "spirit_affinity";
            case PATH_DWARVES -> "anvil_heart";
            default -> "martial_sum";
        };
    }
    public static final String PATH_ELVES = "elves";
    public static final String PATH_DWARVES = "dwarves";

    public static final long TICKS_PER_DAY = 24000L;

    /** Cooldown between grandmaster steps (and after a wrong answer on Step 3). */
    public static final int STEP_COOLDOWN_DAYS = 3;
    public static final long STEP_COOLDOWN_TICKS = STEP_COOLDOWN_DAYS * TICKS_PER_DAY;

    /** Cooldown when switching from one grandmaster path to another (resets old stat to 0). */
    public static final int SWITCH_PATH_COOLDOWN_DAYS = 14;
    public static final long SWITCH_PATH_COOLDOWN_TICKS = SWITCH_PATH_COOLDOWN_DAYS * TICKS_PER_DAY;

    // ---- Step 1: The Hundred Mornings ----
    public static final int MORNINGS_REQUIRED = 7;
    public static final int MORNING_DRILL_TICKS = 160; // 8 seconds at the training yard at dawn
    public static final double TRAINING_MARKER_RADIUS = 10.0;
    public static final double DISCIPLE_NEARBY_RADIUS = 18.0;

    // ---- Step 2: The Unfallen Step (Pillar Way crossing) ----
    public static final double PILLAR_CROSS_DISTANCE = 32.0;
    public static final int PILLAR_TIME_LIMIT_TICKS = 1800; // 90 seconds
    public static final double PILLAR_GROUND_DROP_TOLERANCE = 2.5;
    public static final int MACAQUE_HARASS_INTERVAL_TICKS = 220;
    public static final int MAX_HARASS_MACAQUES = 3;

    // ---- Step 3: The Master's Question ----
    public static final int QUESTIONS_REQUIRED = 3;

    // ---- Step 4: The Duel (Sect Master, 3 bars, non-lethal yield at 15% HP) ----
    public static final int DUEL_BARS = 3;
    public static final float DUEL_YIELD_RATIO = 0.15F;
    public static final double DUEL_RING_RADIUS = 16.0;
    public static final double DUEL_MASTER_BAR_HP = 240.0;
    public static final double DUEL_MASTER_ATTACK = 14.0;
    public static final double DUEL_MASTER_ARMOR = 12.0;

    // ---- Martial Sum (6th stat, exclusive to Hanging Mist Grandmasters) ----
    public static final int STAT_START = 1;
    public static final int STAT_MAX = 100;
    public static final int XP_PER_POINT_BASE = 60;
    public static final int XP_PER_POINT_GROWTH = 25;
    public static final int DAILY_GROWTH_XP_CAP = 80;
    public static final int XP_UNARMED_OR_STAFF_HIT = 2;
    public static final int XP_PARRY = 8;
    public static final int XP_POISE_BREAK = 12;

    /** Combat bonuses per point of Martial Sum. */
    public static final double UNARMED_STAFF_DAMAGE_PER_POINT = 0.025; // +2.5% per point
    public static final double POISE_DAMAGE_PER_POINT = 0.02;          // +2.0% per point
    public static final double SECT_TECHNIQUE_STRENGTH_PER_POINT = 0.03; // +3.0% per point

    public static int xpNeededForNextPoint(int currentStat) {
        int clamped = Math.max(1, currentStat);
        return XP_PER_POINT_BASE + (clamped - 1) * XP_PER_POINT_GROWTH;
    }

    public static double unarmedStaffDamageMultiplier(int martialSum) {
        return martialSum <= 0 ? 1.0 : 1.0 + martialSum * UNARMED_STAFF_DAMAGE_PER_POINT;
    }

    public static double poiseDamageMultiplier(int martialSum) {
        return martialSum <= 0 ? 1.0 : 1.0 + martialSum * POISE_DAMAGE_PER_POINT;
    }

    public static double sectTechniqueMultiplier(int martialSum) {
        return martialSum <= 0 ? 1.0 : 1.0 + martialSum * SECT_TECHNIQUE_STRENGTH_PER_POINT;
    }
}
