package com.projectzero.mobs.scalekin;

/**
 * Numbers for the Scalekin (C-rank swamp lizardfolk, Phase 2 roster round 2, DESIGN-DOCUMENT.md §22f).
 * Squat, salt-crusted shell armor, stone-headed clubs. Base stats are C-rank before {@code MobScaling}.
 */
public final class ScalekinRules {
    private ScalekinRules() {}

    // ---- Warrior: club and salt-shell guard ----
    public static final float WARRIOR_WIDTH = 0.9F;
    public static final float WARRIOR_HEIGHT = 1.7F;
    public static final double WARRIOR_HEALTH = 40.0;
    public static final double WARRIOR_ATTACK = 7.0;
    public static final double WARRIOR_ARMOR = 6.0;
    public static final double WARRIOR_SPEED = 0.27;
    /** While braced, a frontal hit that is not Blunt lands at this fraction. */
    public static final float GUARD_FRONT_MULT = 0.3F;
    /** The shell covers this half-angle in front (degrees). */
    public static final float GUARD_ARC_DEG = 70F;
    public static final int GUARD_TICKS = 50;
    public static final int GUARD_COOLDOWN_TICKS = 90;
    /** A Blunt hit on a braced shell cracks the guard and staggers the warrior this long. */
    public static final int GUARD_BREAK_STAGGER_TICKS = 30;

    // ---- Spitter: brine spit from range ----
    public static final float SPITTER_WIDTH = 0.8F;
    public static final float SPITTER_HEIGHT = 1.55F;
    public static final double SPITTER_HEALTH = 28.0;
    public static final double SPITTER_ATTACK = 4.0;
    public static final double SPITTER_ARMOR = 3.0;
    public static final double SPITTER_SPEED = 0.28;
    public static final double SPITTER_KEEP_DISTANCE = 7.0;
    /** Brine sting: short Slowness and Weakness on a hit. */
    public static final int SPIT_STING_TICKS = 60;

    // ---- Brood-priest: lays a clutch mid-fight ----
    public static final float PRIEST_WIDTH = 0.8F;
    public static final float PRIEST_HEIGHT = 1.8F;
    public static final double PRIEST_HEALTH = 34.0;
    public static final double PRIEST_ATTACK = 4.5;
    public static final double PRIEST_ARMOR = 2.0;
    public static final double PRIEST_SPEED = 0.25;
    public static final double PRIEST_KEEP_DISTANCE = 6.0;
    public static final int CLUTCH_SIZE = 2;
    public static final int MAX_LIVE_EGGS = 3;
    /** Eggs hatch this long after they are laid unless smashed first. */
    public static final int EGG_HATCH_TICKS = 120;
    /** Hatchlings are small young warriors: this scale and this share of a warrior's health. */
    public static final double HATCHLING_SCALE = 0.65;
    public static final double HATCHLING_HEALTH_SHARE = 0.5;
}
