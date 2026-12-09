package com.projectzero.mobs.duskborn;

/**
 * Balance, hitbox, and light-avoidance constants for Duskborn mobs (DESIGN-DOCUMENT.md §22f).
 */
public final class DuskbornRules {
    private DuskbornRules() {}

    /** Light level threshold above which Duskborn recoil and seek shade. */
    public static final int BRIGHT_LIGHT_THRESHOLD = 12;

    // ---- Dusk Blade (B-rank, Spirit) ----
    public static final float BLADE_WIDTH = 0.65F;
    public static final float BLADE_HEIGHT = 1.90F;
    public static final double BLADE_HEALTH = 42.0;
    public static final double BLADE_ATTACK = 8.0;
    public static final double BLADE_SPEED = 0.34;
    public static final int VANISH_TICKS = 14;

    // ---- Dusk Archer (B-rank, Spirit) ----
    public static final float ARCHER_WIDTH = 0.65F;
    public static final float ARCHER_HEIGHT = 1.90F;
    public static final double ARCHER_HEALTH = 36.0;
    public static final double ARCHER_ATTACK = 7.0;
    public static final double ARCHER_SPEED = 0.30;

    // ---- Hexweaver (A-rank, Spirit) ----
    public static final float HEXWEAVER_WIDTH = 0.68F;
    public static final float HEXWEAVER_HEIGHT = 1.95F;
    public static final double HEXWEAVER_HEALTH = 54.0;
    public static final double HEXWEAVER_ATTACK = 8.5;
    public static final double HEXWEAVER_SPEED = 0.28;

    // ---- Dusk Warden (A-rank, Spirit) ----
    /** Visual and hitbox scale factor (raises 2.35 base model to 3.2 blocks tall). */
    public static final float WARDEN_SCALE = 1.362F;
    public static final float WARDEN_WIDTH = 0.90F * WARDEN_SCALE;
    public static final float WARDEN_HEIGHT = 2.35F * WARDEN_SCALE; // 3.20 blocks
    public static final float WARDEN_STEP_HEIGHT = 1.25F;
    public static final double WARDEN_PREFERRED_RANGE = 3.8;
    public static final int WARDEN_TURN_SPEED = 20;
    public static final double WARDEN_HEALTH = 92.0;
    public static final double WARDEN_ATTACK = 11.5;
    public static final double WARDEN_ARMOR = 8.0;
    public static final double WARDEN_KB_RESIST = 0.85;
    public static final double WARDEN_SPEED = 0.27;
}
