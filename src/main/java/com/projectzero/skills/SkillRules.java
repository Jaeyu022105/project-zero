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
}
