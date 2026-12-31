package com.projectzero.sudden;

import com.projectzero.gates.GateSize;

/** The kinds of Sudden Quest the System springs on a hunter (DESIGN-DOCUMENT.md §51b). */
public enum SuddenKind {
    /** Something out in the wild means the hunter harm: put all of it down. */
    AMBUSH("ambush", 1, 180),
    /** Inside a gate: fell its boss before the clock runs out. */
    SWIFT("swift", 1, 0),
    /** Inside a gate: kill a number of monsters before the clock runs out. */
    CULL("cull", 1, 240),
    /** Inside a gate: fell its boss without ever dropping below a third of your health. */
    UNBROKEN("unbroken", 2, 1500),
    /** A gate has broken nearby: help to hold the line. */
    HOLD("hold", 2, 420),
    /** Hired hunters have turned on the one who pays them. */
    BETRAYED("betrayed", 2, 300);

    public final String id;
    /** Stat points for finishing it. */
    public final int points;
    public final int seconds;

    SuddenKind(String id, int points, int seconds) {
        this.id = id;
        this.points = points;
        this.seconds = seconds;
    }

    /** SWIFT gets longer for bigger places. */
    int secondsFor(GateSize size) {
        return this != SWIFT ? seconds : switch (size) { case SMALL -> 420; case MEDIUM -> 600; case LARGE -> 840; };
    }

    /** The boss is what counts, so there is one thing to do and not a number. */
    public boolean boss() { return this == SWIFT || this == UNBROKEN; }

    public static SuddenKind byOrdinal(int i) { return i >= 0 && i < values().length ? values()[i] : null; }
}
