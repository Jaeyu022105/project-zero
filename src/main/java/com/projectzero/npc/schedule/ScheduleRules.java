package com.projectzero.npc.schedule;

/**
 * Tuning constants for the shared clock-driven NPC schedule system (DESIGN-DOCUMENT.md §22i).
 * Minecraft day time runs 0 (06:00) to 23999 (05:59):
 * 0 = 06:00, 1000 = 07:00, 6000 = 12:00, 7000 = 13:00, 11000 = 17:00, 14500 = 20:30, 16000 = 22:00.
 */
public final class ScheduleRules {
    private ScheduleRules() {}

    // ---- Standard townsfolk & day-staff day blocks (0..23999 ticks) ----
    public static final long DAWN_START = 0L;          // 06:00
    public static final long DAWN_END = 1500L;         // 07:30 (Ysolde dawn drills)
    public static final long WORK_START = 1000L;       // 07:00
    public static final long MEAL_START = 6000L;       // 12:00
    public static final long MEAL_END = 7000L;         // 13:00
    public static final long WORK_END = 11000L;        // 17:00
    public static final long LEISURE_END = 14800L;     // ~20:48 (tavern closes for townsfolk)

    // ---- Tavernkeep shift (opens mid-morning, stays until late evening) ----
    public static final long TAVERN_OPEN = 3000L;      // 09:00
    public static final long TAVERN_CLOSE = 16500L;    // 22:30

    // ---- Association staff hours ----
    public static final long ASSOC_WORK_START = 1000L; // 07:00
    public static final long ASSOC_WORK_END = 11500L;  // 17:30
    public static final long ASSOC_LEISURE_END = 14800L;
    public static final long NIGHT_CLERK_START = 11500L; // 17:30
    public static final long NIGHT_CLERK_END = 1000L;    // 07:00 (wraps past midnight)

    // ---- Ysolde Varn rhythm ----
    /** Ysolde visits the tavern 1 evening in every 3 in-game days. */
    public static final int YSOLDE_TAVERN_DAY_MOD = 3;

    // ---- Movement & activity pacing ----
    public static final double WALK_SPEED_WORK = 0.72;
    public static final double WALK_SPEED_LEISURE = 0.68;
    public static final double WALK_SPEED_SLEEP = 0.78;
    public static final double ARRIVAL_DISTANCE_SQR = 4.5;
    public static final double WORK_STROLL_RADIUS = 3.5;
    public static final double LEISURE_STROLL_RADIUS = 3.0;
    public static final int RECHECK_INTERVAL_TICKS = 40;
    public static final int ACTIVITY_ANIM_INTERVAL_TICKS = 70;
    public static final int BED_SEARCH_RADIUS = 5;
    /** How far (blocks) an NPC looks around a shared place for its own free standing spot. */
    public static final int SPREAD_RADIUS = 5;
    /** Minimum gap (blocks) kept between NPCs sharing a place. */
    public static final double SPREAD_MIN_GAP = 0.9;

    // ---- Tavern gossip pacing ----
    public static final long GOSSIP_COOLDOWN_TICKS = 240L;
    public static final double GOSSIP_NEIGHBOR_RADIUS = 6.5;
    public static final double NEARBY_GATE_RUMOR_RADIUS = 160.0;
}
