package com.projectzero.magic;

import com.projectzero.affinity.DamageTag;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Spell elements and their palettes (.agents/plans/MAGIC-COMBAT-PLAN.md §9a). Core is the white-hot
 * centre, edge the coloured rim. The ordinal goes over the network: append only.
 */
public enum MagicElement {
    ARCANE(0xFFFFFF, 0x7FD8FF),
    SUN(0xFFF6D0, 0xFF9A2E),
    FROST(0xF0FBFF, 0x7CC8FF),
    STORM(0xFFFDE0, 0x9AB6FF),
    HEX(0xE3B6FF, 0x6E2BB8),
    SOUL(0xE9FFFB, 0x3FE0C5),
    BLIGHT(0xEFFFC2, 0x6BBF3A),
    GEOMANCY(0xF4E8C8, 0x9C8460);

    public final int core;
    public final int edge;

    MagicElement(int core, int edge) {
        this.core = core;
        this.edge = edge;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The affinity tag hits of this element carry. Arcane is neutral (no tag) until M5 adds its own. */
    public @Nullable DamageTag damageTag() {
        return switch (this) {
            case SUN -> DamageTag.SUN;
            case FROST -> DamageTag.FROST;
            case STORM -> DamageTag.STORM;
            case HEX -> DamageTag.HEX;
            case SOUL -> DamageTag.SOUL;
            case BLIGHT -> DamageTag.BLIGHT;
            case GEOMANCY -> DamageTag.BLUNT;
            case ARCANE -> null;
        };
    }

    public static MagicElement byId(int id) {
        MagicElement[] all = values();
        return id >= 0 && id < all.length ? all[id] : ARCANE;
    }

    public static @Nullable MagicElement byName(String raw) {
        if (raw == null) return null;
        for (MagicElement e : values()) {
            if (e.name().equalsIgnoreCase(raw)) return e;
        }
        return null;
    }
}
