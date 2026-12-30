package com.projectzero.lairs;

/**
 * Shared balance and geometry constants for overworld biome-lord and mythical-beast lairs
 * (DESIGN-DOCUMENT.md §22d). World bosses live in lairs and are never dungeon/gate bosses.
 */
public final class LairRules {
    private LairRules() {}

    /** Distance at which a lair heart first spawns its lord when a player approaches. */
    public static final double SPAWN_TRIGGER_RADIUS = 32.0;

    /** Default arena radius around the lair heart (looked up from {@link ArenaRules}). */
    public static final double DEFAULT_ARENA_RADIUS = ArenaRules.BIOME_LORD_DEFAULT_RADIUS;

    /** Respawn delay after a lord is killed (3 in-game days = 72000 ticks). */
    public static final long RESPAWN_DELAY_TICKS = 72000L;

    /** Server tick cadence for lair heart checks. */
    public static final int HEART_TICK_INTERVAL = 10;

    /** Checks in a row without finding the lord before it counts as gone (20 s). */
    public static final int MISSING_CHECKS = 40;
}
