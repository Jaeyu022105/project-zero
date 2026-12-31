package com.projectzero.combat;

import com.projectzero.ProjectZero;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
 *
 * <p>Staggering uses a transient movement-speed attribute modifier + navigation stop + attack
 * cancellation rather than {@code Mob#setNoAi}, so gravity and knockback still work and mobs never
 * remain frozen after a world reload.
 */
public final class PoiseService {
    private PoiseService() {}

    public static final ResourceLocation STAGGER_SPEED_ID = ProjectZero.id("stagger");
    /** Entries untouched for this many ticks are evicted to prevent memory leaks. */
    public static final long STALE_ENTRY_TICKS = 6000L;

    public static final class PoiseState {
        public double current;
        public double max;
        public long lastPoiseHitTick;
        public long lastTouchedTick;
        public long staggeredUntil;
        /** Consecutive melee hitstun/stagger ticks accumulated on a player (Task 6 cap: 30t -> 10t immunity). */
        public int consecutiveHitstunTicks;
        public long poiseImmuneUntil;

        PoiseState(double max, long now) {
            this.max = max;
            this.current = max;
            this.lastPoiseHitTick = -1000L;
            this.lastTouchedTick = now;
            this.staggeredUntil = -1L;
            this.consecutiveHitstunTicks = 0;
            this.poiseImmuneUntil = -1L;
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
        long now = entity.level().getGameTime();
        return STATES.compute(entity.getUUID(), (id, existing) -> {
            if (existing == null) return new PoiseState(expectedMax, now);
            existing.lastTouchedTick = now;
            if (Math.abs(existing.max - expectedMax) > 0.01) {
                double ratio = existing.max > 0 ? existing.current / existing.max : 1.0;
                existing.max = expectedMax;
                existing.current = Math.min(expectedMax, expectedMax * ratio);
            }
            return existing;
        });
    }

    public static double currentPoise(LivingEntity entity) {
        return state(entity).current;
    }

    public static double maxPoise(LivingEntity entity) {
        return state(entity).max;
    }

    public static boolean isStaggered(LivingEntity entity) {
        if (entity.level().isClientSide()) return false;
        PoiseState s = STATES.get(entity.getUUID());
        return s != null && entity.level().getGameTime() < s.staggeredUntil;
    }

    public static boolean isPoiseImmune(LivingEntity entity) {
        if (entity.level().isClientSide()) return false;
        PoiseState s = STATES.get(entity.getUUID());
        return s != null && entity.level().getGameTime() < s.poiseImmuneUntil;
    }

    public static long staggerTicksRemaining(LivingEntity entity) {
        PoiseState s = STATES.get(entity.getUUID());
        if (s == null) return 0L;
        return Math.max(0L, s.staggeredUntil - entity.level().getGameTime());
    }

    public static int trackedCount() {
        return STATES.size();
    }

    /**
     * Applies poise damage to {@code target}. Returns true if this hit broke poise and triggered stagger.
     */
    public static boolean damagePoise(LivingEntity target, double amount, @Nullable ServerPlayer source) {
        if (!target.isAlive() || target.level().isClientSide() || amount <= 0.0) {
            return false;
        }
        if (com.projectzero.continent.BossLock.holdsStance(target, source)) return false;
        com.projectzero.sea.SeaGrab.onPoiseDamage(target, amount);
        long now = target.level().getGameTime();
        PoiseState s = state(target);
        if (now < s.poiseImmuneUntil) {
            return false;
        }
        if (now < s.staggeredUntil) {
            // Task 6 point 2: cap consecutive player melee hitstun/stagger at 30 ticks, then grant 10 ticks immunity.
            if (target instanceof ServerPlayer) {
                s.consecutiveHitstunTicks += 4;
                if (s.consecutiveHitstunTicks >= PoiseRules.MAX_PLAYER_HITSTUN_TICKS) {
                    grantPlayerPoiseImmunity(target, s, now);
                }
            }
            return false;
        }
        if (source != null) {
            amount *= com.projectzero.grandmaster.GrandmasterService.poiseDamageMultiplier(source);
        }
        s.lastPoiseHitTick = now;
        s.lastTouchedTick = now;
        s.current = Math.max(0.0, s.current - amount);
        if (s.current <= 0.0) {
            triggerStagger(target, s, now, source);
            return true;
        }
        return false;
    }

    /**
     * Called by {@link ParryService} on a clean parry. Deals parry poise damage and returns true
     * if the parry broke the attacker's poise (staggering them, including PvP players).
     */
    public static boolean parried(LivingEntity attacker, ServerPlayer defender) {
        if (!attacker.isAlive() || attacker.level().isClientSide()) {
            return false;
        }
        PoiseState s = state(attacker);
        double dmg = PoiseRules.parryPoiseDamage(attacker, s.max);
        return damagePoise(attacker, dmg, defender);
    }

    /** Staggers a player (e.g. guard break when stamina empties while blocking), respecting the 30t hitstun cap. */
    public static void forceStaggerPlayer(ServerPlayer player, int durationTicks) {
        if (!player.isAlive() || player.level().isClientSide()) return;
        long now = player.level().getGameTime();
        PoiseState s = state(player);
        if (now < s.poiseImmuneUntil) return;
        int allowed = Math.max(4, Math.min(durationTicks, PoiseRules.MAX_PLAYER_HITSTUN_TICKS - s.consecutiveHitstunTicks));
        s.current = 0.0;
        s.staggeredUntil = now + allowed;
        s.lastTouchedTick = now;
        applyStaggerSlow(player);
        com.projectzero.combat.moves.MoveRunner.forceCancel(player);
        ParryService.cancelGuardSilently(player);
    }

    private static void grantPlayerPoiseImmunity(LivingEntity target, PoiseState s, long now) {
        s.staggeredUntil = -1L;
        s.consecutiveHitstunTicks = 0;
        s.poiseImmuneUntil = now + PoiseRules.PLAYER_POISE_IMMUNITY_TICKS;
        s.current = s.max;
        removeStaggerSlow(target);
    }

    private static void triggerStagger(LivingEntity target, PoiseState s, long now, @Nullable ServerPlayer source) {
        int duration = PoiseRules.staggerTicks(target);
        if (target instanceof ServerPlayer player) {
            int remCap = PoiseRules.MAX_PLAYER_HITSTUN_TICKS - s.consecutiveHitstunTicks;
            if (remCap <= 0) {
                grantPlayerPoiseImmunity(target, s, now);
                return;
            }
            duration = Math.min(duration, remCap);
            com.projectzero.combat.moves.MoveRunner.forceCancel(player);
            ParryService.cancelGuardSilently(player);
        }
        s.current = 0.0;
        s.staggeredUntil = now + duration;
        s.lastTouchedTick = now;

        // Transient speed lock + navigation stop: keeps gravity/knockback intact and never persists in NBT.
        applyStaggerSlow(target);
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(null);
        }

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

    private static void applyStaggerSlow(LivingEntity target) {
        AttributeInstance spd = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (spd != null) {
            spd.removeModifier(STAGGER_SPEED_ID);
            spd.addTransientModifier(new AttributeModifier(
                    STAGGER_SPEED_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void removeStaggerSlow(LivingEntity target) {
        AttributeInstance spd = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (spd != null) {
            spd.removeModifier(STAGGER_SPEED_ID);
        }
    }

    /** Immediately staggers {@code target} for {@code durationTicks} (e.g. knocking a boss off a wall or perch). */
    public static void forceStagger(LivingEntity target, @Nullable ServerPlayer source, int durationTicks) {
        if (target instanceof Player || !target.isAlive() || target.level().isClientSide()) return;
        if (com.projectzero.continent.BossLock.holdsStance(target, source)) return;
        long now = target.level().getGameTime();
        PoiseState s = state(target);
        int dur = Math.max(10, durationTicks);
        s.current = 0.0;
        s.staggeredUntil = now + dur;
        s.lastTouchedTick = now;
        applyStaggerSlow(target);
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(null);
        }
        if (target.level() instanceof ServerLevel level) {
            double cy = target.getY() + target.getBbHeight() * 0.5;
            level.playSound(null, target.getX(), cy, target.getZ(),
                    SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.HOSTILE, 0.9F, 0.7F);
            level.sendParticles(ParticleTypes.CLOUD, target.getX(), cy, target.getZ(),
                    16, 0.55, 0.4, 0.55, 0.06);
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
            removeStaggerSlow(target);
            s.current = s.max;
            s.lastTouchedTick = target.level().getGameTime();
        }
    }

    public static void clearAll() {
        STATES.clear();
    }

    public static void remove(Entity entity) {
        if (entity instanceof LivingEntity living) {
            removeStaggerSlow(living);
        }
        STATES.remove(entity.getUUID());
    }

    public static void tickServerLevel(ServerLevel level) {
        long now = level.getGameTime();
        if (now % 200L == 0L) {
            ParryableAttack.purgeExpired(now);
        }
        if (STATES.isEmpty()) return;

        Iterator<Map.Entry<UUID, PoiseState>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PoiseState> entry = it.next();
            PoiseState s = entry.getValue();
            Entity raw = level.getEntity(entry.getKey());
            if (raw == null) {
                if (now - s.lastTouchedTick >= STALE_ENTRY_TICKS) {
                    it.remove();
                }
                continue;
            }
            if (!(raw instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if (s.staggeredUntil > 0L) {
                if (living instanceof ServerPlayer) {
                    s.consecutiveHitstunTicks++;
                    if (s.consecutiveHitstunTicks >= PoiseRules.MAX_PLAYER_HITSTUN_TICKS) {
                        grantPlayerPoiseImmunity(living, s, now);
                        continue;
                    }
                }
                if (now >= s.staggeredUntil) {
                    s.staggeredUntil = -1L;
                    removeStaggerSlow(living);
                    s.current = s.max;
                    s.lastTouchedTick = now;
                    if (living instanceof ServerPlayer) {
                        s.poiseImmuneUntil = now + PoiseRules.PLAYER_POISE_IMMUNITY_TICKS;
                        s.consecutiveHitstunTicks = 0;
                    }
                } else {
                    s.lastTouchedTick = now;
                    if (living instanceof Mob mob) {
                        mob.getNavigation().stop();
                        mob.setTarget(null);
                    }
                }
            } else {
                if (living instanceof ServerPlayer && s.consecutiveHitstunTicks > 0 && now - s.lastPoiseHitTick >= 15L) {
                    s.consecutiveHitstunTicks = 0;
                }
                if (s.current < s.max && now - s.lastPoiseHitTick >= PoiseRules.POISE_REGEN_DELAY_TICKS
                        && !com.projectzero.magic.WeatherZoneService.stopsRecovery(living)) {
                    double regen = com.projectzero.affinity.AilmentService.isCursed(living)
                            ? PoiseRules.POISE_REGEN_PER_TICK * 0.35
                            : PoiseRules.POISE_REGEN_PER_TICK;
                    s.current = Math.min(s.max, s.current + regen);
                    s.lastTouchedTick = now;
                } else if (s.current >= s.max && now - s.lastTouchedTick >= STALE_ENTRY_TICKS) {
                    it.remove();
                }
            }
        }
    }
}
