package com.projectzero.companions;

public enum CompanionKind {
    SUMMON,
    PET,
    /** One of the three hidden guardians (DESIGN-DOCUMENT §28c); one holder on the whole server. */
    GUARDIAN;

    public static CompanionKind byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : SUMMON;
    }
}
