package com.projectzero.myth;

/** Balance and cadence values shared by Continent 1 myth encounters (§33e). */
public final class MythRules {
    private MythRules() {}

    /** A wonder should only trust a hunter again after three full Minecraft days without an NPC kill. */
    public static final long GOOD_STANDING_NPC_KILL_COOLDOWN_TICKS = 3L * 24_000L;
    /** Hoardmaw is a rare bonus encounter, not a routine gate-room occupant. */
    public static final float HOARDMAW_GATE_CHANCE = 0.02F;
    /** Lumenhoof remains an exceptional dawn sighting. */
    public static final float LUMENHOOF_CHANCE = 0.0025F;
}
