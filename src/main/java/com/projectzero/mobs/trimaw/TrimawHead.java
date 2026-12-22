package com.projectzero.mobs.trimaw;

import com.projectzero.affinity.DamageTag;
import net.minecraft.world.BossEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Trimaw's three heads (DESIGN-DOCUMENT.md §22e): each has its own element, health and weakness, and its own
 * attacks, whose ids start with {@link #key}. The numbers place the head's hitbox in blocks from the entity's
 * feet, matching the model ({@code tools/mobs/trimaw.py} prints them).
 */
public enum TrimawHead {
    /** Its left head: Sun fire, weak to Frost. */
    FLAME("flame", DamageTag.SUN, DamageTag.FROST, 8.5, 4.8, 3.9, 11.0, 2.4, BossEvent.BossBarColor.RED),
    /** The middle head: scalding steam and Storm, weak to Blight. */
    STEAM("steam", DamageTag.STORM, DamageTag.BLIGHT, 9.8, 0.0, 6.2, 12.0, 0.0, BossEvent.BossBarColor.BLUE),
    /** Its right head: Blight, weak to Sun. */
    SULFUR("sulfur", DamageTag.BLIGHT, DamageTag.SUN, 8.6, -5.1, 3.6, 11.2, -2.4, BossEvent.BossBarColor.YELLOW);

    public final String key;
    public final DamageTag element;
    public final DamageTag weakness;
    /** Carried position: forward, to its left, and the underside of the head above the ground. */
    public final double forward, left, up;
    /** Where the head comes down when it bites: forward and to its left, at ground level. */
    public final double lowForward, lowLeft;
    public final BossEvent.BossBarColor barColor;

    private static final TrimawHead[] VALUES = values();

    TrimawHead(String key, DamageTag element, DamageTag weakness, double forward, double left, double up,
               double lowForward, double lowLeft, BossEvent.BossBarColor barColor) {
        this.key = key;
        this.element = element;
        this.weakness = weakness;
        this.forward = forward;
        this.left = left;
        this.up = up;
        this.lowForward = lowForward;
        this.lowLeft = lowLeft;
        this.barColor = barColor;
    }

    public static TrimawHead byIndex(int i) {
        return VALUES[i];
    }

    /** The head that performs {@code attackId}, or null for the attacks of the body. */
    public static @Nullable TrimawHead ofAttack(String attackId) {
        for (TrimawHead h : VALUES) {
            if (attackId.startsWith(h.key + "_")) return h;
        }
        return null;
    }

    /** The living head that fears one of {@code tags}, or null. {@code deadMask} has bit {@code ordinal()} set when dead. */
    public static @Nullable TrimawHead fearing(Set<DamageTag> tags, int deadMask) {
        for (TrimawHead h : VALUES) {
            if ((deadMask & (1 << h.ordinal())) == 0 && tags.contains(h.weakness)) return h;
        }
        return null;
    }

    /** Damage multiplier of a hit with {@code tags} on this head: its weakness hurts, its own element barely does. */
    public float multiplier(Set<DamageTag> tags) {
        if (tags.contains(weakness)) return TrimawRules.WEAK_MULT;
        if (tags.contains(element)) return TrimawRules.OWN_ELEMENT_MULT;
        return 1.0F;
    }
}
