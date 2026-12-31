package com.projectzero.mobs.drake;

/**
 * Central balance, geometry, climbing, attack, and spawn tuning constants for the six new
 * wyvern, drake, and sky-serpent kinds (DESIGN-DOCUMENT.md §26d).
 *
 * <p>Does NOT touch {@code WyvernRules} or {@code YoungWyvernEntity}.
 */
public final class WyrmRules {
    private WyrmRules() {}

    // ---- Shared body-plan defaults ----
    /** New wyvern kinds default to 0.8 forward-arched wing reach (existing Ember Wyvern keeps its own walk). */
    public static final float NEW_WYVERN_WING_REACH = 0.80F;

    // ---- Spawn rarity & town safety ----
    /** Never spawn naturally within 128 blocks of a town's planned radius. */
    public static final double TOWN_EXCLUSION_MARGIN = 128.0;
    /** At most 1 wild entity of the same wyrm kind within 128 blocks of a player / spawn point. */
    public static final double SAME_KIND_CAP_RADIUS = 128.0;
    public static final int SAME_KIND_CAP = 1;

    // ---- Climbing system (§26d Task 2) ----
    public static final int CLIMB_MAX_NODES = 48;
    public static final int CLIMB_MAX_SEARCH_EXPANSIONS = 160;
    public static final int CLIMB_REPATH_TICKS = 20;
    /** Smooth normal transition rate (~7-8 ticks for a 90-degree turn, within 6-10 tick target). */
    public static final float SURFACE_NORMAL_LERP = 0.22F;
    /** Gentle adhesion acceleration along -surfaceNormal while attached to a face. */
    public static final double SURFACE_STICK_PULL = 0.08;
    public static final double CLIMB_PROBE_RADIUS = 1.6;
    /** Distance at which a ceiling-roosting cave wyvern wakes from player proximity. */
    public static final double ROOST_WAKE_PROXIMITY = 16.0;
    /** Distance at which a ceiling-roosting cave wyvern wakes from player sprinting/combat noise. */
    public static final double ROOST_WAKE_NOISE = 24.0;

    // ---- 1. Gloomhollow Wyvern (WYVERN, B, 2.2 x 1.6, HP 120, climbs) ----
    public static final float GLOOMHOLLOW_WIDTH = 2.2F;
    public static final float GLOOMHOLLOW_HEIGHT = 1.6F;
    public static final double GLOOMHOLLOW_HP = 120.0;
    public static final double GLOOMHOLLOW_ATTACK = 9.0;
    public static final double GLOOMHOLLOW_ARMOR = 5.0;
    public static final double GLOOMHOLLOW_SPEED = 0.28;
    public static final int GLOOMHOLLOW_MAX_SPAWN_Y = 20;
    public static final double GLOOMHOLLOW_SHRIEK_RANGE = 10.0;
    public static final int GLOOMHOLLOW_DARKNESS_TICKS = 60; // 3 s
    public static final int GLOOMHOLLOW_SHRIEK_COOLDOWN = 400; // 20 s
    public static final double GLOOMHOLLOW_DROP_RADIUS = 3.8;
    public static final float GLOOMHOLLOW_DROP_POISE = 28.0F;

    // ---- 2. Reedmire Wyvern (WYVERN, B, 2.6 x 1.4, HP 140, swims) ----
    public static final float REEDMIRE_WIDTH = 2.6F;
    public static final float REEDMIRE_HEIGHT = 1.4F;
    public static final double REEDMIRE_HP = 140.0;
    public static final double REEDMIRE_ATTACK = 10.0;
    public static final double REEDMIRE_ARMOR = 6.0;
    public static final double REEDMIRE_SPEED = 0.26;
    public static final double REEDMIRE_AMBUSH_RADIUS = 14.0;
    public static final int REEDMIRE_VENOM_SLOW_TICKS = 80; // 4 s

