package com.projectzero.worldgen.town;

/** Prices and lengths of what townsfolk do for money (DESIGN-DOCUMENT.md §16b). */
public final class TownServiceRules {
    private TownServiceRules() {}

    /** Smith: a worn-out iron sword (250 points) costs about 70 Marks, less than the iron for a new one. */
    public static final double MEND_PER_POINT = 0.25;
    public static final long MEND_MIN = 10;
    /** A legendary blade with thousands of points still has a sane bill. */
    public static final long MEND_MAX = 600;

    public static long mendPrice(int damage) {
        return Math.max(MEND_MIN, Math.min(MEND_MAX, Math.round(10 + damage * MEND_PER_POINT)));
    }

    /** Orders shown on one page of the smith's or artisan's list (a dialogue holds six lines, two are back and goodbye). */
    public static final int MAX_ORDERS = 4;

    /** Smith, forging: the parts of the recipe and two old weapons instead of the right one, a hide and a crystal. */
    public static final int FORGE_PARTS = 4;
    public static final int FORGE_OLD_WEAPONS = 2;

    /** 120, 320, 850 Marks for work a Tier 1, 2 or 3 smith can do. */
    public static long forgePrice(int workTier) {
        return switch (workTier) { case 1 -> 120; case 2 -> 320; default -> 850; };
    }

    /** Smith, enhancing: five grades of half a damage point each (+2.5 damage in all, about one weapon rank). */
    public static final int ENHANCE_MAX = 5;
    public static final double ENHANCE_DAMAGE = 0.5;
    public static final int ENHANCE_CRYSTALS = 3;

    /** 70, 150, 320, 700, 1500 Marks. */
    public static long enhancePrice(int grade) {
        return switch (grade) { case 1 -> 70; case 2 -> 150; case 3 -> 320; case 4 -> 700; default -> 1500; };
    }

    /** Best grade a town's smith can reach: 2, 3, 4, 5 from Tier 1 to Tier 4. */
    public static int maxEnhance(int townTier) {
        return Math.min(ENHANCE_MAX, townTier + 1);
    }

    /** Shopkeeps buy monster materials too, for less than the Association gives. */
    public static final double MERCHANT_BUYS_AT = 0.7;

    /** Guards: enough to deal with stray monsters, not enough to clear a gate break for the hunters. */
    public static final int GUARD_LOOK_TICKS = 20;
    public static final double GUARD_SIGHT = 16.0;
    public static final double GUARD_LEASH = 72.0;
    public static final double GUARD_CHASE_SPEED = 1.35;
    public static final int GUARD_SWING_TICKS = 24;
    public static final float GUARD_ENDURANCE = 30.0F;
    public static final int GUARD_WINDED_TICKS = 20 * 15;
    /** Each leg of a patrol, in ticks of the day. */
    public static final long PATROL_LEG_TICKS = 900L;

    public static float guardDamage(int townTier) {
        return 4.0F + townTier * 1.5F;
    }

    /** Shrine keeper: once a day, four extra hearts and a little luck for ten minutes. One gate run, not a standing buff. */
    public static final long BLESSING_PRICE = 90;
    public static final int BLESSING_TICKS = 20 * 60 * 10;
    public static final int BLESSING_HEARTS_LEVEL = 1;

    /** Healer: dearer than eating and waiting, cheaper than a splash potion per heart. */
    public static final long TREAT_BASE = 15;
    public static final double TREAT_PER_HEALTH = 1.0;
    public static final long TREAT_MAX = 120;

    public static long treatPrice(float missingHealth) {
        return Math.min(TREAT_MAX, Math.round(TREAT_BASE + missingHealth * TREAT_PER_HEALTH));
    }
}
