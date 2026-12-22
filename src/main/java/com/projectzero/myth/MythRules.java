package com.projectzero.myth;

/** Balance and cadence values shared by Continent 1 myth encounters (§33e). */
public final class MythRules {
    private MythRules() {}

    // ---- Shared standing & wonders ----
    /** A wonder should only trust a hunter again after three full Minecraft days without an NPC kill. */
    public static final long GOOD_STANDING_NPC_KILL_COOLDOWN_TICKS = 3L * 24_000L;
    /** Hoardmaw is a rare bonus encounter, not a routine gate-room occupant. */
    public static final float HOARDMAW_GATE_CHANCE = 0.02F;
    /** Hoardmaw escapes through its own exit rift after 30 seconds. */
    public static final int HOARDMAW_ESCAPE_TICKS = 600;
    /** Base Marks bonus on killing a Hoardmaw, multiplied by gate rank tier (E=1..S=6). */
    public static final long HOARDMAW_BASE_MARKS_BONUS = 40L;
    /** Lumenhoof remains an exceptional dawn sighting. */
    public static final float LUMENHOOF_CHANCE = 0.0025F;
    /** Lumenhoof walks with a worthy player for one minute before granting its blessing. */
    public static final int LUMENHOOF_WALK_TICKS = 1200;
    /** Temporary flowers placed by Lumenhoof vanish after two real minutes (2400 ticks). */
    public static final long LUMENHOOF_FLOWER_DECAY_TICKS = 2400L;
    /** Blessing lasts one in-game day. */
    public static final int LUMEN_BLESSING_DURATION_TICKS = 24_000;
    /** Attacking a Lumenhoof curses the attacker for three in-game days. */
    public static final int LUMEN_CURSE_DURATION_TICKS = 72_000;
    /** Chance to spawn a Lorehorn per check on Sky Pillars during fog/rain for an Inner Disciple+. */
    public static final float LOREHORN_SPAWN_CHANCE = 0.015F;
    /** Lorehorn grants notes once per player per in-game week. */
    public static final long LOREHORN_VISIT_COOLDOWN_TICKS = 7L * 24_000L;
    /** Number of Hunter's Notes entries Lorehorn unlocks per visit. */
    public static final int LOREHORN_NOTES_PER_VISIT = 3;
    /** Interval in ticks for checking rare dawn Lumenhoof and foggy Lorehorn spawns. */
    public static final int WONDER_CHECK_INTERVAL_TICKS = 200;

    // ---- Spawns & town exclusion ----
    /** No wild myth beast may spawn within this horizontal distance of a town NPC or cached settlement. */
    public static final int TOWN_EXCLUSION_RADIUS = 64;

    // ---- Tarnmare (C, Aquatic) ----
    /** Tarnmare drags a would-be rider underwater for 4 seconds unless hit. */
    public static final int TARNMARE_BOLT_TICKS = 80;
    /** Search radius for deep water when Tarnmare bolts. */
    public static final int TARNMARE_DEEP_WATER_SEARCH = 16;

    // ---- Stiffwalkers (D-B, Undead) ----
    /** Sneaking and remaining still for 1 second hides a player's breath from Stiffwalkers. */
    public static final int BREATH_HOLD_TICKS = 20;
    /** Binding Talisman freezes a Stiffwalker for 10 seconds unless hit. */
    public static final int TALISMAN_FREEZE_TICKS = 200;
    /** Hop interval in ticks when moving on ground. */
    public static final int STIFFWALKER_HOP_INTERVAL = 16;

    // ---- Shrikeflock (C, Beast) ----
    /** Loud noise within 24 blocks scatters the flock. */
    public static final double SHRIKEFLOCK_SCATTER_RADIUS = 24.0;
    /** Scatter duration is 20 seconds. */
    public static final int SHRIKEFLOCK_SCATTER_TICKS = 400;
    /** Number of bronze quill arrows fired per volley. */
    public static final int SHRIKEFLOCK_VOLLEY_COUNT = 3;
    /** Delay between each quill in a staggered volley. */
    public static final int SHRIKEFLOCK_VOLLEY_SPACING = 6;
    /** Cooldown between feather volleys. */
    public static final int SHRIKEFLOCK_VOLLEY_COOLDOWN = 90;
    /** Base damage for Bronze Quill Arrows (vanilla arrow is 2.0). */
    public static final double BRONZE_QUILL_ARROW_DAMAGE = 3.0;

    // ---- Snatchwings (D-C, Beast) ----
    /** Max horizontal distance to locate/place a cliff nest on spawn. */
    public static final int SNATCHWING_NEST_SEARCH_RADIUS = 64;
    /** Nests decay after 3 in-game days, dropping every stolen item inside. */
    public static final long SNATCHWING_NEST_DECAY_TICKS = 3L * 24_000L;
    /** Cooldown after a failed or completed steal dive. */
    public static final int SNATCHWING_STEAL_COOLDOWN = 160;

    // ---- Onestilt (B, Infernal) ----
    /** Wind-up tell duration before Onestilt's fire-starting cry. */
    public static final int ONESTILT_CRY_TELL_TICKS = 40;
    /** Cone length in blocks where grass and leaves ignite. */
    public static final double ONESTILT_CRY_RANGE = 6.0;
    /** Cooldown between cries when not grounded. */
    public static final int ONESTILT_CRY_COOLDOWN = 160;
    /** Rain, water splash or Frost damage grounds Onestilt for 20 seconds. */
    public static final int ONESTILT_GROUNDED_TICKS = 400;
    /** Radius around a water bucket splash that grounds an Onestilt. */
    public static final double ONESTILT_WATER_SPLASH_RADIUS = 5.0;

    // ---- Hookwing (B, Beast, wild only) ----
    /** Height above grab position Hookwing lifts a victim before dropping them. */
    public static final double HOOKWING_LIFT_HEIGHT = 6.0;
    /** Maximum lift duration before automatic drop (prevents getting stuck under a ceiling). */
    public static final int HOOKWING_LIFT_MAX_TICKS = 70;
    /** Re-grab cooldown on the same victim (8 seconds). */
    public static final int HOOKWING_REGRAB_COOLDOWN = 160;

    // ---- Gate boss chance ----
    /** Chance an A- or S-rank Bone Ossuary gate rolls Thricemaw as its boss. */
    public static final float THRICEMAW_GATE_BOSS_CHANCE = 0.65F;

    // ---- Drop chances for MaterialRules ----
    public static final float COMMON_PART_CHANCE = 0.50F;
    public static final float RARE_PART_CHANCE = 0.40F;
    public static final float BOSS_PART_CHANCE = 0.90F;
}
