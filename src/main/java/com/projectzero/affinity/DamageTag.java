package com.projectzero.affinity;

import com.projectzero.combat.WeaponClass;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Unified physical damage types and elements for Affinity 2.0 (DESIGN-DOCUMENT.md §22b).
 */
public enum DamageTag {
    // Physical split
    SLASH(false),
    PIERCE(false),
    BLUNT(false),
    // Elements
    SUN(true),
    FROST(true),
    STORM(true),
    HEX(true),
    SOUL(true),
    BLIGHT(true),
    /** Pure mana (MAGIC-COMBAT-PLAN §6a, owner-approved): neutral, no ailment; a few mobs resist or fear it. */
    ARCANE(true);

    private final boolean elemental;

    DamageTag(boolean elemental) {
        this.elemental = elemental;
    }

    public boolean isElemental() {
        return elemental;
    }

    public boolean isPhysical() {
        return !elemental;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static @Nullable DamageTag byName(String raw) {
        if (raw == null || raw.isBlank()) return null;
        for (DamageTag t : values()) {
            if (t.name().equalsIgnoreCase(raw)) return t;
        }
        return null;
    }

    /** Maps a {@link WeaponClass} to its physical damage type (§22b). */
    public static DamageTag physicalFor(@Nullable WeaponClass wc) {
        if (wc == null) return BLUNT;
        return switch (wc) {
            case SHORT_SWORD, LONGSWORD, GREATSWORD, CURVED_BLADE, KATANA, AXE, GREAT_AXE, SCYTHE, WHIP -> SLASH;
            case DAGGER, TWIN_DAGGERS, SPEAR, RAPIER -> PIERCE;
            case FIST, HAMMER, MACE, GAUNTLET, STAFF, WAND, TOOL, IMPROVISED -> BLUNT;
        };
    }
}
