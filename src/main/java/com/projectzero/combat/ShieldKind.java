package com.projectzero.combat;

/**
 * The four shield archetypes with distinct parry, block, projectile, mobility, and bash trade-offs
 * (DESIGN-DOCUMENT.md §12b). Vanilla {@code minecraft:shield} maps to {@link #ROUND}.
 */
public enum ShieldKind {
    BUCKLER("buckler", "Buckler"),
    ROUND("round_shield", "Round Shield"),
    KITE("kite_shield", "Kite Shield"),
    TOWER("tower_shield", "Tower Shield");

    public final String id;
    public final String displayName;

    ShieldKind(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }
}
