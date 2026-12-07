package com.projectzero.sect;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;

/**
 * All balance, schedule, trial, affinity, and technique tuning numbers for the
 * Hanging Mist Sect (DESIGN-DOCUMENT.md §22c, §21b).
 */
public final class SectRules {
    private SectRules() {}

    // ---- Posts & daily schedule (ticks in 0..23999 Minecraft day; 0 = 06:00) ----
    /** How far from its own post a member looks for the quarters, hall, yard and meditation markers. */
    public static final double PLACE_SEARCH_RADIUS = 64.0;
    /** Dawn training hours (6:00–9:00). */
    public static final long SCHEDULE_DAWN_END = 3000L;
    /** Midday meal in the hall (12:00–13:00). */
    public static final long SCHEDULE_MEAL_START = 6000L;
    public static final long SCHEDULE_MEAL_END = 7000L;
    /** Day chores end (17:00). */
    public static final long SCHEDULE_DAY_END = 11000L;
    /** Dusk meditation ends (19:30); sleep runs 13500..24000. */
    public static final long SCHEDULE_DUSK_END = 13500L;
    /** Stroll radius once a member has reached the place for its activity. */
    public static final double WANDER_TRAINING = 5.0;
    public static final double WANDER_CHORES = 7.0;
    public static final double WANDER_MEAL = 4.0;
    /** Close enough to count as arrived. */
    public static final double ARRIVE_DISTANCE = 2.0;
    /** A member still on the road after this long, with no player within {@link #UNSEEN_DISTANCE}, steps there. */
    public static final int STUCK_TELEPORT_TICKS = 600;
    public static final double UNSEEN_DISTANCE = 32.0;
    /** Beds within this distance of a quarters marker are used for sleeping. */
    public static final int BED_SEARCH = 4;

    // ---- Pills (60 seconds = 1200 ticks) ----
    public static final int PILL_DURATION_TICKS = 1200;
    /** Extra mana regenerated per second while Clear Breath pill is active. */
    public static final double CLEAR_BREATH_MANA_PER_SEC = 4.0;
    /** Transient knockback resistance added while Steady Root pill is active. */
    public static final double STEADY_ROOT_KB_RESIST = 0.75;
    public static final ResourceLocation STEADY_ROOT_MOD_ID = ProjectZero.id("steady_root_pill_kb");

    // ---- Standing & NPC affinity (§21b) ----
    /** Standing required alongside each rank's trial. */
    public static final int STANDING_OUTER = 0;
    public static final int STANDING_INNER = 50;
    public static final int STANDING_CORE = 120;
    public static final int STANDING_CHOSEN = 250;

    public static final int STANDING_TRIAL_REWARD = 35;
    public static final int STANDING_CHORE_REWARD = 15;
    public static final int STANDING_LESSON_REWARD = 12;
    public static final int STANDING_ATTACK_PENALTY = 15;
    /** Cold-shoulder duration (1 in-game day = 24000 ticks) after repeated attacks on sect members. */
    public static final long COLD_SHOULDER_TICKS = 24000L;
    /** Number of warnings before cold-shoulder triggers (1st hit warns, 2nd hit triggers cold shoulder). */
    public static final int WARNINGS_BEFORE_COLD_SHOULDER = 1;

    // ---- Chores ----
    public static final int CHORE_STONE_COUNT = 16;
    public static final int CHORE_FOOD_COUNT = 8;

    // ---- Trials ----
    /** Retry cooldown after failing a trial (30 seconds = 600 ticks). */
    public static final int TRIAL_FAIL_COOLDOWN_TICKS = 600;
    /** Senior Disciple spar arena radius around training post. */
    public static final double SPAR_RING_RADIUS = 8.0;
    /** Senior Disciple yields at <= 15% HP (nobody dies). */
    public static final float SPAR_SENIOR_YIELD_RATIO = 0.15F;
    /** Player must stay above 30% HP to pass the spar cleanly. */
    public static final float SPAR_PLAYER_PASS_MIN_HP_RATIO = 0.30F;
    /** Senior Disciple base stats before C-rank MobScaling (disciplined Souls-like duel). */
    public static final double SENIOR_BASE_HEALTH = 42.0;
    public static final double SENIOR_BASE_ATTACK = 5.5;
    public static final double SENIOR_BASE_ARMOR = 4.0;

    /** Stillness trial: Mist Wraith spawn cadence (60-110s -> 1200..2200 ticks) and max damage allowed (50% HP). */
    public static final int STILLNESS_WRAITH_MIN_TICKS = 1200;
    public static final int STILLNESS_WRAITH_MAX_TICKS = 2200;
    public static final float STILLNESS_MAX_DAMAGE_FRACTION = 0.50F;
    /** Mist Wraith base stats before C-rank scaling (Spirit kind, slow parryable claws + slowing wail). */
    public static final double WRAITH_BASE_HEALTH = 26.0;
    public static final double WRAITH_BASE_ATTACK = 5.0;
    public static final double WRAITH_MOVEMENT_SPEED = 0.24;
    public static final int WRAITH_WAIL_SLOW_TICKS = 80;

    /** Elder's Lesson repeatable trial: number of technique uses required. */
    public static final int ELDER_LESSON_REQUIRED_USES = 5;

    // ---- Technique learning costs (standing + Marks) ----
    public static final int LEARN_OUTER_STANDING = 10;
    public static final long LEARN_OUTER_MARKS = 80L;
    public static final int LEARN_INNER_STANDING = 60;
    public static final long LEARN_INNER_MARKS = 200L;
    public static final int LEARN_CORE_STANDING = 140;
    public static final long LEARN_CORE_MARKS = 400L;

    // ---- Technique combat tuning ----
    /** Cloud Step upward velocity impulse (crisp mid-air second jump). */
    public static final double CLOUD_STEP_VERTICAL = 0.56;
    public static final double CLOUD_STEP_FORWARD = 0.22;
    /** Falling Leaf terminal descent speed (blocks/tick) while sneaking in mid-air. */
    public static final double FALLING_LEAF_MAX_FALL = -0.14;
    /** Still Water Breath: 4x base mana regen for up to 8 seconds (160 ticks). */
    public static final int STILL_WATER_MAX_TICKS = 160;
    public static final double STILL_WATER_REGEN_MULT = 4.0;
    /** Iron Palm: short wind-up punch that deals heavy poise (staggers a goblin outright, chunks a Sentinel). */
    public static final double IRON_PALM_REACH = 3.2;
    public static final float IRON_PALM_DAMAGE = 6.0F;
    public static final double IRON_PALM_POISE_DAMAGE = 36.0;
    /** Rooted Stance: 5 seconds (100 ticks), no knockback, double poise, walk-speed cap. */
    public static final int ROOTED_STANCE_TICKS = 100;
    public static final ResourceLocation ROOTED_KB_MOD_ID = ProjectZero.id("rooted_stance_kb");
    public static final ResourceLocation ROOTED_SPD_MOD_ID = ProjectZero.id("rooted_stance_spd");
    /** Ninefold Staff: 3-hit polearm combo window (ticks) and 3rd-hit lengthened sweep bonus (+2 blocks). */
    public static final int NINEFOLD_COMBO_WINDOW_TICKS = 50;
    public static final double NINEFOLD_BASE_REACH = 3.8;
    public static final double NINEFOLD_FINISHER_REACH = 5.8;
    public static final double NINEFOLD_FINISHER_ARC_COS = -0.25; // wide ~210° sweep on finisher
}
