package com.projectzero.mobs.rootwalker;

/**
 * Balance, hitbox, and wake/snare constants for Rootwalkers and Old Mossback
 * (DESIGN-DOCUMENT.md §22f & §22d).
 */
public final class RootwalkerRules {
    private RootwalkerRules() {}

    // ---- Rootwalker (C-B rank, Plant) ----
    /** Real creature size: towering tree-trunk guardian. */
    public static final float ROOTWALKER_WIDTH = 1.15F;
    public static final float ROOTWALKER_HEIGHT = 2.75F;
    public static final double ROOTWALKER_HEALTH = 65.0;
    public static final double ROOTWALKER_ATTACK = 9.5;
    public static final double ROOTWALKER_ARMOR = 6.0;
    public static final double ROOTWALKER_KB_RESIST = 0.80;
    public static final double ROOTWALKER_SPEED = 0.19;
    /** Wakes when a player cuts logs within 16 blocks. */
    public static final double LOG_CUT_WAKE_RADIUS = 16.0;
    /** Wakes at night when a player passes within 7 blocks. */
    public static final double NIGHT_PROXIMITY_WAKE_RADIUS = 7.0;
    /** Returns to sleep after this many ticks out of combat. */
    public static final int SLEEP_AFTER_CALM_TICKS = 300;
    /** Root snare duration (1 second = 20 ticks). */
    public static final int ROOT_SNARE_TICKS = 20;

    // ---- Old Mossback (C-rank Cloud Forest biome lord, Plant) ----
    /** Real creature size: ancient mossy treant lord. */
    public static final float MOSSBACK_WIDTH = 1.95F;
    public static final float MOSSBACK_HEIGHT = 3.20F;
    public static final double MOSSBACK_HEALTH = 195.0;
    public static final double MOSSBACK_ATTACK = 10.0;
    public static final double MOSSBACK_ARMOR = 8.0;
    public static final double MOSSBACK_KB_RESIST = 0.90;
    public static final double MOSSBACK_SPEED = 0.18;
    public static final int ROOT_LINE_STEPS = 6;
    public static final double ROOT_LINE_STEP_DIST = 2.0;
    public static final float ROOT_LINE_DAMAGE = 6.5F;
    public static final double SHOVE_PUSH_STRENGTH = 1.45;
    public static final float WALL_SLAM_BONUS_DAMAGE = 5.0F;
}
