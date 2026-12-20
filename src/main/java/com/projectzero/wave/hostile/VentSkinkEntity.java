package com.projectzero.wave.hostile;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Vent Skink (overworld, badlands and deserts): a heat-vent lizard that spits molten globs from range and bites
 * up close. Fire does not hurt it.
 */
public class VentSkinkEntity extends WaveHostile {
    public static final String MOB_KEY = "vent_skink";

    public VentSkinkEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 8);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(20, 4, 0.3, 20);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.1, 5.0, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return attackId.equals("magma_spit") ? "spit" : "bite";
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase == EnemyAttackPhase.STRIKE && attackId.equals("magma_spit") && t != null) {
            WaveShots.fireball(this, t);
            playSound(SoundEvents.LAVA_POP, 1.0F, 0.8F);
        }
    }

    @Override
    protected void waveServerTick() {
        if (tickCount % 12 == 0 && level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 1, 0.2, 0.1, 0.2, 0.0);
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.FROG_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.FROG_DEATH;
    }
}
