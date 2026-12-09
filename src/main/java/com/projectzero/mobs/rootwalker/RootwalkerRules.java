package com.projectzero.mobs.rootwalker;

/**
 * Balance, hitbox, and wake/snare constants for Rootwalkers and Old Mossback
 * (DESIGN-DOCUMENT.md §22f & §22d).
 */
public final class RootwalkerRules {
    private RootwalkerRules() {}

    // ---- Rootwalker (C-B rank, Plant) ----
    /** Visual and hitbox scale factor (raises 2.75 base model to 4.5 blocks tall). */
    public static final float ROOTWALKER_SCALE = 1.636F;
    public static final float ROOTWALKER_BASE_WIDTH = 1.15F;
    public static final float ROOTWALKER_BASE_HEIGHT = 2.75F;
    /** Real creature size: towering 4.5-block tree-trunk guardian. */
    public static final float ROOTWALKER_WIDTH = ROOTWALKER_BASE_WIDTH * ROOTWALKER_SCALE;
    public static final float ROOTWALKER_HEIGHT = ROOTWALKER_BASE_HEIGHT * ROOTWALKER_SCALE;
    public static final float ROOTWALKER_STEP_HEIGHT = 1.5F;
    public static final double ROOTWALKER_PREFERRED_RANGE = 4.6;
    public static final int ROOTWALKER_TURN_SPEED = 16;
    public static final double ROOTWALKER_HEALTH = 74.0;
    public static final double ROOTWALKER_ATTACK = 10.0;
    public static final double ROOTWALKER_ARMOR = 6.0;
    public static final double ROOTWALKER_KB_RESIST = 0.88;
    public static final double ROOTWALKER_SPEED = 0.22;
    /** Wakes when a player cuts logs within 16 blocks. */
    public static final double LOG_CUT_WAKE_RADIUS = 16.0;
    /** Wakes at night when a player passes within 7 blocks. */
    public static final double NIGHT_PROXIMITY_WAKE_RADIUS = 7.0;
    /** Returns to sleep after this many ticks out of combat. */
    public static final int SLEEP_AFTER_CALM_TICKS = 300;
    /** Root snare duration (1 second = 20 ticks). */
    public static final int ROOT_SNARE_TICKS = 20;

    // ---- Old Mossback (C-rank Cloud Forest biome lord, Plant) ----
    /** Visual and hitbox scale factor (raises 3.20 base model to 7.0 blocks tall). */
    public static final float MOSSBACK_SCALE = 2.1875F;
    public static final float MOSSBACK_BASE_WIDTH = 1.95F;
    public static final float MOSSBACK_BASE_HEIGHT = 3.20F;
    /** Real creature size: ancient 7-block mossy treant lord. */
    public static final float MOSSBACK_WIDTH = MOSSBACK_BASE_WIDTH * MOSSBACK_SCALE;
    public static final float MOSSBACK_HEIGHT = MOSSBACK_BASE_HEIGHT * MOSSBACK_SCALE;
    public static final float MOSSBACK_STEP_HEIGHT = 2.0F;
    public static final double MOSSBACK_PREFERRED_RANGE = 7.2;
    public static final int MOSSBACK_TURN_SPEED = 14;
    public static final double MOSSBACK_HEALTH = 225.0;
    public static final double MOSSBACK_ATTACK = 11.0;
    public static final double MOSSBACK_ARMOR = 8.0;
    public static final double MOSSBACK_KB_RESIST = 0.96;
    public static final double MOSSBACK_SPEED = 0.21;
    public static final int ROOT_LINE_STEPS = 7;
    public static final double ROOT_LINE_STEP_DIST = 2.8;
    public static final float ROOT_LINE_DAMAGE = 6.5F;
    public static final double SHOVE_PUSH_STRENGTH = 1.65;
    public static final float WALL_SLAM_BONUS_DAMAGE = 5.0F;
}
