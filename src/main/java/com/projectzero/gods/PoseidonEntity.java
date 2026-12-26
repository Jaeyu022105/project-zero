package com.projectzero.gods;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The sea king. Waves run along the floor, water bursts up from under his foes, and the undertow drags them back to the
 * trident. In his second half the hall floods in rings, with dry ground only between two of them.
 */
public class PoseidonEntity extends GodEntity {
    public PoseidonEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, God.POSEIDON, BossEvent.BossBarColor.BLUE);
    }

    @Override protected SoundEvent roar() { return SoundEvents.ELDER_GUARDIAN_CURSE; }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s) { return SoundEvents.ELDER_GUARDIAN_HURT_LAND; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ELDER_GUARDIAN_DEATH_LAND; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "trident_thrust" -> "thrust";
            case "trident_sweep" -> "claw";
            case "undertow" -> "haul";
            case "running_tide" -> "cast";
            case "geysers" -> "invoke";
            default -> "slam";
        };
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        LivingEntity t = getTarget();
        boolean two = bossPhase() >= 2;
        switch (id) {
            case "running_tide" -> {
                Vec3 d = t != null ? t.position().subtract(position()).multiply(1, 0, 1).normalize() : facing();
                int lanes = two ? 3 : 1;
                for (int k = 0; k < lanes; k++) {
                    Vec3 dir = d.yRot((k - (lanes - 1) * 0.5F) * 0.55F);
                    for (int i = 0; i < 9; i++) wave(position().add(dir.scale(4 + i * 2.8)), 2.0, 10 + i * 3, 0.8, dir);
                }
            }
            case "geysers" -> {
                if (t != null) burst(t.position(), 2.6, 26);
                for (int i = 0; i < (two ? 9 : 5); i++) {
                    double a = random.nextDouble() * Math.PI * 2, r = 5 + random.nextDouble() * 11;
                    burst(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 2.4, 26 + i * 4);
                }
            }
            case "undertow" -> {
                sl.playSound(null, blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 2F, 0.6F);
                for (LivingEntity e : foes(position(), 22, 6)) draw(e, 1.35);
                puff(ParticleTypes.SPLASH, 160, 5);
            }
            case "drowned_rings" -> {
                for (int ring = 0; ring < 3; ring++) {
                    double r = 5 + ring * 5.5;
                    int n = (int) (r * 1.7);
                    for (int i = 0; i < n; i++) {
                        double a = Math.PI * 2 * i / n;
                        Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                        wave(position().add(out.scale(r)), 1.9, 16 + ring * 16, 1.0, out);
                    }
                }
            }
            default -> { }
        }
    }

    private void wave(Vec3 at, double radius, int ticks, double damage, Vec3 push) {
        mark(at, radius, ticks, damage, ParticleTypes.SPLASH, e -> {
            e.push(push.x * 0.9, 0.35, push.z * 0.9);
            e.hurtMarked = true;
            e.clearFire();
        }, p -> column(p, 14, 1.0));
    }

    private void burst(Vec3 at, double radius, int ticks) {
        mark(at, radius, ticks, 0.9, ParticleTypes.BUBBLE_POP, e -> {
            lift(e, 1.0);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
        }, p -> column(p, 46, 3.4));
    }

    private void column(Vec3 p, int count, double height) {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FALLING_WATER, p.x, p.y + height, p.z, count, 0.6, height * 0.4, 0.6, 0);
            sl.sendParticles(ParticleTypes.CLOUD, p.x, p.y + height * 0.5, p.z, count / 3, 0.4, height * 0.4, 0.4, 0.03);
        }
    }

    @Override
    protected void godTick(ServerLevel level) {
        if (tickCount % 4 == 0) level.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY() + 4, getZ(), 3, 1.0, 1.6, 1.0, 0);
        if (isInWaterOrRain() && tickCount % 20 == 0) heal(3);                 // fight him on dry stone
    }
}
