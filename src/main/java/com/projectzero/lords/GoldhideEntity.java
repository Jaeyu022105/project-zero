package com.projectzero.lords;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.combat.PoiseService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Goldhide of the Baobab Savanna: a lion whose skin turns edges and points. Only what is heavy, or cursed, gets through.
 * It pounces, roars the breath out of whoever is near, and rolls over its prey.
 */
public class GoldhideEntity extends LordEntity {
    private int rolling;
    private Vec3 rollDir = Vec3.ZERO;
    private final java.util.Set<Integer> rolledOver = new java.util.HashSet<>();

    public GoldhideEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, LordRules.Lord.GOLDHIDE, BossEvent.BossBarColor.YELLOW);
        addPart("head", 2.2F, 2.2F, 1.1F, 2.6, 2.6);
    }

    @Override protected SoundEvent roar() { return SoundEvents.RAVAGER_ROAR; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.POLAR_BEAR_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.POLAR_BEAR_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.POLAR_BEAR_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }
    @Override protected boolean busy() { return rolling > 0 || super.busy(); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "paw_left", "paw_right" -> "claw";
            case "pounce" -> "pounce";
            case "mane_roar" -> "call";
            case "rolling_maul" -> "roll";
            default -> "bite";
        };
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        LivingEntity t = getTarget();
        switch (id) {
            case "pounce" -> {
                if (t == null) return;
                Vec3 to = t.position();
                mark(to, 3.4, 17, 0, ParticleTypes.CRIT, null, null);
                leap(to, 17, 3.4, l -> {
                    slamRound(l, position(), 4.2, 1.15, 1.0, null);
                    if (bossPhase() >= 2) attackController.forceNextAttack("maul");
                });
            }
            case "mane_roar" -> {
                cry(SoundEvents.RAVAGER_ROAR, 3F, 0.6F);
                com.projectzero.fx.GroundRipple.send(sl, position(), LordRules.ROAR_RADIUS);
                for (int i = 0; i < 40; i++) {
                    double a = i * Math.PI / 20;
                    sl.sendParticles(ParticleTypes.CLOUD, getX() + Math.cos(a) * 3, getY() + 1.5, getZ() + Math.sin(a) * 3, 0, Math.cos(a), 0.05, Math.sin(a), 0.8);
                }
                for (LivingEntity e : foes(position(), LordRules.ROAR_RADIUS, 5)) {
                    if (!e.isBlocking() && e instanceof net.minecraft.server.level.ServerPlayer) PoiseService.damagePoise(e, LordRules.ROAR_POISE, null);
                    e.hurt(damageSources().mobAttack(this), attackPower(0.45));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                    throwAway(e, position(), 0.9, 0.25);
                }
            }
            case "rolling_maul" -> {
                rolling = 26;
                rolledOver.clear();
                rollDir = t == null ? facing() : t.position().subtract(position()).multiply(1, 0, 1).normalize();
            }
            default -> { }
        }
    }

    @Override
    protected void lordTick(ServerLevel level) {
        if (rolling <= 0) return;
        rolling--;
        setDeltaMovement(rollDir.x * 0.72, getDeltaMovement().y, rollDir.z * 0.72);
        hasImpulse = true;
        faceTo(position().add(rollDir.scale(6)));
        if (rolling % 3 == 0) puffAt(level, ParticleTypes.CLOUD, position().add(0, 0.4, 0), 8, 1.2);
        for (LivingEntity e : foes(position(), 2.6, 3)) {
            if (rolledOver.add(e.getId()) && e.hurt(damageSources().mobAttack(this), attackPower(0.95))) {
                throwAway(e, position(), 0.8, 0.5);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
            }
        }
        if (horizontalCollision) {
            slamRound(level, position().add(rollDir.scale(1.5)), 3.4, 0.6, 0.8, null);
            rolling = 0;
        }
    }

    @Override public void resetFight() { rolling = 0; super.resetFight(); }
}
