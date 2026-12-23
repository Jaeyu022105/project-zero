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
