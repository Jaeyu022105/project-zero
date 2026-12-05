package com.projectzero.mobs.wyvern;

/**
 * Balance and hitbox constants for Young Wyverns on Shattered Sky Plateau (DESIGN-DOCUMENT.md §22f).
 */
public final class WyvernRules {
    private WyvernRules() {}

    /** Real creature size: large winged drake (~8.5-block wingspan, imposing perched stance). */
    public static final float WYVERN_WIDTH = 2.40F;
    public static final float WYVERN_HEIGHT = 2.20F;
    public static final double WYVERN_HEALTH = 95.0;
    public static final double WYVERN_ATTACK = 11.5;
    public static final double WYVERN_ARMOR = 6.0;
    public static final double WYVERN_KB_RESIST = 0.65;
    public static final double WYVERN_SPEED = 0.34;
}
