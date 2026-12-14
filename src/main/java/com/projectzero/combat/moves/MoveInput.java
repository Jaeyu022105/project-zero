package com.projectzero.combat.moves;

/**
 * Player melee attack input categories resolved against a weapon class's {@link MoveSet}
 * (DESIGN-DOCUMENT.md §26a, Task 3).
 */
public enum MoveInput {
    LIGHT,
    HEAVY,
    CHARGED_HEAVY,
    RUNNING,
    JUMPING,
    PLUNGE;

    public static MoveInput byOrdinal(int ord) {
        MoveInput[] vals = values();
        return ord >= 0 && ord < vals.length ? vals[ord] : LIGHT;
    }
}
