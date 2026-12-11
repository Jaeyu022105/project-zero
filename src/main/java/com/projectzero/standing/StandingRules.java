package com.projectzero.standing;

import com.projectzero.association.HunterRank;

/**
 * All tunable numbers for faction standing, band price multipliers, daily caps,
 * penalties, and the Grandmaster hook (DESIGN-DOCUMENT.md §22i, ROADMAP item 43).
 */
public final class StandingRules {
    private StandingRules() {}

    // ---- Clamp bounds & Grandmaster hook (ROADMAP 44) ----
    public static final int MIN_STANDING = -300;
    public static final int MAX_STANDING = 1000;
    /** Starting standing for every faction (Neutral). */
    public static final int STARTING_STANDING = 0;
    /** Hook for future Grandmaster paths (ROADMAP item 44). */
    public static final StandingBand GRANDMASTER_BAND = StandingBand.EXALTED;

    // ---- Shop price modifiers per band (a few % per band) ----
    /** Buy price multiplier (lower is cheaper). */
    public static double buyMultiplier(StandingBand band) {
        return switch (band) {
            case HOSTILE -> 1.25;
            case WARY -> 1.10;
            case NEUTRAL -> 1.00;
            case FRIENDLY -> 0.95;
            case HONORED -> 0.90;
            case REVERED -> 0.85;
            case EXALTED -> 0.80;
        };
    }

    /** Sell price multiplier (higher pays more Marks). */
    public static double sellMultiplier(StandingBand band) {
        return switch (band) {
            case HOSTILE -> 0.80;
            case WARY -> 0.90;
            case NEUTRAL -> 1.00;
            case FRIENDLY -> 1.05;
            case HONORED -> 1.10;
            case REVERED -> 1.15;
            case EXALTED -> 1.20;
        };
    }

    public static long buyPrice(long basePrice, StandingBand band) {
        return Math.max(1L, Math.round(basePrice * buyMultiplier(band)));
    }

    public static int sellPrice(int basePrice, StandingBand band) {
        if (basePrice <= 0) return 0;
        return Math.max(1, (int) Math.round(basePrice * sellMultiplier(band)));
    }

    // ---- Standing deltas ----
    /** Association standing earned when turning in a bounty (scales modestly with bounty rank). */
    public static int bountyStandingReward(HunterRank rank) {
        int ord = rank == null ? 0 : rank.ordinal();
        return 10 + ord * 4;
    }

    public static final int TRADE_BUY_GAIN = 2;
    public static final int TRADE_SELL_GAIN = 2;
    /** Maximum standing gained from trading per faction per Minecraft day (prevents trivial spam). */
    public static final int MAX_TRADE_GAIN_PER_DAY = 12;
    /** Maximum gifts accepted per faction per Minecraft day. */
    public static final int MAX_GIFTS_PER_DAY = 3;
    /** Standing gained when killing a hostile mob that is attacking a faction member. */
    public static final int COMBAT_ASSIST_GAIN = 10;
    /** Recent-attack memory window (ticks) linking a hostile mob to a faction member it hurt. */
    public static final long COMBAT_ASSIST_MEMORY_TICKS = 200L;

    // ---- Penalties ----
    /** Standing lost per hostile attack attempt on a faction NPC (aligned with SectRules.STANDING_ATTACK_PENALTY). */
    public static final int ATTACK_PENALTY = 15;
    /** Standing lost for looting/breaking a container near faction NPCs. */
    public static final int STEAL_PENALTY = 12;
    /** Debounce ticks between consecutive stealing penalties per faction (10 seconds). */
    public static final long STEAL_DEBOUNCE_TICKS = 200L;
    /** Horizontal radius within which a faction NPC notices container theft. */
    public static final double STEAL_DETECT_RADIUS = 16.0;
    /** Standing lost when failing a faction trial (e.g. Hanging Mist Sect trial). */
    public static final int TRIAL_FAIL_PENALTY = 6;
}
