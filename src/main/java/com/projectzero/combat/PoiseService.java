package com.projectzero.combat;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Server-side poise pools, regen, stagger state, and stagger callbacks for all non-player living mobs
 * (DESIGN-DOCUMENT.md §10). Transient (not saved across reloads).
 */
public final class PoiseService {
    private PoiseService() {}

    public static final class PoiseState {
        public double current;
        public double max;
        public long lastPoiseHitTick;
        public long staggeredUntil;
        public boolean hadNoAiBefore;

        PoiseState(double max) {
            this.max = max;
            this.current = max;
            this.lastPoiseHitTick = -1000L;
            this.staggeredUntil = -1L;
        }
    }

    private static final Map<UUID, PoiseState> STATES = new ConcurrentHashMap<>();
    private static final List<BiConsumer<LivingEntity, @Nullable ServerPlayer>> STAGGER_LISTENERS = new CopyOnWriteArrayList<>();

    /** Registers a callback fired whenever a mob's poise breaks (for future boss stagger animations). */
    public static void registerOnStagger(BiConsumer<LivingEntity, @Nullable ServerPlayer> listener) {
        STAGGER_LISTENERS.add(listener);
    }

    public static PoiseState state(LivingEntity entity) {
        double expectedMax = PoiseRules.poiseFor(entity);
        return STATES.compute(entity.getUUID(), (id, existing) -> {
            if (existing == null) return new PoiseState(expectedMax);
            if (Math.abs(existing.max - expectedMax) > 0.01) {
                double ratio = existing.max > 0 ? existing.current / existing.max : 1.0;
                existing.max = expectedMax;
                existing.current = Math.min(expectedMax, expectedMax * ratio);
            }
            return existing;
        });
    }

    public static double currentPoise(LivingEntity entity) {
        if (entity instanceof Player) return 0.0;
        return state(entity).current;
    }

    public static double maxPoise(LivingEntity entity) {
        if (entity instanceof Player) return 0.0;
        return state(entity).max;
    }

    public static boolean isStaggered(LivingEntity entity) {
        if (entity instanceof Player || entity.level().isClientSide()) return false;
        PoiseState s = STATES.get(entity.getUUID());
        return s != null && entity.level().getGameTime() < s.staggeredUntil;
    }

    public static long staggerTicksRemaining(LivingEntity entity) {
        PoiseState s = STATES.get(entity.getUUID());
        if (s == null) return 0L;
        return Math.max(0L, s.staggeredUntil - entity.level().getGameTime());
    }

    /**
     * Applies poise damage to {@code target}. Returns true if this hit broke poise and triggered stagger.
     */
    public static boolean damagePoise(LivingEntity target, double amount, @Nullable ServerPlayer source) {
        if (target instanceof Player || !target.isAlive() || target.level().isClientSide() || amount <= 0.0) {
            return false;
        }
        long now = target.level().getGameTime();
        PoiseState s = state(target);
        if (now < s.staggeredUntil) {
            return false; // already staggered
        }
        s.lastPoiseHitTick = now;
        s.current = Math.max(0.0, s.current - amount);
        if (s.current <= 0.0) {
            triggerStagger(target, s, now, source);
            return true;
        }
        return false;
    }

    /**
     * Called by {@link ParryService} on a clean parry. Deals parry poise damage and returns true
     * if the parry broke the attacker's poise (staggering them).
     */
    public static boolean parried(LivingEntity attacker, ServerPlayer defender) {
        if (attacker instanceof Player || !attacker.isAlive() || attacker.level().isClientSide()) {
            return false;
        }
        PoiseState s = state(attacker);
        double dmg = PoiseRules.parryPoiseDamage(attacker, s.max);
        return damagePoise(attacker, dmg, defender);
    }

    private static void triggerStagger(LivingEntity target, PoiseState s, long now, @Nullable ServerPlayer source) {
        int duration = PoiseRules.staggerTicks(target);
        s.current = 0.0;
        s.staggeredUntil = now + duration;
        if (target instanceof Mob mob) {
            s.hadNoAiBefore = mob.isNoAi();
            mob.setNoAi(true);
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 4, false, false));

        // TODO(claude-art): placeholder stagger sound and particles until per-mob stagger animations exist.
        if (target.level() instanceof ServerLevel level) {
            double cy = target.getY() + target.getBbHeight() * 0.6;
            level.playSound(null, target.getX(), cy, target.getZ(),
                    SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.HOSTILE, 0.7F, 0.75F);
            level.sendParticles(ParticleTypes.CLOUD, target.getX(), cy, target.getZ(),
                    10, 0.35, 0.3, 0.35, 0.05);
        }

        for (BiConsumer<LivingEntity, @Nullable ServerPlayer> listener : STAGGER_LISTENERS) {
            listener.accept(target, source);
        }
    }

    /** Ends a mob's stagger early (e.g. after a riposte finisher) and refills its poise pool. */
    public static void endStagger(LivingEntity target) {
        PoiseState s = STATES.get(target.getUUID());
        if (s == null) return;
        if (s.staggeredUntil > 0L) {
            s.staggeredUntil = -1L;
            if (target instanceof Mob mob && !s.hadNoAiBefore) {
                mob.setNoAi(false);
            }
            target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            s.current = s.max;
        }
    }

    public static void remove(LivingEntity entity) {
        STATES.remove(entity.getUUID());
    }

    public static void tickServerLevel(ServerLevel level) {
        if (STATES.isEmpty()) return;
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, PoiseState>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PoiseState> entry = it.next();
            Entity raw = level.getEntity(entry.getKey());
            if (raw == null) continue; // may belong to another dimension or be unloaded
            if (!(raw instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            PoiseState s = entry.getValue();
            if (s.staggeredUntil > 0L) {
                if (now >= s.staggeredUntil) {
                    s.staggeredUntil = -1L;
                    if (living instanceof Mob mob && !s.hadNoAiBefore) {
                        mob.setNoAi(false);
                    }
                    s.current = s.max;
                }
            } else if (s.current < s.max && now - s.lastPoiseHitTick >= PoiseRules.POISE_REGEN_DELAY_TICKS) {
                s.current = Math.min(s.max, s.current + PoiseRules.POISE_REGEN_PER_TICK);
            }
        }
    }
}
