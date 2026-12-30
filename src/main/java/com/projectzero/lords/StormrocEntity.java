package com.projectzero.lords;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenGlobEntity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Stormroc of the Skyfall Isles. Its nest hangs over nothing, and it knows: the beat of its wings carries people
 * over the edge. It dives out of the thunder, and its feathers draw lightning wherever they stick.
 */
public class StormrocEntity extends WingedLord {
    public StormrocEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, LordRules.Lord.STORMROC, BossEvent.BossBarColor.PURPLE);
        addPart("head", 2.2F, 2.2F, 1.2F, 2.4, 5.4);
        addPart("wings", 7.0F, 2.6F, 0.9F, -0.6, 3.4);
    }

    @Override protected SoundEvent roar() { return SoundEvents.PHANTOM_DEATH; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PHANTOM_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PHANTOM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public float getVoicePitch() { return 0.5F; }
    @Override protected ParticleOptions diveLook() { return ParticleTypes.ELECTRIC_SPARK; }
    @Override protected double diveRadius() { return 5; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "talon_stamp" -> "quake";
            case "wing_gust", "feather_storm", "thunder_dive" -> "gust";
            case "storm_call" -> "call";
            default -> "bite";
        };
    }

    private void bolt(ServerLevel level, Vec3 at, int ticks) {
        mark(at, 1.9, ticks, 0.8, ParticleTypes.ELECTRIC_SPARK, null, p -> com.projectzero.gods.GodPowers.flash(level, p));
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        boolean two = bossPhase() >= 2;
        switch (id) {
            case "talon_stamp" -> slamRound(sl, position().add(facing().scale(2)), 5.2, 1.0, 1.0, null);
            case "wing_gust" -> gust(sl, LordRules.GUST_REACH, two ? LordRules.GUST_PUSH * 1.2 : LordRules.GUST_PUSH, ParticleTypes.CLOUD);
            case "feather_storm" -> volley(DenGlobEntity.Kind.FEATHER, position().add(facing().scale(1.5)).add(0, 5, 0), two ? 11 : 7, 9F, 0.5, 1.7F);
            case "thunder_dive" -> takeOff(sl, two ? LordRules.CIRCLE_TICKS + 50 : LordRules.CIRCLE_TICKS);
            case "storm_call" -> {
                for (LivingEntity e : foes(position(), 30, 14)) for (int i = 0; i < 4; i++) bolt(sl, e.position().add(e.getKnownMovement().scale(i * 10)), 22 + i * 11);
                for (int i = 0; i < 9; i++) {
                    double a = random.nextDouble() * Math.PI * 2, r = 5 + random.nextDouble() * 14;
                    bolt(sl, position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 20 + i * 5);
                }
            }
            default -> { }
        }
    }

    @Override
    protected void circling(ServerLevel level, LivingEntity target, int n) {
        if (n % 34 == 17) {
            volley(DenGlobEntity.Kind.FEATHER, position().add(0, 1.5, 0), bossPhase() >= 2 ? 5 : 3, 10F, 0.5, 1.8F);
            cry(SoundEvents.TRIDENT_THROW.value(), 1.6F, 0.8F);
        }
        if (bossPhase() >= 2 && n % 46 == 30) bolt(level, target.position(), 22);
    }

    @Override
    protected void struck(ServerLevel level, Vec3 at) {
        slamRound(level, at, diveRadius(), 1.4, 1.35, null);
        com.projectzero.gods.GodPowers.flash(level, at);
        if (bossPhase() >= 2) for (int i = 0; i < 8; i++) bolt(level, at.add(Math.cos(i * Math.PI / 4) * 8, 0, Math.sin(i * Math.PI / 4) * 8), 16);
    }

    @Override public void thunderHit(ServerLevel level, net.minecraft.world.entity.LightningBolt bolt) { }
}
