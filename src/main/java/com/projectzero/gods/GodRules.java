package com.projectzero.gods;

/** Numbers of the gods, their oaths and their prices (DESIGN-DOCUMENT §36q). */
public final class GodRules {
    private GodRules() {}

    // ---- the idols
    public static final double HEALTH = 900, ATTACK = 17, SPEED = 0.27, ARMOR = 12;
    public static final int XP = 1200;
    public static final float WIDTH = 2.4F, HEIGHT = 7.0F, EYE = 6.2F;
    public static final double TALK_REACH = 13.0;
    /** Ticks a woken idol takes to break out of its stone. */
    public static final int WAKE_TICKS = 50;
    /** An angry god wakes when the one it hates comes this close. */
    public static final double GRUDGE_RANGE = 18;
    /** With nobody left within this distance of its seat for this long, a god turns back to stone and heals. */
    public static final double FIGHT_RANGE = 48;
    public static final int SETTLE_TICKS = 200;
    /** A beaten god's idol stands on its seat again after three days. */
    public static final long RETURN_TICKS = 72000;

    // ---- favour
    public static final int MAX_RANK = 5;
    private static final int[] RANK_AT = {0, 100, 300, 600, 1000};
    public static final int FAVOUR_CAP = 1500;
    public static final int BOSS_FAVOUR = 60, RIVAL_BEATEN_FAVOUR = 300, FLIGHT_LOSS = 15;
    /** The most favour gifts can buy in one day, and how much worth buys one point. */
    public static final int GIFT_CAP = 120, WORTH_PER_FAVOUR = 6;

    /** 1 to 5. */
    public static int rank(int favour) {
        int r = 1;
        for (int i = 1; i < RANK_AT.length; i++) if (favour >= RANK_AT[i]) r = i + 1;
        return r;
    }

    /** Favour the next rank asks for, or -1 at the top. */
    public static int next(int favour) {
        int r = rank(favour);
        return r >= MAX_RANK ? -1 : RANK_AT[r];
    }

    /** The rank a beaten god's stolen spark is worth. */
    public static final int SPARK_POWER = 2;
    public static final int SKILL_RANK = 2;

    // ---- powers, all by rank
    public static final float SEA_DAMAGE = 0.06F;
    public static final double SEA_SPEED = 0.18;
    public static final float WAR_DAMAGE = 0.03F, FURY_DAMAGE = 0.05F;
    public static final int FURY_TICKS = 160;
    public static final float GRAVE_HEAL = 0.015F;

    public static int hitsPerBolt(int rank) { return 7 - rank / 2; }
    public static float boltDamage(int rank) { return 4 + 2.5F * rank; }
    public static int furyMax(int rank) { return 2 + rank; }
    public static long deathCooldown(int rank) { return 20L * 60 * (30 - 4L * rank); }

    // ---- prices
    public static final float FIRE_PRICE = 0.35F;
    public static final double HEALTH_PRICE = -0.20;
    public static final int STORM_MIN = 600, STORM_MAX = 1500, STORM_WARNING = 36;
    public static final float STORM_DAMAGE = 7;
    /** Leaving a fight that is not over, in blocks from the last enemy struck. */
    public static final double FLIGHT = 30;
    public static final int FIGHT_MEMORY = 300, SHAME_TICKS = 600;

    // ---- wrath
    public static final int CURSE_TICKS = 48000;
    public static final int BEASTS_MIN = 30000, BEASTS_MAX = 54000;
    public static final int BEASTS_FAVOUR = 100;
}
