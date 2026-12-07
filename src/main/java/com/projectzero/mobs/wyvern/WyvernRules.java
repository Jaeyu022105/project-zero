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

    // ---- client animation feel (YoungWyvernModel)
    /** How fast the wings fold or open per tick when landing or taking off (0..1). */
    public static final float WING_FOLD_RATE = 0.18F;
    /** Tail spring: share of the body's turn pushed into the tail each tick. */
    public static final float TAIL_SPRING_PUSH = 0.35F;
    /** Tail spring: how strongly it returns to straight. */
    public static final float TAIL_SPRING_STIFFNESS = 0.12F;
    /** Tail spring: velocity kept each tick (lower settles faster). */
    public static final float TAIL_SPRING_DAMPING = 0.80F;
    /** Flight feel: how fast airspeed, climb and bank follow the real motion each tick (0..1). */
    public static final float FLIGHT_SMOOTHING = 0.2F;
    /** Bank angle (radians) per radian of body turn per tick. */
    public static final float BANK_PER_TURN = 6.0F;
    /** Airspeed (blocks/tick) at which the membranes are fully filled with wind. */
    public static final float FULL_WIND_SPEED = 0.45F;
}
