package com.projectzero.sea;

/**
 * All tuning constants for sea depth zones, swimming mobs, leviathans, and air items
 * (DESIGN-DOCUMENT.md §33a, §33b).
 */
public final class SeaRules {
    private SeaRules() {}

    // ---- Sea zone depth thresholds (§33a) ----
    /** Distance from continent centre (world spawn until continents exist) past which deep ocean becomes Outer Deep. */
    public static final double OUTER_DEEP_RADIUS = 9000.0;
    public static final int SHALLOWS_MAX_DEPTH = 12;
    public static final int KELP_MAX_DEPTH = 24;
    public static final int BLUE_FLOOR_DEPTH = 24;
    public static final int DROP_DEPTH = 36;
    /** Hard cap on upward/downward water column scans. */
    public static final int MAX_DEPTH_SCAN = 64;
    /** Chunk-section cache TTL in game ticks and max entries. */
    public static final long ZONE_CACHE_TTL_TICKS = 40L;
    public static final int ZONE_CACHE_MAX_ENTRIES = 4096;

    // ---- Client underwater fog distance multipliers indexed by SeaZone ordinal (§33a) ----
    // NONE, SUNLIT_SHALLOWS, KELP_REACHES, THE_BLUE, THE_DROP, FROZEN_REACHES, OUTER_DEEP
    public static final float[] FOG_SCALE = {
            1.0F,   // NONE
            1.0F,   // SUNLIT_SHALLOWS
            0.85F,  // KELP_REACHES
            0.60F,  // THE_BLUE
            0.35F,  // THE_DROP
            0.70F,  // FROZEN_REACHES
            0.35F   // OUTER_DEEP
    };

    public static float fogScale(SeaZone zone) {
        int i = zone.ordinal();
        return i >= 0 && i < FOG_SCALE.length ? FOG_SCALE[i] : 1.0F;
    }

    // ---- Breath & air items (§33a Task 3) ----
    /** Extra air loss tick period in Frozen Reaches when no air hole is within 2 blocks above head (1.5x total drain). */
    public static final int FROZEN_AIR_HOLE_CHECK = 2;
    public static final int FROZEN_EXTRA_DRAIN_PERIOD = 2;
    /** Tideglass Helm refunds air on 2 of every 3 underwater ticks: 3x duration (~45 s vs vanilla 15 s = +30 s air). */
    public static final int TIDEGLASS_AIR_REFUND_MOD = 3;
    public static final int TIDEGLASS_DURABILITY = 275;
    /** Gillroot Draught grants 3 minutes (3600 ticks) of Water Breathing. */
    public static final int GILLROOT_DURATION_TICKS = 3600;
    public static final int GILLROOT_PRICE = 40;
    public static final int GILLROOT_STOCK_PER_DAY = 4;

    // ---- Leviathan roaming & sound calls (§33a, §33b) ----
    /** Volume multiplier so vanilla positional attenuation carries calls to ~128 blocks. */
    public static final float LEVIATHAN_CALL_VOLUME = 8.0F;
    public static final int LEVIATHAN_REGION_CHUNKS = 64;
    /** 3 in-game days before a slain leviathan is replaced in its ocean region. */
    public static final long LEVIATHAN_RESPAWN_TICKS = 72000L;
    /** A leviathan refreshes its region claim this often while it ticks. */
    public static final int LEVIATHAN_CLAIM_REFRESH_TICKS = 600;
    /** A claim not refreshed for 7 in-game days is treated as gone (its leviathan was removed some other way). */
    public static final long LEVIATHAN_CLAIM_STALE_TICKS = 168000L;
    public static final int HOLLOWCRY_ROAM_CALL_TICKS = 320;
    public static final int HOLLOWCRY_HUNT_CALL_TICKS = 140;
    public static final int MOORBACK_ROAM_CALL_TICKS = 600;

    // ---- Puffbell (peaceful air-bubble jelly) ----
    public static final double PUFFBELL_HP = 12.0;
    public static final double PUFFBELL_SPEED = 0.08;
    public static final int PUFFBELL_AIR_RESTORE = 180; // +6 bubbles (30 air per bubble)
    public static final int PUFFBELL_REFILL_TICKS = 1200; // 60 s
    public static final double PUFFBELL_TOUCH_RADIUS = 1.45;

    // ---- Lanternray (peaceful glowing guide ray) ----
    public static final double LANTERNRAY_HP = 22.0;
    public static final double LANTERNRAY_SPEED = 0.14;
    public static final float LANTERNRAY_GUIDE_CHANCE = 0.25F;
    public static final int LANTERNRAY_FOLLOW_MIN_TICKS = 600;  // 30 s
    public static final int LANTERNRAY_FOLLOW_MAX_TICKS = 1200; // 60 s
    public static final int LANTERNRAY_GUIDE_SCAN_RADIUS = 48;

    // ---- Silt Snapper (Rank D sand ambusher) ----
    public static final double SNAPPER_HP = 38.0;
    public static final double SNAPPER_ATTACK = 6.5;
    public static final double SNAPPER_ARMOR = 3.0;
    public static final double SNAPPER_SPEED = 0.20;
    public static final double SNAPPER_AMBUSH_HEIGHT = 4.5;
    public static final int SNAPPER_STUCK_TICKS = 30; // 1.5 s miss punish window

