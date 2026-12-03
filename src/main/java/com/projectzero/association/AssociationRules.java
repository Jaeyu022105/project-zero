package com.projectzero.association;

/**
 * Tuning constants for Hunter's Association services (DESIGN-DOCUMENT.md §16c).
 *
 * <p>Frontier Supplies reference pricing (an E-rank bounty pays ~80-100 Marks):
 * <ul>
 *   <li>4x Bread: 20 Marks (~0.2 E-rank bounty)</li>
 *   <li>3x Cooked Beef: 30 Marks (~0.3 E-rank bounty)</li>
 *   <li>16x Torches: 25 Marks (~0.25 E-rank bounty)</li>
 *   <li>16x Arrows: 35 Marks (~0.35 E-rank bounty)</li>
 *   <li>1x Splash Potion of Healing: 60 Marks (~0.6 E-rank bounty)</li>
 *   <li>4x Iron Ingots: 80 Marks (~1 E-rank bounty)</li>
 *   <li>1x Leather Satchel: 240 Marks (~3 E-rank bounties)</li>
 *   <li>1x Waypoint Stone (D-rank): 400 Marks (~4-5 E-rank bounties)</li>
 * </ul>
 */
public final class AssociationRules {
    private AssociationRules() {}

    public static final long LICENSE_REISSUE_FEE = 250;
    public static final double TRADE_MAX_DISTANCE = 6.0;
    public static final double TRADE_MAX_DISTANCE_SQR = TRADE_MAX_DISTANCE * TRADE_MAX_DISTANCE;
    public static final int BUY_SHIFT_COUNT = 5;

    public static int sellPrice(int base, HunterRank rank) {
        return Math.max(1, (int) Math.floor(base * rank.sellMultiplier()));
    }
}
