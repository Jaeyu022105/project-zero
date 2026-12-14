package com.projectzero.lairs;

import com.projectzero.gates.GateSize;

/**
 * Single authoritative table of arena sizes by class (DESIGN-DOCUMENT.md §26e, §16i part 4):
 * <ul>
 *     <li>{@link ArenaClass#DUNGEON_BOSS_CAVERN}: diameter small 32, medium 40, large 48 blocks
 *         (never less than 6× boss height; ceiling height at least 2.5× boss height).</li>
 *     <li>{@link ArenaClass#BIOME_LORD} (open): radius 30–60, default 32 (Houzhan open stretch stays 48).</li>
 *     <li>{@link ArenaClass#MYTHIC_GIANT} (open): Monolith Giant 80, Skyridge Colossus 100.</li>
 *     <li>{@link ArenaClass#WORLD_BOSS} (open): radius 80–150, default 120 ({@code TODO(world-bosses)}).</li>
 * </ul>
 */
public final class ArenaRules {
    private ArenaRules() {}

    public enum ArenaClass {
        DUNGEON_BOSS_CAVERN,
        BIOME_LORD,
        MYTHIC_GIANT,
        WORLD_BOSS
    }

    // ---- DUNGEON_BOSS_CAVERN (diameters by gate size) ----
    public static final int DUNGEON_BOSS_DIAMETER_SMALL = 32;
    public static final int DUNGEON_BOSS_DIAMETER_MEDIUM = 40;
    public static final int DUNGEON_BOSS_DIAMETER_LARGE = 48;
    public static final float DUNGEON_BOSS_MIN_DIAMETER_PER_HEIGHT = 6.0F;
    public static final float DUNGEON_BOSS_MIN_HEIGHT_PER_HEIGHT = 2.5F;
    /** Tallest gate boss height currently accommodated inside standard gate boss caverns (~5.5 blocks). */
    public static final float DEFAULT_DUNGEON_BOSS_HEIGHT = 5.5F;

    // ---- BIOME_LORD (open arena radii) ----
    public static final double BIOME_LORD_MIN_RADIUS = 30.0;
    public static final double BIOME_LORD_MAX_RADIUS = 60.0;
    public static final double BIOME_LORD_DEFAULT_RADIUS = 32.0;
    /** Houzhan's open Pillar Way stretch stays 48 blocks (§26e). */
    public static final double HOUZHAN_OPEN_RADIUS = 48.0;
    /** Mistfall Cave's enclosed interior stays 20-block radius (40 across; Houzhan smashes out to 48 open stretch). */
    public static final int MISTFALL_CAVE_INTERIOR_RADIUS = 20;

    // ---- MYTHIC_GIANT (open arena radii) ----
    public static final double MONOLITH_GIANT_RADIUS = 80.0;
    public static final double SKYRIDGE_COLOSSUS_RADIUS = 100.0;

    // ---- WORLD_BOSS (open arena radii; TODO(world-bosses): wire Varghast, Coil, Glasswing, Nithrak, Trimaw) ----
    public static final double WORLD_BOSS_MIN_RADIUS = 80.0;
    public static final double WORLD_BOSS_MAX_RADIUS = 150.0;
    public static final double WORLD_BOSS_DEFAULT_RADIUS = 120.0;

    // ---- Shared open-arena reset grace (§23a) ----
    public static final int OPEN_ARENA_RESET_GRACE_TICKS = 200; // 10 seconds

    /**
     * Returns the boss cavern diameter (blocks across) for a gate of {@code size} and a boss of
     * {@code bossHeight} blocks: small 32, medium 40, large 48, and never less than 6× boss height.
     */
    public static int dungeonBossDiameter(GateSize size, float bossHeight) {
        int base = switch (size) {
            case SMALL -> DUNGEON_BOSS_DIAMETER_SMALL;
            case MEDIUM -> DUNGEON_BOSS_DIAMETER_MEDIUM;
            case LARGE -> DUNGEON_BOSS_DIAMETER_LARGE;
        };
        int byBoss = (int) Math.ceil(Math.max(1.0F, bossHeight) * DUNGEON_BOSS_MIN_DIAMETER_PER_HEIGHT);
        return Math.max(base, byBoss);
    }

    /** Semi-axis radius (half of {@link #dungeonBossDiameter}) for cavern carving. */
    public static int dungeonBossRadius(GateSize size, float bossHeight) {
        return (dungeonBossDiameter(size, bossHeight) + 1) / 2;
    }

    /** Ceiling height for a dungeon boss cavern: scales cleanly with size and is always >= 2.5× boss height. */
    public static int dungeonBossHeight(GateSize size, float bossHeight) {
        int base = switch (size) {
            case SMALL -> 18;
            case MEDIUM -> 22;
            case LARGE -> 26;
        };
        int byBoss = (int) Math.ceil(Math.max(1.0F, bossHeight) * DUNGEON_BOSS_MIN_HEIGHT_PER_HEIGHT);
        return Math.max(base, byBoss);
    }

    /** Default open-arena radius for an {@link ArenaClass}. */
    public static double defaultRadius(ArenaClass arenaClass) {
        return switch (arenaClass) {
            case DUNGEON_BOSS_CAVERN -> DUNGEON_BOSS_DIAMETER_MEDIUM / 2.0;
            case BIOME_LORD -> BIOME_LORD_DEFAULT_RADIUS;
            case MYTHIC_GIANT -> MONOLITH_GIANT_RADIUS;
            case WORLD_BOSS -> WORLD_BOSS_DEFAULT_RADIUS; // TODO(world-bosses)
        };
    }

    /** Minimum cleared ground radius for a lair generator (at least 70% of the arena radius). */
    public static int minClearedGroundRadius(double arenaRadius) {
        return (int) Math.ceil(arenaRadius * 0.70);
    }
}
