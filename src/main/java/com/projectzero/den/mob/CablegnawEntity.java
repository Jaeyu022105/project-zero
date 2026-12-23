package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Cablegnaw (the Lost Line): a tunnel rat that lived on live cable until it was one. It leaps with a crack of current
 * and numbs what it hits.
 */
public class CablegnawEntity extends WaveHostile {
    public static final String MOB_KEY = "cablegnaw";

    public CablegnawEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 8);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.CABLEGNAW_HEALTH, DenRules.CABLEGNAW_ATTACK, DenRules.CABLEGNAW_SPEED, 26).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.2, 2.0, true); }
    @Override protected String styleFor(String id) { return id.equals("live_leap") ? "pounce" : "bite"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!id.equals("live_leap") || !(level() instanceof ServerLevel sl)) return;
        if (phase == EnemyAttackPhase.SIGNAL) sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.8, getZ(), 24, 0.5, 0.3, 0.5, 0.2);
        if (phase == EnemyAttackPhase.STRIKE && t != null) {
            Vec3 d = t.position().subtract(position());
            double flat = Math.max(0.1, Math.hypot(d.x, d.z)), push = Math.min(1.4, 0.3 + flat * 0.14);
            setDeltaMovement(d.x / flat * push, 0.36 + Math.max(0, d.y) * 0.08, d.z / flat * push);
            hasImpulse = true;
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (attack.id().equals("live_leap")) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SILVERFISH_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.FOX_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.FOX_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }
}
