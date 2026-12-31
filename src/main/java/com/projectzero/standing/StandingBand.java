package com.projectzero.standing;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Faction standing bands in ascending order (DESIGN-DOCUMENT.md §22i, ROADMAP item 43).
 * Neutral is the starting band (0) for every faction.
 */
public enum StandingBand {
    HOSTILE("hostile", Integer.MIN_VALUE, -100, 0xFFE04848, ChatFormatting.DARK_RED),
    WARY("wary", -99, -1, 0xFFFF8A3D, ChatFormatting.GOLD),
    NEUTRAL("neutral", 0, 49, 0xFFC0CCD8, ChatFormatting.GRAY),
    FRIENDLY("friendly", 50, 119, 0xFF55E075, ChatFormatting.GREEN),
    HONORED("honored", 120, 249, 0xFF3FD0FF, ChatFormatting.AQUA),
    REVERED("revered", 250, 499, 0xFF9D7FFF, ChatFormatting.LIGHT_PURPLE),
    EXALTED("exalted", 500, Integer.MAX_VALUE, 0xFFFFD34D, ChatFormatting.YELLOW);

    public final String id;
    public final int minInclusive;
    public final int maxInclusive;
    public final int argb;
    public final ChatFormatting chatColor;

    StandingBand(String id, int minInclusive, int maxInclusive, int argb, ChatFormatting chatColor) {
        this.id = id;
        this.minInclusive = minInclusive;
        this.maxInclusive = maxInclusive;
        this.argb = argb;
        this.chatColor = chatColor;
    }

    public String displayKey() {
        return "standing.projectzero.band." + id;
    }

    /** For sentences put together on a server, which knows no translations of ours. */
    public String plainName() { return Character.toUpperCase(id.charAt(0)) + id.substring(1); }

    public Component displayName() {
        return Component.translatable(displayKey());
    }

    public boolean atLeast(StandingBand other) {
        return other == null || this.ordinal() >= other.ordinal();
    }

    public @Nullable StandingBand next() {
        StandingBand[] vals = values();
        return ordinal() + 1 < vals.length ? vals[ordinal() + 1] : null;
    }

    /** Threshold value where the next band begins, or {@link #minInclusive} for EXALTED. */
    public int nextThreshold() {
        StandingBand n = next();
        return n != null ? n.minInclusive : minInclusive;
    }

    public static StandingBand forValue(int standing) {
        if (standing <= HOSTILE.maxInclusive) return HOSTILE;
        if (standing <= WARY.maxInclusive) return WARY;
        if (standing <= NEUTRAL.maxInclusive) return NEUTRAL;
        if (standing <= FRIENDLY.maxInclusive) return FRIENDLY;
        if (standing <= HONORED.maxInclusive) return HONORED;
        if (standing <= REVERED.maxInclusive) return REVERED;
        return EXALTED;
    }

    public static @Nullable StandingBand byId(String raw) {
        if (raw == null || raw.isEmpty()) return null;
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (StandingBand b : values()) {
            if (b.id.equals(norm)) return b;
        }
        return null;
    }
}
