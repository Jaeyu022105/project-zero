package com.projectzero.gods;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenGlobEntity;
import com.projectzero.fx.GroundRipple;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The thunderer. Slow, heavy hammer blows up close, the hammer itself thrown from afar, lightning on marked ground, and a
 * leap that lands on whoever stands too far away. In his second half the storm turns round him like the spokes of a wheel.
 */
public class ThorEntity extends GodEntity {
    private int landing = -1;

    public ThorEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, God.THOR, BossEvent.BossBarColor.WHITE);
    }

    @Override protected SoundEvent roar() { return SoundEvents.LIGHTNING_BOLT_THUNDER; }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.LIGHTNING_BOLT_THUNDER; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "hammer_sweep" -> "claw";
            case "hammer_throw" -> "shoot";
            case "sky_bolts" -> "invoke";
            case "thunder_leap" -> "quake";
            case "storm_wheel" -> "cast";
            default -> "slam";
        };
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        LivingEntity t = getTarget();
        boolean two = bossPhase() >= 2;
        switch (id) {
            case "hammer_throw" -> volley(DenGlobEntity.Kind.HAMMER, position().add(facing().scale(1.8)).add(0, 4.6, 0), two ? 3 : 1, 16F, 1.1, 1.9F);
            case "hammer_slam" -> {
                if (two) for (int i = 0; i < 6; i++) bolt(position().add(facing().scale(4.5 + i * 2.6)), 1.7, 10 + i * 3, 0.7);
            }
            case "sky_bolts" -> {
                for (LivingEntity e : foes(position(), 30, 12)) bolt(e.position(), 2.2, 24, 0.95);
                for (int i = 0; i < (two ? 10 : 6); i++) {
                    double a = random.nextDouble() * Math.PI * 2, r = 4 + random.nextDouble() * 14;
                    bolt(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 2.0, 22 + i * 4, 0.95);
                }
            }
            case "thunder_leap" -> {
                if (t == null) return;
                Vec3 d = t.position().subtract(position());
                setDeltaMovement(d.x * 0.085, 0.95, d.z * 0.085);
                hasImpulse = true;
                landing = 0;
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.5, getZ(), 60, 1.2, 0.3, 1.2, 0.4);
            }
            case "storm_wheel" -> {
                double turn = random.nextDouble() * Math.PI;
                for (int step = 0; step < 4; step++) for (int arm = 0; arm < 4; arm++) for (int i = 0; i < 5; i++) {
                    double a = turn + arm * Math.PI / 2 + step * 0.4;
                    bolt(position().add(Math.cos(a) * (4 + i * 3.2), 0, Math.sin(a) * (4 + i * 3.2)), 1.7, 16 + step * 15, 0.85, i == 4);
                }
            }
            default -> { }
        }
    }

    private void bolt(Vec3 at, double radius, int ticks, double damage) { bolt(at, radius, ticks, damage, true); }

    private void bolt(Vec3 at, double radius, int ticks, double damage, boolean flash) {
        mark(at, radius, ticks, damage, ParticleTypes.ELECTRIC_SPARK, null, p -> {
            if (flash && level() instanceof ServerLevel sl) GodPowers.flash(sl, p);
        });
    }

    @Override
    protected void godTick(ServerLevel level) {
        if (tickCount % 5 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 4.4, getZ(), 2, 1.0, 1.4, 1.0, 0.1);
        if (landing < 0) return;
        landing++;
        fallDistance = 0;
        if (landing > 4 && onGround() || landing > 60) {
            landing = -1;
            GroundRipple.send(level, position(), 9);
            GodPowers.flash(level, position());
            puff(ParticleTypes.ELECTRIC_SPARK, 80, 3);
            for (LivingEntity e : foes(position(), 5.5, 3)) {
                if (e.hurt(damageSources().mobAttack(this), attackPower(1.2))) lift(e, 0.7);
            }
        }
    }

    @Override public boolean causeFallDamage(float distance, float mult, net.minecraft.world.damagesource.DamageSource source) { return false; }
    @Override public void thunderHit(ServerLevel level, net.minecraft.world.entity.LightningBolt bolt) { heal(10); }
}
