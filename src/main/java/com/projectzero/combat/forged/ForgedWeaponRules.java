package com.projectzero.combat.forged;

/**
 * Numbers of the monster-forged weapons (DESIGN-DOCUMENT.md §18a). Each trait repeats how the monster it comes from
 * fights. Averaged over a normal fight a trait is worth 10 to 20% damage, so skill with it matters and rank still
 * matters more.
 */
public final class ForgedWeaponRules {
    private ForgedWeaponRules() {}

    /** Gnawtooth: every fourth bite on the same enemy sinks in. About +15% if you never switch target. */
    public static final int GNAW_HITS = 4;
    public static final float GNAW_MULT = 1.6F;
    /** Ticks without a bite before the count starts again. */
    public static final int GNAW_MEMORY_TICKS = 60;

    /** Tuskbreaker: the running blow is a charge. Only that one move, so it is an opener, not a habit. */
    public static final float CHARGE_MULT = 1.35F;
    public static final double CHARGE_POISE = 10.0;

    /** Lineholder: keep them at the point. Reach is 4.6, so this is the outer third of it. */
    public static final double LINE_MIN_DISTANCE = 3.0;
    public static final float LINE_MULT = 1.2F;

    /** Oathkeeper: the first blow of a duel, against an enemy nobody has hurt yet. */
    public static final float SALUTE_MULT = 1.5F;
    public static final float SALUTE_HEALTH = 0.99F;

    /** Rimefang: every third thrust chills. Three chills in five seconds freeze, so freezing takes a full assault. */
    public static final int CHILL_EVERY = 3;
    public static final int CHILL_MEMORY_TICKS = 60;

    /** Ravager's Cleaver: grows from nothing at half health to this at the brink of death. */
    public static final float RAGE_BELOW_HEALTH = 0.5F;
    public static final float RAGE_MAX_BONUS = 0.4F;

    /** Mirereap: gives back a little of what it takes, never more than a heart and a half a second. */
    public static final float REGROW_SHARE = 0.08F;
    public static final float REGROW_MAX = 3.0F;
    public static final int REGROW_COOLDOWN_TICKS = 20;

    /** Duskveil: vanish (roll) and strike from the dark. One strike per roll. */
    public static final int VEIL_TICKS = 30;
    public static final float VEIL_MULT = 1.5F;
}
