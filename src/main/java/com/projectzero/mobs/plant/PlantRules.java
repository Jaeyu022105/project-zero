package com.projectzero.mobs.plant;

/**
 * Balance, hitbox, and behaviour constants for Mutated Plants and The Spore Mother
 * (DESIGN-DOCUMENT.md §22f & §22d).
 */
public final class PlantRules {
    private PlantRules() {}

    // ---- Snapjaw (D-rank, Plant) ----
    public static final float SNAPJAW_WIDTH = 0.85F;
    public static final float SNAPJAW_HEIGHT = 0.85F;
    public static final double SNAPJAW_HEALTH = 18.0;
    public static final double SNAPJAW_ATTACK = 5.0;
    public static final double SNAPJAW_SPEED = 0.28;
    public static final double SNAPJAW_AMBUSH_RANGE = 4.5;

    // ---- Spitbloom (D-rank, Plant) ----
    public static final float SPITBLOOM_WIDTH = 0.95F;
    public static final float SPITBLOOM_HEIGHT = 1.25F;
    public static final double SPITBLOOM_HEALTH = 22.0;
    public static final double SPITBLOOM_ATTACK = 4.0;

    // ---- Thornwalker (C-rank, Plant) ----
    public static final float THORNWALKER_WIDTH = 0.95F;
    public static final float THORNWALKER_HEIGHT = 2.35F;
    public static final double THORNWALKER_HEALTH = 42.0;
    public static final double THORNWALKER_ATTACK = 7.5;
    public static final double THORNWALKER_ARMOR = 4.0;
    public static final double THORNWALKER_KB_RESIST = 0.55;
    public static final double THORNWALKER_SPEED = 0.21;
    public static final double THORNWALKER_WAKE_RANGE = 8.0;

    // ---- Rift-vine (D-rank, Plant) ----
    public static final float RIFT_VINE_WIDTH = 0.75F;
    public static final float RIFT_VINE_HEIGHT = 1.80F;
    public static final double RIFT_VINE_HEALTH = 20.0;
    public static final double RIFT_VINE_ATTACK = 5.0;
    public static final int RIFT_VINE_MAX_PER_BREAK = 4;

    // ---- The Spore Mother (C-rank Capwood biome lord, Plant) ----
    /** Visual and hitbox scale factor (raises 2.85 base model to 5.5 blocks tall). */
    public static final float SPORE_MOTHER_SCALE = 1.93F;
    public static final float SPORE_MOTHER_BASE_WIDTH = 1.85F;
    public static final float SPORE_MOTHER_BASE_HEIGHT = 2.85F;
    /** Real creature size: massive 5.5-block fungal matriarch. */
    public static final float SPORE_MOTHER_WIDTH = SPORE_MOTHER_BASE_WIDTH * SPORE_MOTHER_SCALE;
    public static final float SPORE_MOTHER_HEIGHT = SPORE_MOTHER_BASE_HEIGHT * SPORE_MOTHER_SCALE;
    public static final float SPORE_MOTHER_STEP_HEIGHT = 1.5F;
    public static final double SPORE_MOTHER_PREFERRED_RANGE = 6.8;
    public static final int SPORE_MOTHER_TURN_SPEED = 16;
    public static final double SPORE_MOTHER_HEALTH = 190.0;
    public static final double SPORE_MOTHER_ATTACK = 9.0;
    public static final double SPORE_MOTHER_ARMOR = 5.0;
    public static final double SPORE_MOTHER_KB_RESIST = 0.94;
    public static final double SPORE_MOTHER_SPEED = 0.22;
    public static final double SPORE_CLOUD_RADIUS = 9.0;
    public static final int TENDRIL_GRAB_MAX_TICKS = 50;
    public static final double TENDRIL_PULL_STRENGTH = 0.26;
    public static final int MAX_HATCHED_SNAPJAWS = 3;
    public static final double BUD_SCAN_RADIUS = 24.0;
}
