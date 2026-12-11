package com.projectzero.npc.moments;

import java.util.Locale;

/**
 * Physical world perch shapes + surrounding context scanned within 12 blocks by {@link PerchFinder}
 * so NPCs perform Life Moments grounded in the real blocks around them (DESIGN-DOCUMENT.md §16b, §22i).
 */
public enum PerchType {
    /** A log, fence, wall top, stair edge, or half-slab at sitting height with open air in front. */
    LOG_OR_FENCE("log_or_fence"),
    /** A ledge, balcony, stair, or roof edge with a >= 2-block drop directly in front. */
    LEDGE_DROP("ledge_drop"),
    /** A dock, bridge, pier, or riverbank block directly beside or over water. */
    WATER_EDGE("water_edge"),
    /** A tree trunk or solid >= 2-block wall immediately behind a clear standing spot. */
    TREE_OR_WALL("tree_or_wall"),
    /** An open grassy or mossy patch under the sky with room to lie down. */
    OPEN_GRASS("open_grass"),
    /** A hay bale with a clear resting spot beside it. */
    HAYSTACK("haystack"),
    /** A stone/brick rim directly adjacent to a water-filled well shaft. */
    WELL_RIM("well_rim"),
    /** A stair or wooden slab bench indoors or outdoors (supports paired chats). */
    BENCH_OR_SEAT("bench_or_seat"),
    /** Near a campfire, fireplace, furnace, or tavern hearth. */
    HEARTH_OR_FIRE("hearth_or_fire"),
    /** A fence bordering farmland or crops (watching the farmer work). */
    FENCE_OVERLOOK("fence_overlook"),
    /** A wooden table (slab/fence/stairs cluster) inside or beside a tavern. */
    TAVERN_TABLE("tavern_table"),
    /** A fence post or pillar top/edge for Hanging Mist monks balancing or meditating. */
    FENCE_POST_HIGH("fence_post_high"),
    /** A sheltered standing spot beneath a solid overhang with open sky adjacent (watching rain). */
    OVERHANG("overhang"),
    /** Any flat walkable path, porch, or plaza block for standalone moments. */
    PATH_OR_ANY("path_or_any");

    private final String id;

    PerchType(String id) {
        this.id = id;
    }

    public String id() { return id; }

    public static PerchType byId(String raw) {
        if (raw == null || raw.isBlank()) return PATH_OR_ANY;
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (PerchType p : values()) {
            if (p.id.equals(norm)) return p;
        }
        return PATH_OR_ANY;
    }
}
