package com.projectzero.association.npc;

/** Roles for Hunter Association staff NPCs (DESIGN-DOCUMENT.md §16c). */
public enum StaffRole {
    RECEPTIONIST("receptionist", "Receptionist"),
    QUEST_CLERK("quest_clerk", "Quest Clerk"),
    APPRAISER("appraiser", "Appraiser"),
    LOUNGE_HUNTER("lounge_hunter", "Hunter");

    public final String id;
    public final String displayName;

    StaffRole(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }
}
