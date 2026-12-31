package com.projectzero.gates.red.mob;

/** Numbers of the creatures of the later red gate worlds (DESIGN-DOCUMENT §28b and §29f), before a gate scales them. */
public final class RedMobRules {
    private RedMobRules() {}

    // ---- the Underside
    public static final double HUSK_HEALTH = 34, HUSK_ATTACK = 7, HUSK_SPEED = 0.26, HUSK_ARMOR = 4;
    public static final double LAMP_HEALTH = 38, LAMP_ATTACK = 7, LAMP_SPEED = 0.22, LAMP_ARMOR = 4;
    public static final double CRAWLER_HEALTH = 30, CRAWLER_ATTACK = 6.5, CRAWLER_SPEED = 0.32, CRAWLER_ARMOR = 6;
    /** Blocks per tick a husk comes down its cable. */
    public static final double LOWER_SPEED = 0.35;
    public static final int GLARE_TICKS = 34;
    public static final double GLARE_REACH = 11;
    public static final double SPIT_REACH = 12;

    public static final double SAINT_HEALTH = 330, SAINT_ATTACK = 12, SAINT_SPEED = 0.24, SAINT_ARMOR = 10;
    /** Each of the four cables holds this share of the Saint's own health. */
    public static final float CABLE_SHARE = 0.06F;
    /** Each cable that still holds takes this share off every blow. */
    public static final float CABLE_GUARD = 0.15F;
    /** How high it hangs for each cable that still holds. */
    public static final double HANG_PER_CABLE = 0.8;
    public static final double WINCH_RADIUS = 21, RING_RADIUS = 17, RING_HEIGHT = 89;
    /** How far from the middle of its floor it goes. */
    public static final double SAINT_ROAM = 25;
    public static final int CUT_STAGGER_TICKS = 70;

    // ---- the Quiet After
    public static final double WALKER_HEALTH = 44, WALKER_ATTACK = 9, WALKER_SPEED = 0.23, WALKER_ARMOR = 3;
    /** A pale walker only looks up when somebody is this near. */
    public static final double WALKER_NOTICE = 14;
    public static final double SHRIKE_HEALTH = 20, SHRIKE_ATTACK = 6.5, SHRIKE_FLY_SPEED = 0.6;
    public static final double SHRIKE_NOTICE = 16;
    public static final double KEEPER_HEALTH = 280, KEEPER_ATTACK = 11.5, KEEPER_SPEED = 0.27, KEEPER_ARMOR = 8;
}
