package com.projectzero.association.building;

import java.util.List;

/**
 * Hunter Association building tiers growing with civilization tier (DESIGN-DOCUMENT.md §16c).
 * Each tier declares its room set so higher tiers add wings/storeys without rewriting the core builder.
 */
public enum AssociationTier {
    FRONTIER_OFFICE("Frontier Office", 23, 17, 16, List.of(
            AssociationRoom.RECEPTION,
            AssociationRoom.QUEST_COUNTER,
            AssociationRoom.APPRAISAL,
            AssociationRoom.LOUNGE
    )),
    MARKET_HALL("Market Hall", 23, 17, 20, List.of(
            AssociationRoom.RECEPTION,
            AssociationRoom.QUEST_COUNTER,
            AssociationRoom.APPRAISAL,
            AssociationRoom.LOUNGE,
            AssociationRoom.STORE,
            AssociationRoom.EXCHANGE
    )),
    CITY_HALL("City Hall", 23, 17, 22, List.of(
            AssociationRoom.RECEPTION,
            AssociationRoom.QUEST_COUNTER,
            AssociationRoom.APPRAISAL,
            AssociationRoom.LOUNGE,
            AssociationRoom.STORE,
            AssociationRoom.EXCHANGE,
            AssociationRoom.BUTCHERY,
            AssociationRoom.TRAINING,
            AssociationRoom.BRIEFING
    )),
    GRAND_HEADQUARTERS("Grand Headquarters", 23, 17, 26, List.of(
            AssociationRoom.RECEPTION,
            AssociationRoom.QUEST_COUNTER,
            AssociationRoom.APPRAISAL,
            AssociationRoom.LOUNGE,
            AssociationRoom.STORE,
            AssociationRoom.EXCHANGE,
            AssociationRoom.BUTCHERY,
            AssociationRoom.TRAINING,
            AssociationRoom.BRIEFING,
            AssociationRoom.RECORDS,
            AssociationRoom.MASTERS_OFFICE
    ));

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

    public static AssociationTier forCivTier(int civTier) {
        return switch (civTier) {
            case 2 -> MARKET_HALL;
            case 3 -> CITY_HALL;
            case 4 -> GRAND_HEADQUARTERS;
            default -> FRONTIER_OFFICE;
        };
    }
}