    // ---- 3. Rimecrest Wyvern (WYVERN, A, 2.8 x 1.8, HP 180, flies) ----
    public static final float RIMECREST_WIDTH = 2.8F;
    public static final float RIMECREST_HEIGHT = 1.8F;
    public static final double RIMECREST_HP = 180.0;
    public static final double RIMECREST_ATTACK = 12.0;
    public static final double RIMECREST_ARMOR = 7.0;
    public static final double RIMECREST_SPEED = 0.30;
    public static final double RIMECREST_CRUISE_ALTITUDE = 12.0;
    public static final double RIMECREST_BREATH_RANGE = 11.0;
    public static final int RIMECREST_SLOW_TICKS = 80;

    // ---- 4. Cragback Drake (DRAKE, A, 3.0 x 2.0, HP 220, climbs cliffs + short hops) ----
    public static final float CRAGBACK_WIDTH = 3.0F;
    public static final float CRAGBACK_HEIGHT = 2.0F;
    public static final double CRAGBACK_HP = 220.0;
    public static final double CRAGBACK_ATTACK = 13.5;
    public static final double CRAGBACK_ARMOR = 11.0;
    public static final double CRAGBACK_SPEED = 0.27;
    public static final double CRAGBACK_HOP_MAX_DIST = 18.0;

    // ---- 5. Cinderhorn Drake (DRAKE, A, 3.6 x 2.4, HP 300, flies) ----
    public static final float CINDERHORN_WIDTH = 3.6F;
    public static final float CINDERHORN_HEIGHT = 2.4F;
    public static final double CINDERHORN_HP = 300.0;
    public static final double CINDERHORN_ATTACK = 15.5;
    public static final double CINDERHORN_ARMOR = 12.0;
    public static final double CINDERHORN_SPEED = 0.28;
    public static final double CINDERHORN_CIRCLE_RADIUS = 22.0;
    public static final double CINDERHORN_CRUISE_ALTITUDE = 14.0;
    public static final double CINDERHORN_BREATH_RANGE = 12.0;
    public static final int CINDERHORN_BURN_SECONDS = 5;

    // ---- 6. Hailwing Drake (§32d: four-winged frost drake, steadier lift, shorter frost puffs) ----
    public static final float HAILWING_WIDTH = 3.0F;
    public static final float HAILWING_HEIGHT = 2.0F;
    public static final double HAILWING_HP = 210.0;
    public static final double HAILWING_ATTACK = 13.0;
    public static final double HAILWING_ARMOR = 8.0;
    public static final double HAILWING_SPEED = 0.31;
    public static final double HAILWING_CRUISE_ALTITUDE = 15.0;
    /** A rider's held breath: damage per pulse (4 a second) as a share of attack damage. */
    public static final float RIDER_BREATH_DAMAGE = 0.20F;
    /** Shorter puff cone than Rimecrest's 11.0-block breath. */
    public static final double HAILWING_BREATH_RANGE = 7.5;
    public static final int HAILWING_SLOW_TICKS = 70;
    /** Four wings give steadier lift per speed and slightly lower stamina per flap than Rimecrest. */
    public static final double HAILWING_FLAP_LIFT_MULT = 1.18;
    public static final double HAILWING_GLIDE_SINK_MULT = 0.80;
    public static final float HAILWING_FLAP_STAMINA_MULT = 0.78F;

    public static double flapLift(WyrmKind kind) {
        return kind == WyrmKind.HAILWING ? WyrmRiding.FLAP_LIFT * HAILWING_FLAP_LIFT_MULT : WyrmRiding.FLAP_LIFT;
    }

    public static double glideSink(WyrmKind kind) {
        return kind == WyrmKind.HAILWING ? WyrmRiding.GLIDE_SINK * HAILWING_GLIDE_SINK_MULT : WyrmRiding.GLIDE_SINK;
    }

    public static float flapStaminaDrain(WyrmKind kind) {
        return kind == WyrmKind.HAILWING ? WyrmRiding.STAMINA_DRAIN_FLAP * HAILWING_FLAP_STAMINA_MULT : WyrmRiding.STAMINA_DRAIN_FLAP;
    }

