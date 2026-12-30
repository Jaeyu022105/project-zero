package com.projectzero.shrine;

/** Starting numbers for the shrines, the sealed blades and the Dominion's wardens (DESIGN-DOCUMENT §28, §32f). */
public final class ShrineRules {
    private ShrineRules() {}

    // ---- blessings and small shrines
    /** Three game days. */
    public static final int SUN_BLESSING_TICKS = 72000;
    public static final float SUN_BLESSING_MULT = 1.04F;
    public static final int VISION_LINE_TICKS = 70;
    public static final int MOON_SEARCH_CHUNKS = 250;
    /** How long the gate that grows from the manor's seed stays before the seed can open again. */
    public static final int SEED_REST_TICKS = 72000;
    public static final double SEED_WAKE_RANGE = 26;
    public static final int RECORD_XP = 2500;

    // ---- the blades
    /** Ticks of holding use on the Unclaimed Blade. */
    public static final int DRAW_TICKS = 60;
    public static final double CHAIN_CREDIT_RANGE = 96;
    public static final int GRAVEBORN_KILLS_PER_STEP = 25;
    public static final int GRAVEBORN_MAX_STEPS = 20;
    /** Added damage per step, as a share of the blow. */
    public static final float GRAVEBORN_STEP = 0.02F;
    public static final double GRAVEBORN_HOST_RANGE = 12;
    public static final float GRAVEBORN_HOST_MULT = 1.15F;

    public static final int WINGS_MANA = 35, WINGS_COOLDOWN = 160;
    public static final double WINGS_DAMAGE = 14, WINGS_POISE = 30;

    // ---- the hermits of the Cragperch towers
    public static final long TONIC_PRICE = 180, MAP_PRICE = 400, HORN_PRICE = 650;

    // ---- wardens of the Warden Legions
    public static final double WARDEN_HEALTH = 92, WARDEN_ATTACK = 11, WARDEN_SPEED = 0.23, WARDEN_ARMOR = 12;
    public static final double CAPTAIN_HEALTH = 170, CAPTAIN_ATTACK = 14, CAPTAIN_SPEED = 0.24, CAPTAIN_ARMOR = 15;
    public static final double WARDEN_WAKE_RANGE = 7, CAPTAIN_WAKE_RANGE = 9;
    public static final int WARDEN_WAKE_TICKS = 26;
    /** Blows from the front against a captain's shield. */
    public static final float SHIELD_MULT = 0.45F;

    // ---- Aurieth
    public static final double AURIETH_HEALTH = 1500, AURIETH_ATTACK = 21, AURIETH_SPEED = 0.27, AURIETH_ARMOR = 12;
    public static final float AURIETH_PHASE_THREE = 0.33F;
    /** Share of his health that the fingers of one stone hand can take before they break. */
    public static final float HAND_SHARE = 0.10F;
    public static final int HAND_STAGGER = 110;
    public static final int HAND_BACK_TICKS = 500;
    public static final int PERCH_TICKS = 90, GROUND_TICKS = 170;
}
