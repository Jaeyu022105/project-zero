package com.projectzero.shrine.guardian;

/** Numbers of the hidden guardians (DESIGN-DOCUMENT §28c). An ultimate, not a pet: dear, rare and short. */
public final class GuardianRules {
    private GuardianRules() {}

    /** Share of the caller's whole mana, and the least it can be. */
    public static final double CALL_MANA_SHARE = 0.55;
    public static final int CALL_MANA_MIN = 80;
    public static final double FERRY_MANA_SHARE = 0.25;
    public static final int COOLDOWN_TICKS = 6000;
    public static final int FERRY_COOLDOWN_TICKS = 2400;
    public static final int SLEEPER_TICKS = 500, WHALE_TICKS = 520, HOARFANG_TICKS = 400;
    public static final int OFFLINE_DAYS = 30;
    /** No calling this close to a lord of a lair. */
    public static final double LORD_RANGE = 80;

    // ---- what they do when called; damage grows with the caller's level
    public static final double SLAM_BASE = 26, SLAM_PER_LEVEL = 0.9, SLAM_POISE = 60, SLAM_RADIUS = 11;
    public static final double DOME_RADIUS = 9.5, TAUNT_RANGE = 30;
    public static final double WHALE_RANGE = 26;
    public static final float WHALE_HEAL_SHARE = 0.022F;
    public static final double CLAW_BASE = 17, CLAW_PER_LEVEL = 0.65, CLAW_POISE = 26, CLAW_WIDTH = 4.2, CLAW_REACH = 34;
    public static final double ROAR_RANGE = 26, ROAR_POISE = 90;

    // ---- the ferry
    public static final int FERRY_SEATS = 6, FERRY_MAX_TICKS = 12000, FERRY_EMPTY_TICKS = 240;
    public static final double FERRY_SPEED = 0.62, FERRY_HEIGHT = 22;

    // ---- the tests
    public static final double HEART_WAKE_RANGE = 80;
    public static final int HEART_REST_TICKS = 24000;
    public static final int VIGIL_FROM = 12600, VIGIL_LAST_START = 14200, VIGIL_TO = 23000;
    public static final double VIGIL_RANGE = 27;
    public static final int VIGIL_GRACE = 80;
    public static final int BLOOM_MOBS = 3;
    public static final int NERVE_GRACE = 50;
    public static final double NERVE_LENGTH = 205, NERVE_WIDTH = 8;
    public static final int LUNGE_TICKS = 44;
    public static final double LUNGE_SLACK = 1.6;
}