    // ---- Kelpwarden (Rank C kelp patroller & hoarder) ----
    public static final double KELPWARDEN_HP = 72.0;
    public static final double KELPWARDEN_ATTACK = 8.5;
    public static final double KELPWARDEN_ARMOR = 5.0;
    public static final double KELPWARDEN_SPEED = 0.24;
    public static final int KELPWARDEN_GRAB_TICKS = 40;
    public static final double KELPWARDEN_DRAG_BLOCKS = 6.0;
    public static final double KELPWARDEN_HOARD_RADIUS = 8.0;
    public static final int KELPWARDEN_MAX_HOARD = 27;

    // ---- Platehead (Rank C armored ram) ----
    public static final double PLATEHEAD_HP = 95.0;
    public static final double PLATEHEAD_ATTACK = 10.0;
    public static final double PLATEHEAD_ARMOR = 8.0;
    public static final double PLATEHEAD_SPEED = 0.20;
    public static final double PLATEHEAD_RAM_MIN_DIST = 10.0;
    /** Frontal non-Blunt hits glance off the overlapping bone helmet. */
    public static final float PLATEHEAD_FRONT_MULT = 0.20F;
    public static final float PLATEHEAD_FRONT_ARC_DEG = 65.0F;
    public static final int PLATEHEAD_TURN_DEG = 12;

    // ---- Lampsnuffer (Rank B light killer) ----
    public static final double LAMPSNUFFER_HP = 135.0;
    public static final double LAMPSNUFFER_ATTACK = 11.0;
    public static final double LAMPSNUFFER_ARMOR = 7.0;
    public static final double LAMPSNUFFER_SPEED = 0.22;
    public static final int LAMPSNUFFER_WINDUP_TICKS = 40;
    public static final double LAMPSNUFFER_PULSE_RADIUS = 10.0;
    public static final int LAMPSNUFFER_SNUFF_TICKS = 120; // 6 s
    public static final double LAMPSNUFFER_MANA_DRAIN = 15.0;
    public static final int LAMPSNUFFER_CANCEL_STAGGER_TICKS = 50;

    // ---- Hollowcry (Rank A roaming ambush leviathan, 28 long x 3 thick) ----
    public static final float HOLLOWCRY_HEAD_SIZE = 3.0F;
    public static final float HOLLOWCRY_SEGMENT_SIZE = 2.8F;
    public static final int HOLLOWCRY_BODY_LINKS = 4;
    public static final double HOLLOWCRY_SEGMENT_SPACING = 4.2;
    public static final double HOLLOWCRY_HP = 340.0;
    public static final double HOLLOWCRY_ATTACK = 16.0;
    public static final double HOLLOWCRY_ARMOR = 10.0;
    public static final double HOLLOWCRY_SPEED = 0.30;
    public static final float HOLLOWCRY_THROAT_MULT = 1.75F;
    public static final int HOLLOWCRY_GRAB_TICKS = 60; // 3 s shake
    public static final double HOLLOWCRY_GRAB_DRAG_DOWN = 8.0 / 60.0; // 8 blocks down over 3 s
    public static final double HOLLOWCRY_RELEASE_POISE = 25.0;
    public static final float HOLLOWCRY_GRAB_DOT = 4.5F;
    public static final int HOLLOWCRY_GRAB_DOT_INTERVAL = 15;
    public static final int HOLLOWCRY_REGRAB_COOLDOWN = 120;

    // ---- Moorback (peaceful reef-backed giant whale, 40 long x 9 high) ----
    public static final float MOORBACK_WIDTH = 14.0F;
    public static final float MOORBACK_HEIGHT = 9.0F;
    public static final double MOORBACK_HP = 500.0;
    public static final double MOORBACK_SPEED = 0.06;
    public static final double MOORBACK_DECK_HALF_WIDTH = 9.0;
    public static final double MOORBACK_DECK_HALF_LENGTH = 15.0;
    public static final double MOORBACK_DECK_HEIGHT = 9.0;
    public static final int MOORBACK_SURFACE_INTERVAL_MIN = 3600; // 3 min
    public static final int MOORBACK_SURFACE_INTERVAL_MAX = 6000; // 5 min
    public static final int MOORBACK_SURFACE_HOLD_TICKS = 1800;   // 90 s
    public static final int MOORBACK_DIVE_TICKS = 6000;           // 5 min dive when hurt
    public static final long MOORBACK_CACHE_REFILL_TICKS = 168000L; // 1 in-game week (7 days)
    public static final long MOORBACK_BARNACLE_COOLDOWN_TICKS = 6000L; // 5 min per player

    // ---- Monster part sell values (§18) ----
    public static final int SELL_PUFFBELL_JELLY = 12;
    public static final int SELL_LANTERNRAY_WING = 18;
    public static final int SELL_SNAPPER_JAW = 22;
    public static final int SELL_KELPWARDEN_HIDE = 34;
    public static final int SELL_PLATEHEAD_HELM = 40;
    public static final int SELL_SNUFFER_EYE = 64;
    public static final int SELL_SNUFFER_SHELL = 52;
    public static final int SELL_HOLLOWCRY_PLATE = 110;
    public static final int SELL_HOLLOWCRY_HOOK = 135;
    public static final int SELL_HOLLOWCRY_FRILL = 95;
    public static final int SELL_BARNACLE_SHELL = 28;
}
