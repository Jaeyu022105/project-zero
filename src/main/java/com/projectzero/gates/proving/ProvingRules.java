package com.projectzero.gates.proving;

import com.projectzero.association.HunterRank;
import com.projectzero.standing.StandingBand;

/**
 * Tuning knobs for the solo Proving Gate job trial (DESIGN-DOCUMENT.md §5, §24b).
 */
public final class ProvingRules {
    private ProvingRules() {}

    /** Marks fee charged by the Association receptionist to open a Proving Gate. */
    public static final long FEE = 1000L;

    /** Minimum hunter rank required to request the Proving Gate. */
    public static final HunterRank MIN_RANK = HunterRank.C;

    /** Minimum Association standing band required to request the Proving Gate. */
    public static final StandingBand MIN_STANDING = StandingBand.FRIENDLY;

    /** Cooldown between Proving Gate attempts per player: 1 in-game week (7 days = 168,000 ticks). */
    public static final long COOLDOWN_TICKS = 7L * 24_000L;

    /** Number of sequential health bars on the Proving Shade (via FloorBossController). */
    public static final int SHADE_BARS = 2;

    /** Base health of the Proving Shade scaled to the challenger's player level (not gate rank). */
    public static double shadeMaxHealth(int playerLevel) {
        int lv = Math.max(1, playerLevel);
        return 90.0 + lv * 4.5;
    }

    /** Base attack damage of the Proving Shade scaled to the challenger's player level. */
    public static double shadeAttackDamage(int playerLevel) {
        int lv = Math.max(1, playerLevel);
        return 5.0 + lv * 0.28;
    }

    /** Armor scaling for the Proving Shade by player level. */
    public static double shadeArmor(int playerLevel) {
        return Math.min(18.0, 4.0 + playerLevel * 0.22);
    }
}
