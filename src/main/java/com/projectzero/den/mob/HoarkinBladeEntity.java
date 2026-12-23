package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.den.HoarCold;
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

/** Hoarkin Knife (the Hoarfrost Hold): is a gust of snow for a moment, then it is beside you with two blades of ice. */
public class HoarkinBladeEntity extends WaveHostile {
    public static final String MOB_KEY = "hoarkin_blade";

    public HoarkinBladeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 12);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.KNIFE_HEALTH, DenRules.KNIFE_ATTACK, DenRules.KNIFE_SPEED, 30).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.15, 2.1, true); }
    @Override protected String styleFor(String id) { return id.equals("twin_cut") ? "claw" : "dash"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!id.equals("snow_step") || t == null || !(level() instanceof ServerLevel sl)) return;
        if (phase == EnemyAttackPhase.WINDUP) {
            // A step to the side first, so the rush comes from where nobody is looking.
            Vec3 d = t.position().subtract(position()).multiply(1, 0, 1);
            if (d.lengthSqr() > 0.01) setDeltaMovement(d.normalize().yRot(random.nextBoolean() ? 1.35F : -1.35F).scale(0.95).add(0, 0.12, 0));
            hasImpulse = true;
        }
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.STRIKE) sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1, getZ(), 30, 0.4, 0.8, 0.4, 0.05);
    }

    @Override public void onAttackHit(EnemyAttack attack, LivingEntity target) { HoarCold.chill(target, DenRules.FROST_KNIFE_COLD); }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.STRAY_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.STRAY_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.STRAY_DEATH; }
    @Override public float getVoicePitch() { return 1.5F; }
}
