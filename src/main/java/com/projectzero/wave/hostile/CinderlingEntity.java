package com.projectzero.wave.hostile;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Cinderling (dungeon): a small ember imp. Claws that burn, and a spat cinder from range. Never burns itself. */
public class CinderlingEntity extends WaveHostile {
    public static final String MOB_KEY = "cinderling";

    public CinderlingEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 7);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(16, 4, 0.32, 18);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.15, 3.0, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return attackId.equals("cinder_spit") ? "spit" : "claw";
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase == EnemyAttackPhase.STRIKE && attackId.equals("cinder_spit") && t != null) {
            WaveShots.fireball(this, t);
            playSound(SoundEvents.BLAZE_SHOOT, 0.8F, 1.6F);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) target.igniteForSeconds(3);
        return hit;
    }

    @Override
    protected void waveServerTick() {
        if (tickCount % 5 == 0 && level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.8, getZ(), 1, 0.15, 0.2, 0.15, 0.0);
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.BLAZE_BURN;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.BLAZE_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.BLAZE_DEATH;
    }
}
