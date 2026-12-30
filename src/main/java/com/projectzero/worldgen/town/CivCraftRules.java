package com.projectzero.worldgen.town;

import com.projectzero.equipment.AccessoryData;

/** Prices and lengths of the crafts only one civilization knows. Starting values, to be tuned with the economy. */
public final class CivCraftRules {
    private CivCraftRules() {}

    public static final long OATH_PRICE = 450;
    public static final long MONK_PRICE = 180;
    /** One Minecraft day. */
    public static final int MONK_TICKS = 24000;

    private static final long[] RETUNE = {90, 160, 300, 600, 1200, 2500};
    /** New stats, or a new special line, for a piece of this rank and rarity. */
    public static long retunePrice(AccessoryData d) { return RETUNE[d.rank().ordinal()] * (2 + d.rarity().ordinal()) / 2; }

    /** Carving a rune one step deeper; each step costs about twice the last. */
    public static long runePrice(int toLevel) { return 260L << Math.max(0, Math.min(6, toLevel - 1)); }
}
