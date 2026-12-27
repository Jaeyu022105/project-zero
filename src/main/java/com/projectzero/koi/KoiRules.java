package com.projectzero.koi;

/** Every number of the koi and their ponds (DESIGN-DOCUMENT §46). */
public final class KoiRules {
    private KoiRules() {}

    public static final double HEALTH = 8;
    /** Body length in blocks is about 0.95 times the size. */
    public static final float FRY_SIZE = 0.32F, ADULT_MIN = 0.95F, ADULT_MAX = 1.40F;
    /** Fry to grown fish: one Minecraft day, less when fed. */
    public static final int GROW_TICKS = 24000, MEAL_GROWTH = 1600;
    /** Meals from a hand or thrown in before a koi trusts people and comes to anyone standing still by the water. */
    public static final int TRUST_MEALS = 3;
    public static final int LOVE_TICKS = 600, BREED_REST = 6000;
    /** No more young once this many koi live within 12 blocks. */
    public static final int CROWD = 14;
    public static final float MUTATION = 0.15F;
    /** Top speeds in blocks a tick: gliding about, coming for food, startled. */
    public static final double CRUISE = 0.045, EAGER = 0.11, STARTLED = 0.24;
    public static final float MAX_TURN = 9F;
    public static final double FOOD_SIGHT = 10, PLAYER_SIGHT = 9, STARTLE_RANGE = 3.5;
    /** One handful lands as this many pellets; they sink into nothing after half a minute and can't be picked up. */
    public static final int PELLETS = 3, PELLET_LIFE = 600;
    public static final double THROW_RANGE = 7;
    /** A bamboo tipper fills, tips, pours and swings back once in this many ticks. */
    public static final int TIPPER_CYCLE = 150;
}
