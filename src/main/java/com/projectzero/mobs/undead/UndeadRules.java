package com.projectzero.mobs.undead;

/**
 * Numbers for the round 2 undead (C rank, DESIGN-DOCUMENT.md §22f): the Rime Husk (frozen dead of the Ice
 * Cathedral and Frozen Tomb gates) and the Salt-walker (dead crusted in salt, Salt Flats).
 */
public final class UndeadRules {
    private UndeadRules() {}

    // ---- Rime Husk ----
    public static final float HUSK_WIDTH = 0.7F;
    public static final float HUSK_HEIGHT = 2.0F;
    public static final double HUSK_HEALTH = 36.0;
    public static final double HUSK_ATTACK = 6.0;
    public static final double HUSK_ARMOR = 8.0;
    public static final double HUSK_SPEED = 0.24;
    /** Each landed blow adds this much freeze (powder-snow ticks) to the victim. */
    public static final int HUSK_FREEZE_PER_HIT = 70;
    /** Fire or Sun thaws the rime shell: no armor and slower for this long. */
    public static final int THAW_TICKS = 120;
    /** In the cold it knits its rime back: this much health every 40 ticks out of combat damage. */
    public static final float COLD_REGEN = 1.0F;
    /** Shatters when it dies: a burst of ice shards. */
    public static final double SHATTER_RADIUS = 2.5;
    public static final float SHATTER_DAMAGE = 3.0F;
    public static final int SHATTER_FREEZE = 100;

    // ---- Salt-walker ----
    public static final float SALT_WIDTH = 0.75F;
    public static final float SALT_HEIGHT = 1.95F;
    public static final double SALT_HEALTH = 34.0;
    public static final double SALT_ATTACK = 6.5;
    public static final double SALT_SPEED_CRUSTED = 0.2;
    public static final double SALT_SPEED_BARE = 0.3;
    /** The crust soaks hits before the body does. */
    public static final float CRUST_POINTS = 24F;
    /** Of a hit on the crust, this share still reaches the body (Blunt cracks it twice as fast). */
    public static final float CRUST_BLEED = 0.25F;
    /** Water and rain dissolve the crust: this many points every 10 ticks. */
    public static final float CRUST_DISSOLVE = 1.0F;
    /** Bare of crust it is fast but frail. */
    public static final float BARE_DAMAGE_MULT = 1.5F;
    /** Its blows leave a salt thirst (Hunger). */
    public static final int THIRST_TICKS = 120;
}