    // ---- The drakes of 2026-12-30 (DESIGN §26h) ----
    public static final float SUNCOWL_WIDTH = 2.6F;
    public static final float SUNCOWL_HEIGHT = 2.1F;
    public static final double SUNCOWL_HP = 230.0;
    public static final double SUNCOWL_ATTACK = 13.5;
    public static final double SUNCOWL_ARMOR = 8.0;
    public static final double SUNCOWL_SPEED = 0.36;
    public static final float SUNCOWL_SIZE = 1.9F;
    public static final double SUNCOWL_BREATH_RANGE = 9.0;
    public static final float BELLMANE_WIDTH = 3.2F;
    public static final float BELLMANE_HEIGHT = 2.3F;
    public static final double BELLMANE_HP = 280.0;
    public static final double BELLMANE_ATTACK = 14.5;
    public static final double BELLMANE_ARMOR = 12.0;
    public static final double BELLMANE_SPEED = 0.27;
    public static final float BELLMANE_SIZE = 1.9F;
    public static final float SKERRYFIN_WIDTH = 3.0F;
    public static final float SKERRYFIN_HEIGHT = 2.3F;
    public static final double SKERRYFIN_HP = 300.0;
    public static final double SKERRYFIN_ATTACK = 14.5;
    public static final double SKERRYFIN_ARMOR = 10.0;
    public static final double SKERRYFIN_SPEED = 0.28;
    public static final float SKERRYFIN_SIZE = 2.0F;
    public static final double SKERRYFIN_BREATH_RANGE = 11.0;
    public static final float KILNHEART_WIDTH = 3.8F;
    public static final float KILNHEART_HEIGHT = 2.4F;
    public static final double KILNHEART_HP = 380.0;
    public static final double KILNHEART_ATTACK = 17.0;
    public static final double KILNHEART_ARMOR = 14.0;
    public static final double KILNHEART_SPEED = 0.25;
    public static final float KILNHEART_SIZE = 2.1F;
    public static final double KILNHEART_BREATH_RANGE = 12.0;
    public static final int SUNCOWL_BLIND_TICKS = 40;
    public static final int BELLMANE_DAZE_TICKS = 50;
    public static final int SKERRYFIN_SOAK_TICKS = 60;
    public static final int KILNHEART_BURN_SECONDS = 6;

    // ---- Adult size (owner 2026-12-14: "the scaling might be off; cave ones can be small").
    // A multiplier on the modelled body and hitbox above, applied through the SCALE attribute, so growth
    // stages (AbstractWyrmEntity.Growth) are fractions of these. Targets: wyverns 2.5-3 tall with a 9-11
    // block wingspan (the cave wyvern stays smaller), drakes 4-5 tall with 14-18, serpent about 30 long.
    public static final float GLOOMHOLLOW_SIZE = 1.15F;   // 1.6 -> 1.8 tall, cave kind
    public static final float REEDMIRE_SIZE = 1.75F;      // 1.4 -> 2.45 tall, low and long
    public static final float RIMECREST_SIZE = 1.55F;     // 1.8 -> 2.8 tall
    public static final float CRAGBACK_SIZE = 2.0F;       // 2.0 -> 4.0 tall
    public static final float CINDERHORN_SIZE = 2.0F;     // 2.4 -> 4.8 tall
    public static final float SERPENT_SIZE = 2.0F;        // 32 tapering links -> about 50 blocks nose to tail fan
    public static final float HAILWING_SIZE = 1.75F;      // 2.0 -> 3.5 tall

    public static float adultSize(WyrmKind kind) {
        return switch (kind) {
            case GLOOMHOLLOW_WYVERN -> GLOOMHOLLOW_SIZE;
            case REEDMIRE_WYVERN -> REEDMIRE_SIZE;
            case RIMECREST_WYVERN -> RIMECREST_SIZE;
            case CRAGBACK_DRAKE -> CRAGBACK_SIZE;
            case CINDERHORN_DRAKE -> CINDERHORN_SIZE;
            case STORMTHREAD_SERPENT -> SERPENT_SIZE;
            case HAILWING -> HAILWING_SIZE;
            case SUNCOWL_DRAKE -> SUNCOWL_SIZE;
            case BELLMANE_DRAKE -> BELLMANE_SIZE;
            case SKERRYFIN_DRAKE -> SKERRYFIN_SIZE;
            case KILNHEART_DRAKE -> KILNHEART_SIZE;
        };
    }

