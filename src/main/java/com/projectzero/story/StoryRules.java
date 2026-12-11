package com.projectzero.story;

import net.minecraft.world.level.GameRules;

/**
 * Tuning knobs and gamerule for the main story framework (DESIGN-DOCUMENT.md §24).
 *
 * <p>All story radii, notice pacing, and UI accent colors live here rather than inline.
 */
public final class StoryRules {
    private StoryRules() {}

    /**
     * Enables or hides the main story track (DESIGN-DOCUMENT.md §24e). When false, the story HUD
     * track is hidden and nothing in the world waits on story state.
     */
    public static final GameRules.Key<GameRules.BooleanValue> MAIN_STORY =
            GameRules.register("projectzero:mainStory", GameRules.Category.MISC,
                    GameRules.BooleanValue.create(true));

    /** Forces class initialization during mod construction so the gamerule is registered early. */
    public static void init() {
        com.projectzero.worldgen.town.TownService.registerOnTownBuilt(
                com.projectzero.story.npc.MentorEntity::spawnForTown);
    }

    // ---- Objective defaults & polling ----
    /** Default arrival radius in blocks for REACH steps when not specified in JSON. */
    public static final double DEFAULT_REACH_RADIUS = 18.0;
    /** Server tick interval for passive checks (REACH, ITEM have-check, REACH_LEVEL, HAVE_FLAG). */
    public static final int PASSIVE_CHECK_INTERVAL_TICKS = 10;
    /** Search radius (blocks) for loaded NPCs with matching storyId when showing TALK_TO map markers. */
    public static final double TALK_MARKER_SEARCH_RADIUS = 128.0;
    /** Radius (blocks) around Association staff NPCs that counts as reaching the Association building. */
    public static final double ASSOCIATION_STAFF_REACH_RADIUS = 18.0;
    /** Fallback horizontal block scan radius for hand-placed AssociationDeskBlock when no site is saved. */
    public static final int ASSOCIATION_DESK_SCAN_RADIUS = 10;
    /** Chunk search radius when locating a structure tag for REACH steps. */
    public static final int STRUCTURE_SEARCH_CHUNKS = 32;

    // ---- System voice & Weaver notice timing ----
    /** Delay (ticks) before the first System voice line of a newly activated step appears. */
    public static final int NOTICE_INITIAL_DELAY_TICKS = 10;
    /** Delay (ticks) between consecutive System voice lines so notices arrive one at a time (~4.75 s). */
    public static final int NOTICE_LINE_DELAY_TICKS = 95;
    /** Delay (ticks) before sending an act-complete notice after the final step completes. */
    public static final int ACT_COMPLETE_NOTICE_DELAY_TICKS = 20;

    // ---- System & Weaver palette (ARGB) ----
    /** Standard story notice accent (System cyan). */
    public static final int STORY_ACCENT_ARGB = 0xFF3FD0FF;
    /** Rare golden "Weaver" notice accent, border, glow, and header colors (§24c). */
    public static final int WEAVER_ACCENT_ARGB = 0xFFFFD34D;
    public static final int WEAVER_BORDER_RGB = 0xFFD34D;
    public static final int WEAVER_GLOW_RGB = 0xFFB833;
    public static final int WEAVER_LABEL_RGB = 0xFFE680;
    public static final int WEAVER_PANEL_RGB = 0x161208;
    /** Main-story diamond/marker color on HUD and maps. */
    public static final int STORY_MARKER_ARGB = 0xFFFFD34D;

    // ---- Act I quiet E-rank gate fallback & Mentor NPC tuning ----
    public static final int FIRST_GATE_SPAWN_MIN_DIST = 40;
    public static final int FIRST_GATE_SPAWN_MAX_DIST = 80;
    public static final double FIRST_GATE_EXISTING_SEARCH_DIST = 128.0;
    public static final int MENTOR_COMPLAIN_COOLDOWN_TICKS = 60;

    // ---- Act III Ysolde daily combat drill tuning (§24c) ----
    public static final int DRILL_REQUIRED_HITS = 6;
    public static final int DRILL_DURATION_TICKS = 600;
    public static final int DRILL_REWARD_XP = 120;
    public static final long DRILL_BUFF_DURATION_TICKS = 24000L;
    public static final int DRILL_BUFF_STAT_BONUS = 1;
}
