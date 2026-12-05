package com.projectzero.mobs.slime;

/**
 * Balance, hitbox, core-aiming, and split constants for Slimes with Cores (DESIGN-DOCUMENT.md §22f).
 */
public final class SlimeRules {
    private SlimeRules() {}

    /** Maximum split tier on initial spawn: 2 (large) -> 1 (medium) -> 0 (small). Max 2 splits total. */
    public static final int MAX_SPLIT_TIER = 2;

    /** Real creature dimensions per split tier (width and height are equal cubes). */
    public static float sizeForTier(int tier) {
        return switch (Math.max(0, Math.min(MAX_SPLIT_TIER, tier))) {
            case 2 -> 1.40F;
            case 1 -> 0.95F;
            default -> 0.55F;
        };
    }

    /** Health multiplier by split tier. */
    public static double healthScaleForTier(int tier) {
        return switch (Math.max(0, Math.min(MAX_SPLIT_TIER, tier))) {
            case 2 -> 1.00;
            case 1 -> 0.55;
            default -> 0.30;
        };
    }

    /** Attack multiplier by split tier. */
    public static double attackScaleForTier(int tier) {
        return switch (Math.max(0, Math.min(MAX_SPLIT_TIER, tier))) {
            case 2 -> 1.00;
            case 1 -> 0.72;
            default -> 0.50;
        };
    }

    /** Moving core orbit radius as a fraction of current body width. */
    public static final float CORE_ORBIT_FRACTION = 0.22F;
    /** Core hitbox radius as a fraction of current body width, plus flat player-aim forgiveness. */
    public static final float CORE_HIT_FRACTION = 0.34F;
    public static final double CORE_AIM_FORGIVENESS = 0.26;

    /** Damage multiplier when a Blunt hit misses the moving core. */
    public static final float BLUNT_MISS_MULTIPLIER = 0.25F;
    /** Damage multiplier for Slash/Pierce hits (which split instead of hurting much). */
    public static final float SLASH_PIERCE_MULTIPLIER = 0.25F;
    /** Minimum raw damage to trigger a split on Slash/Pierce (or Mana Slime Physical). */
    public static final float SPLIT_MIN_DAMAGE = 1.5F;
    /** Brief grace period (ticks) after spawning from a split so one sweep cannot double-split. */
    public static final int SPLIT_GRACE_TICKS = 12;

    /** Mana Slime: extra damage multiplier when popped by Storm. */
    public static final float MANA_STORM_POP_MULTIPLIER = 1.65F;

    /** Sulfur Slime: no-block-damage burst radius & damage when burned or hit by Sun. */
    public static final float SULFUR_BURST_RADIUS = 2.8F;
    public static final float SULFUR_BURST_DAMAGE = 7.0F;

    /** Brine Slime: brief slick-footing duration (ticks) and slide push. */
    public static final int BRINE_SLIP_TICKS = 45;
    public static final double BRINE_SLIDE_IMPULSE = 0.38;

    /** Bog Slime: sticky slowness duration (ticks) and amplifier. */
    public static final int BOG_SLOW_TICKS = 60;
    public static final int BOG_SLOW_AMPLIFIER = 1;
}
