package com.projectzero.affinity;

import com.projectzero.combat.BossAffinity;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.SkillService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Applies Affinity 2.0 elemental ailments (both player -> mob and mob -> player):
 * Burn (Sun), Chill -> Freeze (Frost), Shock (Storm), Curse (Hex), Drain (Soul), Poison (Blight).
 */
public final class AilmentService {
    private AilmentService() {}

    private record ChillState(int stacks, long expiresAt) {}

    private static final Map<UUID, ChillState> CHILL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> CURSED_UNTIL = new ConcurrentHashMap<>();

    /**
     * Ailment auras (owner, 2026-12-06): a chilled target sheds frost, a cursed one smokes violet, so
     * players can read what a mob carries before they set off a reaction. Called every few ticks.
     */
    public static void aura(LivingEntity e) {
        if (!(e.level() instanceof ServerLevel sl)) return;
        if (CHILL.isEmpty() && CURSED_UNTIL.isEmpty()) return;
        double y = e.getY(0.7), w = e.getBbWidth() * 0.5;
        if (chillStacks(e) > 0) {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), y, e.getZ(), 1 + chillStacks(e), w, 0.4, w, 0.01);
        }
        if (isCursed(e)) {
            sl.sendParticles(ParticleTypes.WITCH, e.getX(), y + 0.3, e.getZ(), 2, w, 0.3, w, 0.0);
        }
    }

    public static boolean hasAura(LivingEntity e) {
        return !(CHILL.isEmpty() && CURSED_UNTIL.isEmpty())
                && (CHILL.containsKey(e.getUUID()) || CURSED_UNTIL.containsKey(e.getUUID()));
    }

    public static void clearAll() {
        CHILL.clear();
        CURSED_UNTIL.clear();
    }

    public static void clearEntity(UUID id) {
        CHILL.remove(id);
        CURSED_UNTIL.remove(id);
    }

    /** True while the target carries Chill stacks (Frost), for reactions (MAGIC-COMBAT-PLAN §7). */
    public static boolean isChilled(LivingEntity entity) {
        ChillState s = CHILL.get(entity.getUUID());
        if (s != null && entity.level().getGameTime() < s.expiresAt) return true;
        return entity.getTicksFrozen() > 0;
    }

    /** Chill stacks right now (0 if none). */
    public static int chillStacks(LivingEntity entity) {
        ChillState s = CHILL.get(entity.getUUID());
        return s != null && entity.level().getGameTime() < s.expiresAt ? s.stacks : 0;
    }

    /** Removes Chill (a reaction consumed it). */
    public static void consumeChill(LivingEntity entity) {
        CHILL.remove(entity.getUUID());
        entity.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        entity.setTicksFrozen(0);
    }

    /** Removes Curse (a reaction consumed it). */
    public static void consumeCurse(LivingEntity entity) {
        CURSED_UNTIL.remove(entity.getUUID());
        entity.removeEffect(MobEffects.WEAKNESS);
    }

    public static boolean isCursed(LivingEntity entity) {
        Long until = CURSED_UNTIL.get(entity.getUUID());
        if (until == null) return false;
        if (entity.level().getGameTime() >= until) {
            CURSED_UNTIL.remove(entity.getUUID(), until);
            return false;
        }
        return true;
    }

    public static void applyCurse(LivingEntity target, int durationTicks) {
        long until = target.level().getGameTime() + Math.max(20, durationTicks);
        CURSED_UNTIL.merge(target.getUUID(), until, Math::max);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 0));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 0));
    }

    public static void applyElementalAilment(DamageTag element, LivingEntity target, @Nullable LivingEntity attacker) {
        if (!element.isElemental() || target.level().isClientSide() || !target.isAlive()) return;
        AffinityProfile profile = AffinityService.profileOf(target);

        switch (element) {
            case SUN -> target.igniteForSeconds(AffinityRules.BURN_SECONDS);
            case FROST -> applyChill(target, attacker);
            case STORM -> applyShock(target, attacker);
            case HEX -> applyCurse(target, AffinityRules.CURSE_TICKS);
            case SOUL -> applyDrain(target, attacker);
            case BLIGHT -> {
                if (profile.kind() == MobKind.PLANT) return; // Plants shrug off Poison (§22b).
                MobEffectInstance existing = target.getEffect(MobEffects.POISON);
                int nextAmp = existing == null ? 0 : Math.min(AffinityRules.POISON_MAX_AMP, existing.getAmplifier() + 1);
                target.addEffect(new MobEffectInstance(MobEffects.POISON, AffinityRules.POISON_TICKS, nextAmp));
            }
            default -> {}
        }
    }

    private static void applyChill(LivingEntity target, @Nullable LivingEntity attacker) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, AffinityRules.CHILL_TICKS, 0));
        long now = target.level().getGameTime();
        ChillState prev = CHILL.get(target.getUUID());
        int stacks = (prev != null && now < prev.expiresAt) ? prev.stacks + 1 : 1;
        if (stacks >= AffinityRules.CHILL_STACKS_TO_FREEZE) {
            CHILL.remove(target.getUUID());
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), 80));
            if (!(target instanceof ServerPlayer)) {
                ServerPlayer sp = attacker instanceof ServerPlayer p ? p : null;
                PoiseService.damagePoise(target, PoiseService.maxPoise(target), sp);
            }
            if (target.level() instanceof ServerLevel sLevel) {
                sLevel.playSound(null, target.getX(), target.getY() + 1.0, target.getZ(),
                        SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.75F, 1.4F);
                sLevel.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + 1.0, target.getZ(),
                        12, 0.35, 0.45, 0.35, 0.04);
            }
        } else {
            CHILL.put(target.getUUID(), new ChillState(stacks, now + AffinityRules.CHILL_TICKS));
        }
    }

    private static void applyShock(LivingEntity target, @Nullable LivingEntity attacker) {
        // Interrupt a small (non-boss) mob's opening wind-up.
        if (!BossAffinity.isBoss(target) && target instanceof EnemyAttackMob enemy
                && enemy.attackController().phase() == EnemyAttackPhase.WINDUP) {
            ServerPlayer sp = attacker instanceof ServerPlayer p ? p : null;
            PoiseService.damagePoise(target, PoiseService.maxPoise(target), sp);
        }
        // Jump a small spark to one nearby enemy.
        if (target.level() instanceof ServerLevel sLevel) {
            AABB box = target.getBoundingBox().inflate(AffinityRules.SHOCK_JUMP_RADIUS);
            List<LivingEntity> others = sLevel.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != target && e != attacker && e.isAlive() && !(e instanceof ServerPlayer));
            if (!others.isEmpty()) {
                LivingEntity arcTarget = others.get(0);
                arcTarget.hurt(sLevel.damageSources().magic(), AffinityRules.SHOCK_JUMP_DAMAGE);
                sLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, arcTarget.getX(), arcTarget.getY() + 1.0,
                        arcTarget.getZ(), 8, 0.25, 0.3, 0.25, 0.08);
            }
        }
    }

    private static void applyDrain(LivingEntity target, @Nullable LivingEntity attacker) {
        if (attacker instanceof ServerPlayer sp) {
            PlayerSkills ps = SkillService.get(sp);
            int max = SkillService.maxMana(sp);
            ps.setMana(ps.rawMana() + AffinityRules.DRAIN_MANA_AMOUNT, max);
            SkillService.set(sp, ps);
        }
        if (target instanceof ServerPlayer victim) {
            PlayerSkills ps = SkillService.get(victim);
            int max = SkillService.maxMana(victim);
            ps.setMana(Math.max(0.0, ps.rawMana() - AffinityRules.DRAIN_MANA_AMOUNT), max);
            SkillService.set(victim, ps);
        }
    }
}
