package com.projectzero.worldgen.town;

import net.minecraft.world.level.GameRules;

import java.util.List;

/**
 * Tuning constants, gamerule, and original names for Frontier Towns (DESIGN-DOCUMENT.md §16a).
 */
public final class TownRules {
    private TownRules() {}

    /** When true (default), world creation builds a Frontier Town near spawn and starts new players in a shabby shed. */
    public static GameRules.Key<GameRules.BooleanValue> RULE_FRONTIER_START;

    public static void init() {
        if (RULE_FRONTIER_START == null) {
            RULE_FRONTIER_START = GameRules.register(
                    "projectzero:frontierStart",
                    GameRules.Category.SPAWNING,
                    GameRules.BooleanValue.create(true));
        }
    }

    /** Half-width of a Frontier Town footprint (diameter ~72 blocks, within 60..80). */
    public static final int TOWN_RADIUS = 36;
    /** Stone plaza radius around the central Awakening Stone formation. */
    public static final int PLAZA_RADIUS = 9;
    /** Worldgen structure_set spacing in chunks (rare). */
    public static final int WORLDGEN_SPACING_CHUNKS = 96;

    /** Outward search radius from vanilla world spawn when choosing a site for the Tier 1 spawn town. */
    public static final int SPAWN_SEARCH_RADIUS = 1500;
    /** Step size (blocks) for the spiral search around world spawn. */
    public static final int SPAWN_SEARCH_STEP = 64;
    /** Maximum terrain height difference across sample points to count as flat-ish (legacy v1). */
    public static final int FLATNESS_MAX_DELTA = 6;
    /** Minimum Y above sea level for a dry inland frontier town. */
    public static final int MIN_SURFACE_Y = 63;
    /**
     * Maximum Y so towns never spawn on sky islands or mountain peaks. Raised from 128 on 2026-12-20: the scaled-up
     * terrain lifts much of the plains, forest and savanna to y 130-170, and seed 42 had almost no town sites left.
     */
    public static final int MAX_SURFACE_Y = 176;

    /** Number of shabby starter sheds per Frontier Town. */
    public static final int SHED_COUNT = 3;
    /** Number of plain two-room houses per Frontier Town (legacy v1). */
    public static final int HOUSE_COUNT = 5;
    /** Number of ambient townsfolk spawned per Frontier Town (legacy v1). */
    public static final int TOWNSFOLK_COUNT = 5;

    /** Dawn-twilight time of day set on a brand-new world so players wake in low dawn light. */
    public static final long FIRST_JOIN_DAWN_TIME = 23200L;

    /** Default reach radii for story REACH place tokens. */
    public static final double REACH_TOWN_RADIUS = 100.0;
    public static final double REACH_SHED_RADIUS = 4.5;
    public static final double REACH_AWAKENING_STONE_RADIUS = 4.5;

    /** Names of the third continent's temple towns (our own, like the rest). */
    private static final List<String> TEMPLE_TOWN_NAMES = List.of(
            "Nine Bells", "Jadewater", "High Lantern", "Cloudgate", "Quiet Ladder", "Redleaf Court", "Cranesrest",
            "Mistbell", "Old Cedar Gate", "Stillwater Steps", "White Heron", "Pinewind", "Peachbank", "Lotus Ferry",
            "Thousand Steps", "Paper Moon", "Incense Hill", "Kitesfall", "Bamboo Ford", "Morning Drum", "Snowbell",
            "Dragon's Rest", "Silkmere", "Tea Hollow", "Silver Carp", "Windprayer", "Lantern Bend", "Ricegold");

    /** Names of the fourth continent's island towns (our own too). */
    private static final List<String> NORDIC_TOWN_NAMES = List.of(
            "Gullwick", "Tarholm", "Greyness", "Keelhaven", "Stormhythe", "Ravnsund", "Blackstrand", "Whaleback",
            "Ashfirth", "Oarsrest", "Hollowvik", "Birkenes", "Saltbeard", "Longwake", "Netherholm", "Frostkeel",
            "Skerrygate", "Emberwick", "Driftmoor", "Sundalen", "Hammersund", "Selkie Bay", "Rimehaven", "Tidewarden",
            "Farhelm", "Cinderness", "Nine Oars", "Wolfsund");

    /** The names towns of this continent are given. */
    public static List<String> names(com.projectzero.worldgen.continent.Continent continent) {
        return continent.number() == 4 ? NORDIC_TOWN_NAMES : continent.number() == 3 ? TEMPLE_TOWN_NAMES : TOWN_NAMES;
    }

    /** Original Project Zero Frontier Town names (never copied from any existing game or book). */
    public static final List<String> TOWN_NAMES = List.of(
            "Ashwick Hollow",
            "Fennmoor Cross",
            "Lowmarch",
            "Saltbridge",
            "Greyfen",
            "Brambleford",
            "Millreach",
            "Duskwater",
            "Reedhaven",
            "Cairnwell",
            "Mirewatch",
            "Thornford",
            "Alderbrook",
            "Siltmere"
    );
}
