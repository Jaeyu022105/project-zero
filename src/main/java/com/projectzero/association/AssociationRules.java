package com.projectzero.association;

public final class AssociationRules {
    private AssociationRules() {}
    public static final long LICENSE_REISSUE_FEE = 250;
    public static int sellPrice(int base, HunterRank rank) { return Math.max(1, (int)Math.floor(base * rank.sellMultiplier())); }
}
