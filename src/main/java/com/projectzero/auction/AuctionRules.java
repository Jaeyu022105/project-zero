package com.projectzero.auction;

/** Every number of the auction houses (DESIGN-DOCUMENT §16d). Starting values, to be tuned with the economy. */
public final class AuctionRules {
    private AuctionRules() {}

    /** Lots of the house itself that are always up, as long as somebody plays. */
    public static final int HOUSE_LOTS = 8;
    public static final int MAX_LISTINGS = 5;
    /** How long a lot runs: a day for players' things, half a day to a day and a half for the house's. */
    public static final long LISTING_TICKS = 24000, HOUSE_MIN_TICKS = 12000, HOUSE_MAX_TICKS = 36000;
    /** A bid in the last minute gives the others another minute. */
    public static final long LAST_CALL = 1200;
    /** The house's share of what a player's thing sells for. */
    public static final double FEE = 0.05;
    /** A house lot opens at this share of its worth; townsfolk stop bidding somewhere between these shares. */
    public static final double OPENS_AT = 0.4;
    public static final double FOLK_LOW = 0.6, FOLK_HIGH = 1.3;
    /** For players' things they never go over what a merchant would ask, so nobody can live off them. */
    public static final double FOLK_LISTING_LOW = 0.4, FOLK_LISTING_HIGH = 0.9;
    /** Chance each second that somebody in the hall bids on a lot, and in its last minute. */
    public static final double FOLK_CHANCE = 1 / 150.0, FOLK_LAST_CHANCE = 1 / 25.0;
    public static final long MAX_BID = 1_000_000_000L;

    /** The smallest bid that beats this one. */
    public static long next(long bid) { return bid + Math.max(5, bid / 20); }

    public static long afterFee(long price) { return price - Math.round(price * FEE); }
}
