package com.projectzero.combat.enemy;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Data-driven definition of a single enemy attack loaded from
 * {@code data/<ns>/enemy_attacks/<mob>/<attack>.json} (DESIGN-DOCUMENT.md §10).
 */
public record EnemyAttack(
        String id,
        String mob,
        Type type,
        int windup,
        int signal,
        int strike,
        int endPose,
        int recover,
        double reach,
        double arc,
        double damage,
        double poiseDamage,
        double knockback,
        boolean parryable,
        boolean groundOnly,
        double lunge,
        double minRange,
        double maxRange,
        int weight,
        int cooldown,
        int minPhase,
        @Nullable String chain,
        @Nullable ProjectileSpec projectile,
        @Nullable SpellCast spell,
        Sounds sounds,
        /** How far the ground jumps away from this blow, in blocks; 0 for blows that don't hit the ground (§40). */
        double ripple
) {
    /** Attack delivery mode: melee cone/ring or ranged projectile volley. */
    public enum Type {
        MELEE,
        PROJECTILE,
        /** A spell (MAGIC-COMBAT-PLAN §8a): resolves like melee, but shows a casting circle and can be Countersealed. */
        SPELL
    }

    /**
     * Spell data for {@link Type#SPELL} attacks.
     *
     * @param element  {@code MagicElement} name (circle color and geometry)
     * @param circle   circle radius in blocks (size tells the spell's size)
     * @param counters Counterseals needed to cancel it (bosses' biggest spells take 2)
     * @param learnable whether players can analyse it (§10e)
     */
    public record SpellCast(String element, float circle, int counters, boolean learnable) {}

    public boolean isSpell() {
        return type == Type.SPELL && spell != null;
    }

    /** Optional projectile parameters when {@link #type()} is {@link Type#PROJECTILE}. */
    public record ProjectileSpec(
            ResourceLocation entity,
            float speed,
            float inaccuracy,
            boolean gravity,
            int count,
            float spread
    ) {}

    /** Sound ids played on each phase start and on impact. Any field may be null. */
    public record Sounds(
            @Nullable ResourceLocation windup,
            @Nullable ResourceLocation signal,
            @Nullable ResourceLocation strike,
            @Nullable ResourceLocation impact
    ) {
        public static final Sounds NONE = new Sounds(null, null, null, null);
    }

    public boolean isProjectile() {
        return type == Type.PROJECTILE && projectile != null;
    }

    /** True when the attack hits a full 360-degree ring around the attacker. */
    public boolean isArea() {
        return arc >= 359.0;
    }

    public boolean hasChain() {
        return chain != null && !chain.isEmpty();
    }

    /** Returns the duration in ticks for the given phase, applying {@code windupDelta} to WINDUP only. */
    public int durationOf(EnemyAttackPhase phase, int windupDelta) {
        return switch (phase) {
            case WINDUP -> Math.max(4, windup + windupDelta);
            case SIGNAL -> signal;
            case STRIKE -> strike;
            case END_POSE -> endPose;
            case RECOVER -> recover;
            default -> 0;
        };
    }
}
