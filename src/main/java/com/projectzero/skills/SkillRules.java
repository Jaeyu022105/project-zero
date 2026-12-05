package com.projectzero.skills;

/** Balance numbers for mana and the skills foundation (DESIGN-DOCUMENT.md §4). */
public final class SkillRules {
    private SkillRules() {}

    /** Number of active skill keybind slots (Z, X, C, V). */
    public static final int ACTIVE_SLOTS = 4;
    /** Skill presets (loadouts) a player can keep and swap between mid-fight. */
    public static final int PRESETS = 3;
    /** Ticks after a preset swap before skills can be cast: swapping is a choice, not free (0.5 s). */
    public static final int PRESET_SWAP_LOCK_TICKS = 10;
    /** Duration in ticks for the Shadow Step shadow-copy afterimage (~1 second). */
    public static final int SHADOW_AFTERIMAGE_TICKS = 20;
    /** Violet edge tint RGB for Shadow Step afterimages. */
    public static final int SHADOW_AFTERIMAGE_TINT = 0x6E2BB8;

    /** Base flat mana regenerated per second. */
    public static final double MANA_REGEN_BASE_PER_SECOND = 1.0;

    /** Additional mana regenerated per second as a fraction of max mana (2%). */
    public static final double MANA_REGEN_MAX_FRACTION_PER_SECOND = 0.02;

    public static double manaRegenPerSecond(int maxMana) {
        return MANA_REGEN_BASE_PER_SECOND + maxMana * MANA_REGEN_MAX_FRACTION_PER_SECOND;
    }

    // ---- Skill Points & Level-Gated Skill Upgrades (DESIGN-DOCUMENT.md §4) ----

    /** Player earns +1 Skill Point every 5 character levels (lvl 5, 10, 15, ...). */
    public static final int SKILL_POINT_LEVEL_INTERVAL = 5;
    /** Tier 1 = base learned; Tiers 2..5 = level-gated upgrades. */
    public static final int MAX_SKILL_TIER = 5;

    /** Minimum character level required to unlock upgrade {@code targetTier} (2..5). */
    public static int requiredLevelForTier(int targetTier) {
        return switch (targetTier) {
            case 2 -> 15;
            case 3 -> 30;
            case 4 -> 50;
            case 5 -> 75;
            default -> 1;
        };
    }

    /** Skill Point cost to upgrade a skill to {@code targetTier} (2..5). */
    public static int skillPointCostForTier(int targetTier) {
        return targetTier >= 4 ? 2 : 1;
    }

    /** Effectiveness / damage multiplier at {@code tier} (1.00 -> 1.12 -> 1.24 -> 1.36 -> 1.48). */
    public static double tierPowerMultiplier(int tier) {
        int clamped = Math.max(1, Math.min(MAX_SKILL_TIER, tier));
        return 1.0 + (clamped - 1) * 0.12;
    }

    /** Cooldown multiplier at {@code tier} (-8% per tier above 1: 1.00 -> 0.68). */
    public static double tierCooldownMultiplier(int tier) {
        int clamped = Math.max(1, Math.min(MAX_SKILL_TIER, tier));
        return Math.max(0.5, 1.0 - (clamped - 1) * 0.08);
    }

    /** Mana cost multiplier at {@code tier} (-5% per tier above 1: 1.00 -> 0.80). */
    public static double tierManaCostMultiplier(int tier) {
        int clamped = Math.max(1, Math.min(MAX_SKILL_TIER, tier));
        return Math.max(0.6, 1.0 - (clamped - 1) * 0.05);
    }
}
