package com.projectzero.wave.hostile;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Duskprowler (overworld, night): a long shadow cat. It stalks low and quiet, then pounces from a few blocks out.
 * It ignores hunters standing in bright light and slinks off at dawn.
 */
public class DuskprowlerEntity extends WaveHostile {
    public static final String MOB_KEY = "duskprowler";

    public DuskprowlerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 10);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(26, 6, 0.34, 24);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.2, 3.5, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return attackId.equals("prowler_pounce") ? "pounce" : "claw";
    }

    @Override
    protected boolean wantsToHunt(LivingEntity target) {
        return level().getMaxLocalRawBrightness(target.blockPosition()) < 10;
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (attackId.equals("prowler_pounce") && phase == EnemyAttackPhase.SIGNAL && t != null) {
            Vec3 d = t.position().subtract(position()).normalize();
            setDeltaMovement(d.x * 1.1, 0.42, d.z * 1.1);
            hasImpulse = true;
            playSound(SoundEvents.CAT_HISS, 1.0F, 0.6F);
        }
    }

    @Override
    protected void waveServerTick() {
        if (getTarget() == null && level().isDay() && level().canSeeSky(blockPosition()) && tickCount % 20 == 0
                && random.nextInt(8) == 0) {
            discard();
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return getTarget() != null ? SoundEvents.CAT_HISS : SoundEvents.OCELOT_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.OCELOT_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.OCELOT_DEATH;
    }
}
