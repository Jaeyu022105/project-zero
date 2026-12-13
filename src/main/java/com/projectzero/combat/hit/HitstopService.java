package com.projectzero.combat.hit;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Transient server-side victim hitstop freeze (Task 5): holds a struck target's movement at zero
 * for {@code HitJuice.Weight.stop} ticks, then releases the queued knockback impulse smoothly
 * without ever pausing or lagging the server.
 */
public final class HitstopService {
    private HitstopService() {}

    private static final class Freeze {
        long untilTick;
        Vec3 deferredVelocity;

        Freeze(long untilTick, Vec3 deferredVelocity) {
            this.untilTick = untilTick;
            this.deferredVelocity = deferredVelocity;
        }
    }

    private static final Map<UUID, Freeze> FROZEN = new ConcurrentHashMap<>();

    public static void freeze(LivingEntity victim, int ticks, Vec3 deferredVelocity) {
        if (ticks <= 0 || victim.level().isClientSide() || !victim.isAlive()) return;
        long until = victim.level().getGameTime() + ticks;
        FROZEN.put(victim.getUUID(), new Freeze(until, deferredVelocity));
        victim.setDeltaMovement(0.0, Math.min(0.0, victim.getDeltaMovement().y), 0.0);
        victim.hurtMarked = true;
        if (victim instanceof Mob mob) {
            mob.getNavigation().stop();
        }
    }

    public static boolean isFrozen(LivingEntity entity) {
        Freeze f = FROZEN.get(entity.getUUID());
        return f != null && entity.level().getGameTime() < f.untilTick;
    }

    public static void tickServerLevel(ServerLevel level) {
        if (FROZEN.isEmpty()) return;
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Freeze>> it = FROZEN.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Freeze> e = it.next();
            Entity raw = level.getEntity(e.getKey());
            if (!(raw instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            Freeze f = e.getValue();
            if (now >= f.untilTick) {
                it.remove();
                if (f.deferredVelocity != null && f.deferredVelocity.lengthSqr() > 1.0E-5) {
                    living.setDeltaMovement(f.deferredVelocity);
                    living.hasImpulse = true;
                    living.hurtMarked = true;
                }
            } else {
                living.setDeltaMovement(0.0, Math.min(0.0, living.getDeltaMovement().y), 0.0);
                living.hurtMarked = true;
                if (living instanceof Mob mob) {
                    mob.getNavigation().stop();
                }
            }
        }
    }

    public static void remove(UUID id) {
        FROZEN.remove(id);
    }

    public static void clearAll() {
        FROZEN.clear();
    }
}
