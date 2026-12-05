package com.projectzero.combat.enemy;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Shared per-target attack token limiter so packs never dogpile a single player on the same tick.
 * Melee and ranged attacks draw from separate pools so ranged mobs do not starve melee attackers.
 */
public final class EnemyAttackTokens {
    private EnemyAttackTokens() {}

    private record Lease(UUID mobId, UUID targetId, boolean ranged, int cost, long expiresAt) {}

    /** Active leases keyed by attacking mob UUID (at most one active attack per mob). */
    private static final Map<UUID, Lease> BY_MOB = new HashMap<>();

    /**
     * Attempts to reserve {@code cost} tokens on {@code target} for {@code mob} in either the
     * melee or ranged pool. Returns true if reserved (or already held for this attack).
     */
    public static synchronized boolean tryAcquire(Mob mob, LivingEntity target, boolean ranged, int cost, long now) {
        purgeExpired(now);
        UUID mobId = mob.getUUID();
        UUID targetId = target.getUUID();
        int needed = Math.max(1, cost);

        Lease existing = BY_MOB.get(mobId);
        if (existing != null) {
            if (existing.targetId.equals(targetId) && existing.ranged == ranged) {
                return true;
            }
            BY_MOB.remove(mobId);
        }

        int cap = ranged ? EnemyAttackRules.RANGED_TOKENS_PER_TARGET : EnemyAttackRules.DEFAULT_TOKENS_PER_TARGET;
        int used = 0;
        for (Lease lease : BY_MOB.values()) {
            if (lease.targetId.equals(targetId) && lease.ranged == ranged) {
                used += lease.cost;
            }
        }
        if (used + needed > cap) {
            return false;
        }

        BY_MOB.put(mobId, new Lease(mobId, targetId, ranged, needed, now + EnemyAttackRules.TOKEN_TIMEOUT_TICKS));
        return true;
    }

    /** Releases any token lease currently held by {@code mob}. */
    public static synchronized void release(Mob mob) {
        if (mob != null) {
            BY_MOB.remove(mob.getUUID());
        }
    }

    /** Releases any token lease held by an entity UUID (used on death / removal). */
    public static synchronized void release(UUID mobId) {
        BY_MOB.remove(mobId);
    }

    /** Releases all token leases targeting {@code targetId} (used when a target dies/logs out). */
    public static synchronized void releaseForTarget(UUID targetId) {
        BY_MOB.values().removeIf(l -> l.targetId.equals(targetId));
    }

    public static synchronized void clearAll() {
        BY_MOB.clear();
    }

    private static void purgeExpired(long now) {
        Iterator<Map.Entry<UUID, Lease>> it = BY_MOB.entrySet().iterator();
        while (it.hasNext()) {
            if (now >= it.next().getValue().expiresAt) {
                it.remove();
            }
        }
    }
}
