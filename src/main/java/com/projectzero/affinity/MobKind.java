package com.projectzero.affinity;

import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

import static com.projectzero.affinity.DamageTag.*;

/**
 * Creature kinds and their default Affinity 2.0 weakness/resistance tables (DESIGN-DOCUMENT.md §22b).
 */
public enum MobKind {
    UNDEAD(EnumSet.of(SUN, SOUL, BLUNT), EnumSet.of(HEX)),
    BEAST(EnumSet.of(HEX, PIERCE), EnumSet.noneOf(DamageTag.class)),
    CONSTRUCT(EnumSet.of(STORM, BLUNT), EnumSet.of(HEX, SOUL, SLASH)),
    ABYSSAL(EnumSet.of(SUN), EnumSet.of(HEX)),
    AQUATIC(EnumSet.of(STORM), EnumSet.of(SUN)),
    INFERNAL(EnumSet.of(SOUL), EnumSet.of(SUN)),
    PLANT(EnumSet.of(SUN, FROST, SLASH), EnumSet.of(BLIGHT, PIERCE, STORM)),
    OOZE(EnumSet.of(BLUNT), EnumSet.of(SLASH, PIERCE)),
    DRACONIC(EnumSet.noneOf(DamageTag.class), EnumSet.of(BLIGHT, PIERCE)),
    SPIRIT(EnumSet.of(SOUL, HEX), EnumSet.of(SLASH, PIERCE, BLUNT)),
    HUMANOID(EnumSet.noneOf(DamageTag.class), EnumSet.noneOf(DamageTag.class));

    private final Set<DamageTag> defaultWeak;
    private final Set<DamageTag> defaultResist;

    MobKind(Set<DamageTag> defaultWeak, Set<DamageTag> defaultResist) {
        this.defaultWeak = Set.copyOf(defaultWeak);
        this.defaultResist = Set.copyOf(defaultResist);
    }

    public Set<DamageTag> defaultWeak() {
        return defaultWeak;
    }

    public Set<DamageTag> defaultResist() {
        return defaultResist;
    }

    public AffinityProfile defaultProfile() {
        return new AffinityProfile(this, defaultWeak, defaultResist, Set.of());
    }

    public static @Nullable MobKind byName(String raw) {
        if (raw == null || raw.isBlank()) return null;
        for (MobKind k : values()) {
            if (k.name().equalsIgnoreCase(raw)) return k;
        }
        return null;
    }
}
