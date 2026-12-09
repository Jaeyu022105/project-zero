package com.projectzero.mobs.orc;

/**
 * Balance, hitbox, bone-shield, and camp-hook constants for Orcs, Wargs, and The Orc Warboss
 * (DESIGN-DOCUMENT.md §22f & §22d).
 */
public final class OrcRules {
    private OrcRules() {}

    // ---- Orc Brute (B-rank, Humanoid) ----
    public static final float BRUTE_SCALE = 1.50F;
    public static final float BRUTE_WIDTH = 0.95F * BRUTE_SCALE;
    public static final float BRUTE_HEIGHT = 2.20F * BRUTE_SCALE; // 3.30 blocks
    public static final float BRUTE_STEP_HEIGHT = 1.25F;
    public static final double BRUTE_HEALTH = 54.0;
    public static final double BRUTE_ATTACK = 9.0;
    public static final double BRUTE_ARMOR = 5.0;
    public static final double BRUTE_KB_RESIST = 0.70;
    public static final double BRUTE_SPEED = 0.29;

    // ---- Orc Ravager (B-rank, Humanoid) ----
    public static final float RAVAGER_SCALE = 1.52F;
    public static final float RAVAGER_WIDTH = 0.85F * RAVAGER_SCALE;
    public static final float RAVAGER_HEIGHT = 2.05F * RAVAGER_SCALE; // 3.12 blocks
    public static final float RAVAGER_STEP_HEIGHT = 1.25F;
    public static final double RAVAGER_HEALTH = 44.0;
    public static final double RAVAGER_ATTACK = 8.0;
    public static final double RAVAGER_KB_RESIST = 0.45;
    public static final double RAVAGER_SPEED = 0.32;
    /** Up to +60% outgoing damage as HP approaches 0. */
    public static final float RAVAGER_MAX_RAGE_BONUS = 0.60F;

    // ---- Orc Bonecaller (B-rank, Humanoid shaman) ----
    public static final float BONECALLER_SCALE = 1.50F;
    public static final float BONECALLER_WIDTH = 0.80F * BONECALLER_SCALE;
    public static final float BONECALLER_HEIGHT = 2.00F * BONECALLER_SCALE; // 3.00 blocks
    public static final float BONECALLER_STEP_HEIGHT = 1.25F;
    public static final double BONECALLER_HEALTH = 38.0;
    public static final double BONECALLER_ATTACK = 6.0;
    public static final double BONECALLER_KB_RESIST = 0.40;
    public static final double BONECALLER_SPEED = 0.28;
    public static final int BONE_SHIELD_HITS = 3;
    public static final double BONE_SHIELD_RADIUS = 16.0;
    public static final int BONE_SHIELD_COOLDOWN_TICKS = 140;

    // ---- Warg (B-rank, Beast) ----
    /** Scaled to ~1.84 blocks tall so mounted riders sit high on a massive hound. */
    public static final float WARG_SCALE = 1.75F;
    public static final float WARG_WIDTH = 1.15F * WARG_SCALE;
    public static final float WARG_HEIGHT = 1.05F * WARG_SCALE; // 1.84 blocks
    public static final float WARG_STEP_HEIGHT = 1.5F;
    public static final float WARG_RIDER_SEAT_Y = 1.32F;
    public static final float WARG_RIDER_SEAT_FORWARD = 0.15F;
    public static final double WARG_PREFERRED_RANGE = 3.6;
    public static final double WARG_HEALTH = 38.0;
    public static final double WARG_ATTACK = 7.5;
    public static final double WARG_KB_RESIST = 0.50;
    public static final double WARG_SPEED = 0.41;

    // ---- Warg Rider (B-rank, Humanoid) ----
    public static final float RIDER_SCALE = 1.50F;
    public static final float RIDER_WIDTH = 0.82F * RIDER_SCALE;
    public static final float RIDER_HEIGHT = 2.00F * RIDER_SCALE; // 3.00 blocks
    public static final float RIDER_STEP_HEIGHT = 1.25F;
    public static final double RIDER_HEALTH = 40.0;
    public static final double RIDER_ATTACK = 8.0;
    public static final double RIDER_KB_RESIST = 0.45;
    public static final double RIDER_SPEED = 0.31;

    // ---- The Orc Warboss (B-rank biome lord, Humanoid) ----
    /** Visual and hitbox scale factor (raises 2.80 base model to 4.8 blocks tall). */
    public static final float WARBOSS_SCALE = 1.715F;
    /** Real creature size: towering 4.8-block scarred warlord. */
    public static final float WARBOSS_WIDTH = 1.35F * WARBOSS_SCALE;
    public static final float WARBOSS_HEIGHT = 2.80F * WARBOSS_SCALE; // 4.80 blocks
    public static final float WARBOSS_STEP_HEIGHT = 1.6F;
    public static final double WARBOSS_PREFERRED_RANGE = 5.4;
    public static final int WARBOSS_TURN_SPEED = 18;
    public static final double WARBOSS_HEALTH = 250.0;
    public static final double WARBOSS_ATTACK = 12.0;
    public static final double WARBOSS_ARMOR = 8.0;
    public static final double WARBOSS_KB_RESIST = 0.92;
    public static final double WARBOSS_SPEED = 0.32;
    public static final double WAR_CRY_RADIUS = 22.0;
    public static final int WAR_CRY_BUFF_TICKS = 180;

    /** Shared approach range for giant non-boss orcs (Brute/Ravager/Bonecaller/Rider). */
    public static final double ORC_PREFERRED_RANGE = 3.5;
    public static final int ORC_TURN_SPEED = 24;

    // ---- War camp home post hook ----
    public static final double CAMP_LEASH_RADIUS = 24.0;
}
