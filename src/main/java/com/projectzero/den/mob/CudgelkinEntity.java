package com.projectzero.den.mob;

import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Cudgelkin (the Ledger Court): the court's bailiff, a one-horned goblin with a spiked club who would settle every case by
 * wrestling.
 */
public class CudgelkinEntity extends WaveHostile {
    public static final String MOB_KEY = "cudgelkin";

    public CudgelkinEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 12);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.CUDGELKIN_HEALTH, DenRules.CUDGELKIN_ATTACK, DenRules.CUDGELKIN_SPEED, 26).add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.ARMOR, DenRules.CUDGELKIN_ARMOR).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override protected void registerGoals() { standardGoals(1.15, 2.2, true); }
    @Override protected String styleFor(String id) { return id.equals("wrestlers_rush") ? "charge" : id.equals("cudgel_drop") ? "slam" : "sweep"; }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PIGLIN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PIGLIN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PIGLIN_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
}
