package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Hoarkin Bowhand (the Hoarfrost Hold): keeps a hall's length away and shoots arrows that chill. Up close it only shoves
 * and steps back.
 */
public class HoarkinArcherEntity extends WaveHostile {
    public static final String MOB_KEY = "hoarkin_archer";

    public HoarkinArcherEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 12);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.BOWHAND_HEALTH, DenRules.BOWHAND_ATTACK, DenRules.BOWHAND_SPEED, 32).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.05, 10.0, true); }
    @Override protected String styleFor(String id) { return id.equals("bow_shove") ? "claw" : "shoot"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null || !(level() instanceof ServerLevel sl) || id.equals("bow_shove")) return;
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        Vec3 from = getEyePosition().add(getLookAngle().multiply(0.7, 0, 0.7));
        if (id.equals("split_draw")) for (int i = -1; i <= 1; i++) DenGlobEntity.shootAt(this, t, DenGlobEntity.Kind.FROST, from, i * 11, damage * 0.7F, 1.6F);
        else DenGlobEntity.shootAt(this, t, DenGlobEntity.Kind.FROST, from, 0, damage, 2.0F);
        sl.sendParticles(ParticleTypes.SNOWFLAKE, from.x, from.y, from.z, 8, 0.1, 0.1, 0.1, 0.05);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.STRAY_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.STRAY_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.STRAY_DEATH; }
    @Override public float getVoicePitch() { return 1.25F; }
}
