package com.projectzero.association.npc;

/** Roles for Hunter Association staff NPCs (DESIGN-DOCUMENT.md §16c). */
public enum StaffRole {
    RECEPTIONIST("receptionist", "Receptionist"),
    QUEST_CLERK("quest_clerk", "Quest Clerk"),
    APPRAISER("appraiser", "Appraiser"),
    LOUNGE_HUNTER("lounge_hunter", "Hunter"),
    /** Staff of the bigger halls (HallFloors, HallServices). */
    STOREKEEPER("storekeeper", "Storekeeper"),
    EXCHANGE_CLERK("exchange_clerk", "Exchange Clerk"),
    BUTCHER("butcher", "Butcher"),
    TRAINER("trainer", "Trainer"),
    BRIEFING_OFFICER("briefing_officer", "Briefing Officer"),
    ARCHIVIST("archivist", "Archivist"),
    MASTER("master", "Association Master");

    public final String id;
    public final String displayName;

    StaffRole(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    /** Works only in the halls of Tier 2 towns and up. */
    public boolean bigHall() {
        return ordinal() >= STOREKEEPER.ordinal();
    }

    public static StaffRole byId(String id) {
        for (StaffRole r : values()) if (r.id.equals(id)) return r;
        return LOUNGE_HUNTER;
    }
}
