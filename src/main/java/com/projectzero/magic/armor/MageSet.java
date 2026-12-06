package com.projectzero.magic.armor;

import com.projectzero.magic.MagicElement;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Mage robe sets (MAGIC-COMBAT-PLAN §10h). Structure inspired by the Wizards mod (generalist and
 * school sets, an upgraded tier) and Iron's Spells 'n Spellbooks (a base set converted into school
 * sets, mana and spell resistance on every piece); names, looks and numbers are our own.
 * The ordinal is saved on item stacks: append only.
 */
public enum MageSet {
    HEDGE(null, 0x8A7B63, 0xB9A27A),
    APPRENTICE(null, 0x6F6A80, 0xC9C2E0),
    ARCANE(MagicElement.ARCANE, 0x23305E, 0x7FD8FF),
    SUN(MagicElement.SUN, 0x8E1F1A, 0xF2B33D),
    FROST(MagicElement.FROST, 0xC9DDEB, 0x6FB8F0),
    STORM(MagicElement.STORM, 0x3A3D44, 0xF4F0A8),
    HEX(MagicElement.HEX, 0x2B1A38, 0xB06CFF),
    SOUL(MagicElement.SOUL, 0xD6EDE8, 0x3FE0C5),
    BLIGHT(MagicElement.BLIGHT, 0x3F5A2A, 0xA7D65A),
    GEOMANCY(MagicElement.GEOMANCY, 0x6B5236, 0xD0B07A);

    /** The school this set favours, or null for Hedge-mage and Apprentice robes. */
    public final @Nullable MagicElement element;
    /** Default cloth colour (the dye a fresh piece carries) and the trim colour. */
    public final int cloth, trim;

    MageSet(@Nullable MagicElement element, int cloth, int trim) {
        this.element = element;
        this.cloth = cloth;
        this.trim = trim;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isSchool() {
        return element != null;
    }

    public static MageSet byId(int ordinal) {
        MageSet[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : APPRENTICE;
    }

    public static @Nullable MageSet byName(String raw) {
        for (MageSet s : values()) if (s.id().equalsIgnoreCase(raw)) return s;
        return null;
    }

    public static MageSet of(MagicElement el) {
        return switch (el) {
            case ARCANE -> ARCANE;
            case SUN -> SUN;
            case FROST -> FROST;
            case STORM -> STORM;
            case HEX -> HEX;
            case SOUL -> SOUL;
            case BLIGHT -> BLIGHT;
            case GEOMANCY -> GEOMANCY;
        };
    }
}
