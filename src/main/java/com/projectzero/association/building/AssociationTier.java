package com.projectzero.association.building;

import java.util.List;

/**
 * Hunter Association building tiers growing with civilization tier (DESIGN-DOCUMENT.md §16c).
 * Each tier declares its room set so higher tiers can add rooms without rewriting the builder.
 */
public enum AssociationTier {
    FRONTIER_OFFICE("Frontier Office", 23, 17, 16, List.of(
            AssociationRoom.RECEPTION,
            AssociationRoom.QUEST_COUNTER,
            AssociationRoom.APPRAISAL,
            AssociationRoom.LOUNGE
    ));
    // Planned for higher civilization tiers (§16c):
    // TOWN_BRANCH (adds STORE, EXCHANGE)
    // CITY_HALL (adds BUTCHERY, TRAINING, BRIEFING)
    // GRAND_HEADQUARTERS (adds RECORDS, MASTERS_OFFICE)

    public final String displayName;
    public final int width;
    public final int depth;
    public final int height;
    public final List<AssociationRoom> rooms;

    AssociationTier(String displayName, int width, int depth, int height, List<AssociationRoom> rooms) {
        this.displayName = displayName;
        this.width = width;
        this.depth = depth;
        this.height = height;
        this.rooms = rooms;
    }
}
