package com.projectzero.association.building;

/**
 * Modular rooms that an Association building tier can include (DESIGN-DOCUMENT.md §16c).
 * Future tiers add STORE, BUTCHERY, EXCHANGE, TRAINING, BRIEFING, RECORDS, MASTERS_OFFICE.
 */
public enum AssociationRoom {
    RECEPTION,
    QUEST_COUNTER,
    APPRAISAL,
    LOUNGE
    // Planned for higher civilization tiers (§16c):
    // STORE, BUTCHERY, EXCHANGE, TRAINING, BRIEFING, RECORDS, MASTERS_OFFICE
}
