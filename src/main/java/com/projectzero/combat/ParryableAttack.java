package com.projectzero.combat;

import com.projectzero.ProjectZero;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Single source of truth deciding which incoming attacks can be parried or plain-blocked
 * (DESIGN-DOCUMENT.md §10 "Not everything can be parried").
 */
public final class ParryableAttack {
    private ParryableAttack() {}

    /** Damage types that can never be parried (e.g. sonic boom, explosions, magic). */
    public static final TagKey<DamageType> UNPARRYABLE =
            TagKey.create(Registries.DAMAGE_TYPE, ProjectZero.id("unparryable"));

    /** Attackers whose hits can never be parried (e.g. ravager charges/grabs). */
    public static final TagKey<EntityType<?>> UNPARRYABLE_ATTACKERS =
            TagKey.create(Registries.ENTITY_TYPE, ProjectZero.id("unparryable_attackers"));

    private static final Map<UUID, Long> UNPARRYABLE_UNTIL = new ConcurrentHashMap<>();

    /**
     * Marks {@code attacker}'s hits as unparryable for {@code ticks} server ticks.
     * Boss state machines call this at the start of a grab, sweep, or finisher wind-up so the
     * player must read the body pose and sound and dodge rather than parry (no warning overlays).
     *
     * <p>Example in a boss attack wind-up:
     * <pre>{@code
     * // Opening a 16-tick overhead grab: mark unparryable through wind-up + active frames.
     * ParryableAttack.markUnparryable(this, 20);
     * }</pre>
     */
    public static void markUnparryable(LivingEntity attacker, int ticks) {
        if (attacker == null || attacker.level().isClientSide() || ticks <= 0) return;
        long until = attacker.level().getGameTime() + ticks;
        UNPARRYABLE_UNTIL.merge(attacker.getUUID(), until, Math::max);
    }

    /** True if {@code attacker} is currently inside a {@link #markUnparryable} window. */
    public static boolean isMarkedUnparryable(LivingEntity attacker) {
        Long until = UNPARRYABLE_UNTIL.get(attacker.getUUID());
        if (until == null) return false;
        if (attacker.level().getGameTime() >= until) {
            UNPARRYABLE_UNTIL.remove(attacker.getUUID(), until);
            return false;
        }
        return true;
    }

    public static void clearAll() {
        UNPARRYABLE_UNTIL.clear();
    }

    public static void clear(Entity entity) {
        UNPARRYABLE_UNTIL.remove(entity.getUUID());
    }

    public static void purgeExpired(long now) {
        UNPARRYABLE_UNTIL.entrySet().removeIf(e -> now >= e.getValue());
    }

    public static int trackedCount() {
        return UNPARRYABLE_UNTIL.size();
    }

    /** True if {@code source} can be cleanly parried by {@code defender} (checks shield parry capability too). */
    public static boolean canParry(DamageSource source, net.minecraft.world.entity.player.Player defender) {
        if (defender != null) {
            ShieldKind shield = ShieldRules.activeShieldKind(defender);
            if (shield != null && !ShieldRules.stats(shield).canParry()) {
                return false;
            }
        }
        return canParry(source);
    }

    /**
     * True if {@code source} can be cleanly parried: direct melee strikes from a living attacker,
     * or projectiles implementing {@link ParryableProjectile} with {@code isParryable() == true},
     * provided the attacker is not in {@link #UNPARRYABLE_ATTACKERS}, not marked via
     * {@link #markUnparryable}, and not an unparryable damage type.
     */
    public static boolean canParry(DamageSource source) {
        if (isUnparryableType(source)) return false;
        Entity direct = source.getDirectEntity();
        Entity attacker = source.getEntity();
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            if (!(direct instanceof ParryableProjectile pp && pp.isParryable())) return false;
            if (!(attacker instanceof LivingEntity living)) return false;
            if (living.getType().is(UNPARRYABLE_ATTACKERS)) return false;
            return !isMarkedUnparryable(living);
        }
        if (!(direct instanceof LivingEntity living) || direct != attacker) return false;
        if (living.getType().is(UNPARRYABLE_ATTACKERS)) return false;
        return !isMarkedUnparryable(living);
    }

    /**
     * True if {@code source} can be plain-blocked by a melee guard (direct melee attacks and
     * projectiles; never explosions, magic, fire, fall, drowning, thorns, or sonic boom).
     */
    public static boolean canPlainBlock(DamageSource source) {
        if (isUnparryableType(source)) return false;
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return true;
        Entity direct = source.getDirectEntity();
        return direct instanceof LivingEntity && direct == source.getEntity();
    }

    private static boolean isUnparryableType(DamageSource source) {
        return source.is(UNPARRYABLE)
                || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypeTags.IS_FALL)
                || source.is(DamageTypeTags.IS_DROWNING)
                || source.is(DamageTypeTags.BYPASSES_SHIELD)
                || source.is(DamageTypes.MAGIC)
                || source.is(DamageTypes.INDIRECT_MAGIC)
                || source.is(DamageTypes.THORNS)
                || source.is(DamageTypes.SONIC_BOOM);
    }
}
