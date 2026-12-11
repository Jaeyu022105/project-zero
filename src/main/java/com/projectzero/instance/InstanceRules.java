package com.projectzero.instance;

/**
 * Tunable constants for instanced-dimension sealing, break guards, red-world caps,
 * and the void/out-of-bounds safety net (DESIGN-DOCUMENT.md §14).
 */
public final class InstanceRules {
    private InstanceRules() {}

    /** How many blocks below an instance's minimum Y before the void safety net rescues the player. */
    public static final int VOID_FALL_MARGIN = 4;

    /** Horizontal / upper tolerance (blocks) outside instance bounds before safety-net rescue triggers. */
    public static final int OUT_OF_BOUNDS_MARGIN = 2;

    /** How often (ticks) the safety net runs routine bounds checks per player inside an instance dimension. */
    public static final int SAFETY_CHECK_INTERVAL_TICKS = 5;

    /** Red Gate world solid floor depth below lagoon water Y. */
    public static final int RED_WORLD_FLOOR_DEPTH = 6;

    /** Red Gate world invisible ceiling height above lagoon water Y (clears the tallest floating ruins at +48). */
    public static final int RED_WORLD_CEILING_OFFSET = 54;

    /** Red Gate world player build-height cap above lagoon water Y (just above tallest ruin). */
    public static final int RED_WORLD_BUILD_HEIGHT_CAP_OFFSET = 50;

    /** Maximum number of leak coordinates printed in chat by {@code /pz instance audit}. */
    public static final int AUDIT_MAX_REPORTED_LEAKS = 20;

    /** Maximum BFS cells visited by {@code /pz instance audit} to keep server ticks safe on huge instances. */
    public static final int AUDIT_MAX_VOLUME_CELLS = 16_000_000;
}