    // ---- 6. Stormthread Serpent (SERPENT, A, head + 32 tapering links, ~25 blocks at size 1, HP 260) ----
    // Owner 2026-12-20: longer and closer to a real serpent. Short overlapping links with a serpent's profile
    // (narrow neck, thickest a fifth of the way down, long taper to a thin tail); see serpentTaper.
    public static final float SERPENT_HEAD_SIZE = 1.2F;
    public static final float SERPENT_SEGMENT_SIZE = 1.3F;     // hitbox of the thickest link, times serpentTaper
    public static final int SERPENT_SEGMENT_COUNT = 32;
    public static final double SERPENT_SEGMENT_SPACING = 1.0;  // gap at the thickest link, times serpentTaper

    /** Girth of body link {@code i} (1.0 = thickest). tools/mobs/wyrms.py serpent_taper draws the same curve. */
    public static float serpentTaper(int i) {
        float t = i / (float) Math.max(1, SERPENT_SEGMENT_COUNT - 1);
        if (t < 0.2F) {
            float u = t / 0.2F;
            return 0.6F + 0.4F * u * u * (3F - 2F * u);
        }
        float u = (t - 0.2F) / 0.8F;
        return 1.0F - 0.8F * (float) Math.pow(u, 1.25);
    }

    /** Distance from link {@code i} to the part ahead of it (the head for link 0), in blocks at size 1. */
    public static double serpentSpacing(int i) {
        float ahead = i > 0 ? serpentTaper(i - 1) : 0.9F;
        return SERPENT_SEGMENT_SPACING * (ahead + serpentTaper(i)) / 2.0;
    }
    public static final double SERPENT_HP = 260.0;
    public static final double SERPENT_ATTACK = 13.0;
    public static final double SERPENT_ARMOR = 8.0;
    public static final double SERPENT_SPEED = 0.34;
    /** Hitting the head deals 1.5x damage; hitting any body segment deals 1.0x shared damage. */
    public static final float SERPENT_HEAD_DAMAGE_MULT = 1.5F;
    public static final int SERPENT_ARC_TELL_TICKS = 10;
    public static final double SERPENT_ARC_STEP_DAMAGE = 7.0;
    public static final double SERPENT_COIL_RADIUS = 5.5;
    public static final int SERPENT_COIL_DURATION_TICKS = 90;
    public static final float SERPENT_COIL_TICK_DAMAGE = 3.5F;
    /** Damage dealt to the head while coiled breaks the coil squeeze immediately. */
    public static final float SERPENT_COIL_BREAK_HEAD_DAMAGE = 6.0F;

    // ---- Material drops (§18, §26d) ----
    public static final float DRAKE_SCALE_CHANCE = 0.65F;
    public static final float SERPENT_SCALE_CHANCE = 0.65F;
    public static final int DRAKE_SCALE_SELL_VALUE = 46;
    public static final int SERPENT_SCALE_SELL_VALUE = 52;

    // ---- Growth over time (Task 2) ----
    /** Ticks per Minecraft day. */
    public static final long DAY_TICKS = 24000L;
    /** Number of fed in-game days required to advance one growth stage. */
    public static final int DAYS_PER_GROWTH_STAGE = 2;

