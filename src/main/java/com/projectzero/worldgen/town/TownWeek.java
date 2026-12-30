package com.projectzero.worldgen.town;

/**
 * The seven-day week of the towns (DESIGN-DOCUMENT.md §22i): one market day and one rest day. It is read off the
 * world's day count, so every town keeps the same calendar and nothing has to be saved.
 */
public final class TownWeek {
    private TownWeek() {}

    public static final int DAYS = 7;
    public static final int MARKET_DAY = 3;
    public static final int REST_DAY = 6;
    /** Markets need a square with traders on it: Tier 2 and up. Rest days and office hours are a city habit: Tier 3. */
    public static final int MARKET_TIER = 2;
    public static final int CITY_TIER = 3;
    public static final long MARKET_START = 2000L;  // 08:00
    public static final long MARKET_END = 9000L;    // 15:00
    /** What a trader asks on market day, of the usual price. */
    public static final double MARKET_PRICE = 0.9;

    public static int day(long dayTime) {
        return (int) Math.floorMod(Math.floorDiv(dayTime, 24000L), (long) DAYS);
    }

    public static boolean restDay(long dayTime) {
        return day(dayTime) == REST_DAY;
    }

    public static boolean marketOpen(int tier, long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return tier >= MARKET_TIER && day(dayTime) == MARKET_DAY && t >= MARKET_START && t < MARKET_END;
    }

    /** Days until the next market; 0 on the day itself. */
    public static int daysToMarket(long dayTime) {
        return Math.floorMod(MARKET_DAY - day(dayTime), DAYS);
    }
}
