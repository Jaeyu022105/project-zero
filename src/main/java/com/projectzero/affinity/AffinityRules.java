package com.projectzero.affinity;

/**
 * Balance numbers for Affinity 2.0 multipliers, elemental ailments, weapon oils, and Hunter's Notes
 * (DESIGN-DOCUMENT.md §22b).
 */
public final class AffinityRules {
    private AffinityRules() {}

    // Multipliers (§22b additive clamped formula).
    public static final float WEAK_BONUS = 0.5F;
    public static final float RESIST_CUT = 0.4F;
    public static final float IMMUNE_CUT = 0.75F;
    public static final float MIN_MULT = 0.25F;
    public static final float MAX_MULT = 2.0F;

    // Elemental ailments.
    public static final int BURN_SECONDS = 4;
    public static final int CHILL_TICKS = 100;
    /** Chill hits within window needed to trigger a 1-second Freeze stagger on mobs. */
    public static final int CHILL_STACKS_TO_FREEZE = 3;
    public static final int FREEZE_STAGGER_TICKS = 20;
    public static final double SHOCK_JUMP_RADIUS = 5.0;
    public static final float SHOCK_JUMP_DAMAGE = 3.0F;
    public static final int CURSE_TICKS = 120;
    public static final float CURSE_HEAL_MULT = 0.5F;
    public static final double DRAIN_MANA_AMOUNT = 10.0;
    public static final int POISON_TICKS = 100;
    public static final int POISON_MAX_AMP = 2;

    // Weapon oil coatings.
    public static final int OIL_DURATION_TICKS = 3600; // 3 minutes

    // Hunter's Notes bestiary.
    public static final int KILLS_TO_UNLOCK_NOTES = 5;
}