    // ---- Eggs, nests & trust taming (Task 3) ----
    /** Ticks of valid incubation needed to hatch a placed wyrm egg (3 in-game days). */
    public static final int EGG_HATCH_TICKS = 72000;
    /** Chance (1 in 3) for a naturally spawned wild adult to place a small 1-2 egg nest nearby. */
    public static final float NEST_SPAWN_CHANCE = 1.0F / 3.0F;
    public static final int NEST_SEARCH_RADIUS = 8;
    /** Distance from a guarded nest at which a wild adult turns hostile to intruders. */
    public static final double NEST_GUARD_RADIUS = 6.0;
    /** Maximum trust needed on a wild YOUNG or JUVENILE before head-touch taming finishes. */
    public static final int TRUST_MAX = 100;
    /** Calm unarmed approach distance for passive +1 trust/s gain. */
    public static final double TRUST_APPROACH_RANGE = 6.0;
    /** Trust gained when offering the kind's favourite food. */
    public static final int TRUST_FEED_GAIN = 15;
    /** Cooldown between favourite-food trust feeds (20 seconds). */
    public static final int TRUST_FEED_COOLDOWN_TICKS = 400;
    /** Trust lost when hitting, sprinting at, or holding a weapon near a wild young/juvenile. */
    public static final int TRUST_PENALTY = 25;

    // ---- Habits (Task 4) ----
    public static final int HABIT_COOLDOWN_MIN_TICKS = 600;   // 30 s
    public static final int HABIT_COOLDOWN_MAX_TICKS = 1800;  // 90 s

    // ---- Menace loom (DESIGN §32j): the threat display before a wild adult attacks
    /** How long the loom lasts; matches WyrmHabit.THREAT_LOOM's default (2.5 s: time to read it and back off). */
    public static final int LOOM_TICKS = 50;
    /** A loomed-at player stays "warned" this long; come back inside it and the wyrm attacks without a second loom. */
    public static final int LOOM_WARNING_MEMORY_TICKS = 600;   // 30 s
    /** Passive kinds also loom at a player who comes this close armed or sprinting (they never attack for it). */
    public static final double LOOM_RANGE = 10.0;
    /** Shortest gap between two looms from the same wyrm. */
    public static final int LOOM_COOLDOWN_TICKS = 400;          // 20 s
    public static final int PLAY_BOW_ABSENCE_TICKS = 6000;    // 5 minutes away
    public static final double STARTLE_RADIUS = 24.0;

    /** Canonical favourite food item per kind (used for trust taming and daily growth feeding). */
    public static net.minecraft.world.item.Item favouriteFood(WyrmKind kind) {
        return switch (kind) {
            case GLOOMHOLLOW_WYVERN -> net.minecraft.world.item.Items.GLOW_BERRIES;
            case REEDMIRE_WYVERN -> net.minecraft.world.item.Items.COD;
            case RIMECREST_WYVERN -> net.minecraft.world.item.Items.RABBIT;
            case CRAGBACK_DRAKE -> net.minecraft.world.item.Items.MUTTON;
            case CINDERHORN_DRAKE -> net.minecraft.world.item.Items.BEEF;
            case STORMTHREAD_SERPENT -> net.minecraft.world.item.Items.PHANTOM_MEMBRANE;
            case HAILWING -> net.minecraft.world.item.Items.COD;
            case SUNCOWL_DRAKE -> net.minecraft.world.item.Items.MELON_SLICE;
            case BELLMANE_DRAKE -> net.minecraft.world.item.Items.PUMPKIN_PIE;
            case SKERRYFIN_DRAKE -> net.minecraft.world.item.Items.SALMON;
            case KILNHEART_DRAKE -> net.minecraft.world.item.Items.MAGMA_CREAM;
        };
    }

    /** True if {@code stack} counts as {@code kind}'s favourite food. */
    public static boolean isFavouriteFood(WyrmKind kind, net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.is(favouriteFood(kind))) return true;
        if (kind == WyrmKind.REEDMIRE_WYVERN) {
            return stack.is(net.minecraft.world.item.Items.SALMON)
                    || stack.is(net.minecraft.world.item.Items.TROPICAL_FISH);
        }
        if (kind == WyrmKind.HAILWING) {
            return stack.is(net.minecraft.world.item.Items.SALMON);
        }
        if (kind == WyrmKind.SKERRYFIN_DRAKE) return stack.is(net.minecraft.world.item.Items.COD);
        if (kind == WyrmKind.KILNHEART_DRAKE) return stack.is(net.minecraft.world.item.Items.BLAZE_POWDER);
        return false;
    }
}
