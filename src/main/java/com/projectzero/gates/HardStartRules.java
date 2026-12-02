package com.projectzero.gates;

import net.minecraft.util.Mth;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

/**
 * Tuning knobs for the "hard start" curve (DESIGN-DOCUMENT.md §2 "A hard start", §9).
 *
 * <p>Applies a linear multiplier across each {@link GateRank}'s level band: tougher at the bottom
 * of the band (so a fresh player entering an E-rank gate must parry, stagger, and grind) and
 * returning to {@code 1.0x} at the top of the band (matching the baseline tuning target).
 * Disabled completely when gamerule {@code projectzeroHardStart} is {@code false}.
 */
public final class HardStartRules {
    private HardStartRules() {}

    /** Gamerule toggling hard-start rank-band multipliers (default true). */
    public static final GameRules.Key<GameRules.BooleanValue> RULE_HARD_START =
            GameRules.register("projectzero:hardStart", GameRules.Category.MOBS,
                    GameRules.BooleanValue.create(true));

    // ---- Defaults at the bottom of a rank's level band (t = 0.0, e.g. E-rank Lv 1) ----
    /** Health multiplier at the bottom of a rank band (2.0x -> 40 HP E-rank zombie vs 20 HP baseline). */
    public static final double BOTTOM_HEALTH_MULT = 2.0;
    /** Damage multiplier at the bottom of a rank band (2.0x -> 6 dmg E-rank zombie kills a 20 HP Lv 1 player in 4 hits). */
    public static final double BOTTOM_DAMAGE_MULT = 2.0;
    /** Extra poise multiplier at the bottom of a rank band (1.5x -> encourages parrying over brute-force trading). */
    public static final double BOTTOM_POISE_MULT = 1.5;

    // ---- Defaults at the top of a rank's level band (t = 1.0, e.g. E-rank Lv 15) ----
    public static final double TOP_HEALTH_MULT = 1.0;
    public static final double TOP_DAMAGE_MULT = 1.0;
    public static final double TOP_POISE_MULT = 1.0;

    /** Forces class initialization so {@link #RULE_HARD_START} registers during mod setup. */
    public static void init() {}

    public static boolean isEnabled(Level level) {
        return level != null && level.getGameRules().getBoolean(RULE_HARD_START);
    }

    /** Normalized position within {@code rank}'s level band: 0.0 at minLevel, 1.0 at maxLevel. */
    public static double bandProgress(GateRank rank, int mobLevel) {
        int span = Math.max(1, rank.maxLevel() - rank.minLevel());
        return Mth.clamp((mobLevel - rank.minLevel()) / (double) span, 0.0, 1.0);
    }

    public static double healthMultiplier(GateRank rank, int mobLevel, boolean enabled) {
        if (!enabled) return 1.0;
        return Mth.lerp(bandProgress(rank, mobLevel), BOTTOM_HEALTH_MULT, TOP_HEALTH_MULT);
    }

    public static double damageMultiplier(GateRank rank, int mobLevel, boolean enabled) {
        if (!enabled) return 1.0;
        return Mth.lerp(bandProgress(rank, mobLevel), BOTTOM_DAMAGE_MULT, TOP_DAMAGE_MULT);
    }

    public static double poiseMultiplier(GateRank rank, int mobLevel, boolean enabled) {
        if (!enabled) return 1.0;
        return Mth.lerp(bandProgress(rank, mobLevel), BOTTOM_POISE_MULT, TOP_POISE_MULT);
    }
}
