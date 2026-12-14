package com.projectzero.combat.hit;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which entities have already been struck by an attacker's active swing id,
 * guaranteeing every target is hit at most once per swing across multi-tick active windows.
 */
public final class SwingTracker {
    private SwingTracker() {}

    private static final class ActiveSwing {
        final int swingId;
        final Set<UUID> hitIds = ConcurrentHashMap.newKeySet();

        ActiveSwing(int swingId) {
            this.swingId = swingId;
        }
    }

    private static final Map<UUID, ActiveSwing> ACTIVE = new ConcurrentHashMap<>();

    public static void beginSwing(UUID attackerId, int swingId) {
        ACTIVE.put(attackerId, new ActiveSwing(swingId));
    }

    /**
     * Marks {@code targetId} as hit by {@code attackerId}'s {@code swingId}.
     * Returns {@code true} if this is the first hit on that target during this swing.
     */
    public static boolean markHit(UUID attackerId, int swingId, UUID targetId) {
        ActiveSwing swing = ACTIVE.compute(attackerId, (id, cur) ->
                (cur != null && cur.swingId == swingId) ? cur : new ActiveSwing(swingId));
        return swing.hitIds.add(targetId);
    }

    public static void clear(UUID attackerId) {
        ACTIVE.remove(attackerId);
    }

    public static void clearAll() {
        ACTIVE.clear();
    }
}
