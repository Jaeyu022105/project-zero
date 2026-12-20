package com.projectzero.wave.hostile;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Cliffcaller Harpy (overworld, mountains): a winged hunter that calls from the crags. It leaps high and dives
 * talons first, and glides down slowly instead of falling. Its cry draws other harpies to its target.
 */
public class CliffcallerHarpyEntity extends WaveHostile {
    public static final String MOB_KEY = "cliffcaller_harpy";

    public CliffcallerHarpyEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 10);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(24, 5, 0.3, 28);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.2, 2.5, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return attackId.equals("talon_dive") ? "pounce" : "claw";
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (t == null) return;
        if (attackId.equals("talon_dive") && phase == EnemyAttackPhase.SIGNAL) {
            Vec3 d = t.position().subtract(position()).normalize();
            setDeltaMovement(d.x * 0.6, 0.75, d.z * 0.6);
            hasImpulse = true;
            playSound(SoundEvents.PHANTOM_FLAP, 1.0F, 1.2F);
        }
        if (phase == EnemyAttackPhase.WINDUP && random.nextInt(3) == 0) {
            playSound(SoundEvents.PARROT_IMITATE_PHANTOM, 1.4F, 0.6F);
            for (CliffcallerHarpyEntity h : level().getEntitiesOfClass(CliffcallerHarpyEntity.class, getBoundingBox().inflate(24))) {
                if (h.getTarget() == null) h.setTarget(t);
            }
        }
    }

    @Override
    protected void waveServerTick() {
        Vec3 v = getDeltaMovement();
        if (!onGround() && v.y < -0.12) setDeltaMovement(v.x, -0.12, v.z);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }
}
