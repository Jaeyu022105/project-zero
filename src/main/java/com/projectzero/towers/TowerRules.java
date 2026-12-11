package com.projectzero.towers;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;

/**
 * All tunable constants for floor towers, floor bosses, and Briarhold (DESIGN-DOCUMENT.md §21c).
 */
public final class TowerRules {
    private TowerRules() {}

    // ---- Physical tower geometry (42 blocks across outer diameter, 16 blocks per floor) ----
    /** Outer radius of the tower cylinder (diameter = 2 * 21 + 1 = 43 blocks). */
    public static final int OUTER_RADIUS = 21;
    /** Interior playable arena radius (diameter ~35 blocks inside walls). */
    public static final int INTERIOR_RADIUS = 18;
    /** Vertical height of one floor from floor slab to next floor slab (16 blocks). */
    public static final int FLOOR_HEIGHT = 16;
    /** Clear interior ceiling height per floor. */
    public static final int FLOOR_CLEAR_HEIGHT = 14;
    /** Buttressed base flare radius at ground level (adds 4 blocks around floor 1). */
    public static final int BASE_BUTTRESS_EXTRA = 4;
    /** Stairwell turret outer extension on the north (-Z) wall. */
    public static final int STAIRWELL_DEPTH = 9;
    /** Raid door & floor seal doorway width (blocks) and height (blocks). */
    public static final int DOOR_HALF_WIDTH = 2; // 5 blocks wide
    public static final int DOOR_HEIGHT = 7;

    // ---- Placement & worldgen ----
    public static final int MIN_SURFACE_Y = 66;
    public static final int MAX_SURFACE_Y = 175;
    /** Story Thornkeep guaranteed search band north of the spawn Frontier Town (blocks). */
    public static final int STORY_NORTH_MIN_Z = 520;
    public static final int STORY_NORTH_MAX_Z = 1280;
    public static final int STORY_NORTH_MAX_X_OFFSET = 420;
    public static final int STORY_SEARCH_STEP = 64;
    /** Radius at which a pending guaranteed Thornkeep auto-builds as a player approaches. */
    public static final int PENDING_BUILD_TRIGGER_RADIUS = 160;
    /** Radius used by Act III step 1 (REACH thornkeep). */
    public static final int REACH_TOWER_RADIUS = 48;

    // ---- Floor raid loop & reset ----
    /** Empty ticks before a cleared floor's boss and guardians reset for later parties (2 minutes = 2400 ticks). */
    public static final int FLOOR_RESET_EMPTY_TICKS = 2400;
    /** Empty ticks after a full party wipe before an active raid resets cleanly (3 seconds). */
    public static final int WIPE_RESET_TICKS = 60;
    /** Maximum living lesser guardians allowed simultaneously on a single floor. */
    public static final int MAX_ACTIVE_GUARDIANS = 8;
    /** Default ticks between guardian respawn waves while the floor boss lives (30 seconds). */
    public static final int DEFAULT_WAVE_INTERVAL_TICKS = 600;
    /** Invulnerable transition burst ticks when a floor boss bar breaks. */
    public static final int BAR_BREAK_TRANSITION_TICKS = 30;
    /** Speed & damage bonus per broken bar for wrapped floor bosses. */
    public static final double BAR_STYLE_SPEED_BONUS = 0.08;
    public static final double BAR_STYLE_DAMAGE_BONUS = 0.12;
    public static final ResourceLocation BAR_STYLE_SPEED_MOD = ProjectZero.id("tower_boss_tempo");
    public static final ResourceLocation BAR_STYLE_DAMAGE_MOD = ProjectZero.id("tower_boss_ferocity");
    /** Persistent NBT tags applied to tower mobs. */
    public static final String TAG_TOWER_BOSS = ProjectZero.MOD_ID + ":tower_boss";
    public static final String TAG_TOWER_GUARDIAN = ProjectZero.MOD_ID + ":tower_guardian";
    public static final String TAG_TOWER_INSTANCE = ProjectZero.MOD_ID + ":tower_instance";
    public static final String TAG_TOWER_FLOOR = ProjectZero.MOD_ID + ":tower_floor";

    // ---- Briarhold, the Tower's Heart (B rank, Plant; §21c) ----
    /** Placeholder scale on RootwalkerModel (~5.4 blocks tall). TODO(claude-art): tune once custom 3D model lands. */
    public static final float BRIARHOLD_SCALE = 1.95F;
    public static final float BRIARHOLD_WIDTH = 2.25F;
    public static final float BRIARHOLD_HEIGHT = 5.40F;
    /** Per-bar HP for Briarhold (3 bars -> ~480 total effective HP, tuned for B-rank Lv 35-55 solo/party). */
    public static final double BRIARHOLD_BAR_HEALTH = 160.0;
    public static final double BRIARHOLD_ATTACK = 13.0;
    public static final double BRIARHOLD_ARMOR = 10.0;
    public static final double BRIARHOLD_KB_RESIST_ROOTED = 1.0;
    public static final double BRIARHOLD_KB_RESIST_WALKING = 0.80;
    /** Walk speed unlocked on Bar 3 when Briarhold tears its legs free. */
    public static final double BRIARHOLD_WALK_SPEED = 0.25;
    public static final float BRIARHOLD_STEP_HEIGHT = 1.6F;
    public static final int BRIARHOLD_TURN_SPEED = 18;
    public static final double BRIARHOLD_PREFERRED_RANGE = 5.5;
    /** Number of health bars Briarhold has (both in Thornkeep floor 5 and standalone). */
    public static final int BRIARHOLD_BARS = 3;

    // ---- Briarhold moveset tuning ----
    /** Root Spears: line length (blocks), delay before eruption (ticks), damage multiplier, half-width. */
    public static final int ROOT_SPEARS_LENGTH = 16;
    public static final int ROOT_SPEARS_TELEGRAPH_TICKS = 16;
    public static final double ROOT_SPEARS_HALF_WIDTH = 1.6;
    public static final float ROOT_SPEARS_DAMAGE_MULT = 1.15F;

    /** Bramble Wall (bar 2+): temporary vine wall half-length, height, lifetime (ticks). */
    public static final int BRAMBLE_WALL_HALF_LENGTH = 6;
    public static final int BRAMBLE_WALL_HEIGHT = 3;
    public static final int BRAMBLE_WALL_LIFETIME_TICKS = 360; // 18 seconds
    /** Slash damage needed to sever a Bramble Wall segment (any sword/axe/slash attack cuts cleanly). */
    public static final int BRAMBLE_WALL_MAX_ACTIVE = 28;

    /** Seed Bloom (bar 2+): chest core open duration (ticks), weak-point multiplier, spore burst radius & damage. */
    public static final int SEED_BLOOM_OPEN_TICKS = 80; // 4 seconds of x2 weak point
    public static final float SEED_BLOOM_WEAK_MULTIPLIER = 2.0F;
    public static final double SEED_BLOOM_BURST_RADIUS = 11.0;
    public static final float SEED_BLOOM_BURST_DAMAGE_MULT = 1.10F;
}
