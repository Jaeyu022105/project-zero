package com.projectzero.magic;

import org.jetbrains.annotations.Nullable;

/** How a spell is cast (MAGIC-COMBAT-PLAN §3c). The ordinal goes over the network: append only. */
public enum CastType {
    /** Instant after a short wind-up. */
    SNAP,
    /** Hold through charge tiers, release to fire; tap for a quick-cast. */
    CHARGED,
    /** Hold to keep it going, mana per tick. */
    CHANNEL,
    /** Places a rune that arms, then triggers or lasts. */
    SIGIL,
    /** A toggled aura that drains mana. */
    STANCE,
    /** A rooted multi-second ultimate. */
    RITUAL;

    public static CastType byId(int id) {
        CastType[] all = values();
        return id >= 0 && id < all.length ? all[id] : SNAP;
    }

    public static @Nullable CastType byName(String raw) {
        if (raw == null) return null;
        for (CastType t : values()) {
            if (t.name().equalsIgnoreCase(raw)) return t;
        }
        return null;
    }
}
