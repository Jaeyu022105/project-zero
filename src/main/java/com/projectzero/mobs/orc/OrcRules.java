package com.projectzero.mobs.orc;

/**
 * Balance, hitbox, bone-shield, and camp-hook constants for Orcs, Wargs, and The Orc Warboss
 * (DESIGN-DOCUMENT.md §22f & §22d).
 */
public final class OrcRules {
    private OrcRules() {}

    // ---- Orc Brute (B-rank, Humanoid) ----
    public static final float BRUTE_WIDTH = 0.95F;
    public static final float BRUTE_HEIGHT = 2.20F;
    public static final double BRUTE_HEALTH = 48.0;
    public static final double BRUTE_ATTACK = 8.5;
    public static final double BRUTE_ARMOR = 5.0;
    public static final double BRUTE_KB_RESIST = 0.55;
    public static final double BRUTE_SPEED = 0.27;

    // ---- Orc Ravager (B-rank, Humanoid) ----
    public static final float RAVAGER_WIDTH = 0.85F;
    public static final float RAVAGER_HEIGHT = 2.05F;
    public static final double RAVAGER_HEALTH = 40.0;
    public static final double RAVAGER_ATTACK = 7.5;
    public static final double RAVAGER_SPEED = 0.30;
    /** Up to +60% outgoing damage as HP approaches 0. */
    public static final float RAVAGER_MAX_RAGE_BONUS = 0.60F;

    // ---- Orc Bonecaller (B-rank, Humanoid shaman) ----
    public static final float BONECALLER_WIDTH = 0.80F;
    public static final float BONECALLER_HEIGHT = 2.00F;
    public static final double BONECALLER_HEALTH = 34.0;
    public static final double BONECALLER_ATTACK = 5.5;
    public static final double BONECALLER_SPEED = 0.26;
    public static final int BONE_SHIELD_HITS = 3;
    public static final double BONE_SHIELD_RADIUS = 14.0;
    public static final int BONE_SHIELD_COOLDOWN_TICKS = 140;

    // ---- Warg (B-rank, Beast) ----
    public static final float WARG_WIDTH = 1.15F;
    public static final float WARG_HEIGHT = 1.05F;
    public static final double WARG_HEALTH = 32.0;
    public static final double WARG_ATTACK = 7.0;
    public static final double WARG_SPEED = 0.38;

    // ---- Warg Rider (B-rank, Humanoid) ----
    public static final float RIDER_WIDTH = 0.82F;
    public static final float RIDER_HEIGHT = 2.00F;
    public static final double RIDER_HEALTH = 36.0;
    public static final double RIDER_ATTACK = 7.5;
    public static final double RIDER_SPEED = 0.29;

    // ---- The Orc Warboss (B-rank biome lord, Humanoid) ----
    /** Real creature size: towering scarred warlord. */
    public static final float WARBOSS_WIDTH = 1.35F;
    public static final float WARBOSS_HEIGHT = 2.80F;
    public static final double WARBOSS_HEALTH = 220.0;
    public static final double WARBOSS_ATTACK = 11.0;
    public static final double WARBOSS_ARMOR = 8.0;
    public static final double WARBOSS_KB_RESIST = 0.85;
    public static final double WARBOSS_SPEED = 0.29;
    public static final double WAR_CRY_RADIUS = 18.0;
    public static final int WAR_CRY_BUFF_TICKS = 180;

    // ---- War camp home post hook ----
    public static final double CAMP_LEASH_RADIUS = 24.0;
}
