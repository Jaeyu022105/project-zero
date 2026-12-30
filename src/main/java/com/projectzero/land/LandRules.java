package com.projectzero.land;

import com.projectzero.worldgen.civ.building.BuildingType;

/** Every number of land, housing and builders (DESIGN-DOCUMENT §16e). Starting values, to be tuned with the economy. */
public final class LandRules {
    private LandRules() {}

    /** Plot sizes a survey looks for, largest first, and how many of each a town of tier 1 to 4 offers. */
    public static final int[] PLOT_SIZES = {28, 22, 16};
    private static final int[][] PLOT_COUNTS = {{2, 3, 4}, {3, 4, 4}, {3, 4, 5}, {4, 5, 5}};
    public static int plotCount(int tier, int sizeIndex) { return PLOT_COUNTS[Math.max(1, Math.min(4, tier)) - 1][sizeIndex]; }

    /** Land is looked for this far past the town's edge, and never this close to its middle. */
    public static final int OUTSKIRTS = 40, SQUARE_KEEP = 24;
    /** Highest less lowest ground on a plot, the gap kept between plots, and how near a road or house has to be. */
    public static final int MAX_SLOPE = 5, PLOT_GAP = 3, ROAD_REACH = 12;
    public static final int SURVEY_STEP = 7, SURVEY_PER_TICK = 6;

    private static final double[] LAND_RATE = {1.6, 2.6, 4.5, 7.0};
    private static final double[] FLAT_RATE = {0, 0, 14, 20};
    /** Share of the price the realtor pays when you sell back. */
    public static final double SELL_BACK = 0.6;
    public static final int MAX_PLOTS_OWNED = 6;
    public static final int MAX_APARTMENTS = 6;

    public static long plotPrice(int tier, int area) { return round10(LAND_RATE[Math.max(1, Math.min(4, tier)) - 1] * area); }
    public static long apartmentPrice(int tier, int area) { return round10(FLAT_RATE[Math.max(1, Math.min(4, tier)) - 1] * area); }
    public static long sellBack(long price) { return round10(price * SELL_BACK); }
    private static long round10(double v) { return Math.max(10L, Math.round(v / 10.0) * 10L); }

    // ------------------------------------------------------------------ builders

    /** Price of a schematic: the drawing and the crew's wages. The materials come on top. */
    public static long blueprintPrice(BuildingType type) {
        return switch (type) {
            case COTTAGE -> 350;
            case ROW_HOUSE -> 550;
            case TWO_STOREY_HOUSE -> 700;
            case TOWNHOUSE -> 800;
            case SHOP_HOUSE -> 900;
            case SMITHY -> 750;
            case STABLES -> 500;
            case FARMHOUSE_BARN -> 1100;
            case WATCHTOWER -> 650;
            case GUILD_HALL -> 3200;
            case TENEMENT -> 2400;
            default -> 1000;
        };
    }

    public static final int WORKERS = 3;
    /** Ticks between two blocks with the whole crew at work. */
    public static final int TICKS_PER_BLOCK = 9;
    /** Blocks a tick while the crew makes up for the time nobody was near. */
    public static final int CATCH_UP_PER_TICK = 8;
    /** Deepest hollow the crew fills under a floor, and the deepest cut into a hillside. */
    public static final int MAX_FILL = 6, MAX_CUT = 6;
    public static final int MAX_SITES_PER_PLAYER = 3;
    /** Farthest a building may be placed from the player who places it. */
    public static final double PLACE_REACH = 64;
}
