package com.projectzero.affinity;

import java.util.Collection;
import java.util.Set;

/**
 * Resolved affinity profile for a creature: its {@link MobKind} plus effective weak, resist,
 * and immune {@link DamageTag} sets.
 */
public record AffinityProfile(
        MobKind kind,
        Set<DamageTag> weak,
        Set<DamageTag> resist,
        Set<DamageTag> immune
) {
    /**
     * Computes the §22b damage multiplier for {@code incoming} tags:
     * {@code clamp(1 + sum(0.5 per weakness) - sum(0.4 per resistance) - sum(0.75 per immunity), 0.25, 2.0)}.
     */
    public float multiplier(Collection<DamageTag> incoming) {
        if (incoming.isEmpty()) return 1.0F;
        float mult = 1.0F;
        for (DamageTag tag : incoming) {
            if (immune.contains(tag)) {
                mult -= AffinityRules.IMMUNE_CUT;
            } else if (weak.contains(tag)) {
                mult += AffinityRules.WEAK_BONUS;
            } else if (resist.contains(tag)) {
                mult -= AffinityRules.RESIST_CUT;
            }
        }
        return Math.max(AffinityRules.MIN_MULT, Math.min(AffinityRules.MAX_MULT, mult));
    }
}
