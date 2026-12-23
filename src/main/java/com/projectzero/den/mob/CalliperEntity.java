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
import org.jetbrains.annotations.Nullable;

/**
 * Calliper (the Drafted Halls): a walking pair of dividers. It jabs in twos and springs to exactly where its prey
 * stood when it finished measuring.
 */
public class CalliperEntity extends WaveHostile {
    public static final String MOB_KEY = "calliper";
    private @Nullable Vec3 measured;

    public CalliperEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 9);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.CALLIPER_HEALTH, DenRules.CALLIPER_ATTACK, DenRules.CALLIPER_SPEED, 24).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.15, 2.4, true); }
    @Override protected String styleFor(String id) { return id.equals("measured_leap") ? "pounce" : "snap"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (!id.equals("measured_leap")) return;
        LivingEntity t = getTarget();
        if (phase == EnemyAttackPhase.WINDUP) measured = null;
        if (phase == EnemyAttackPhase.SIGNAL && t != null) {
            measured = t.position();
            if (level() instanceof ServerLevel sl) for (int i = 1; i < 12; i++) {      // the chalk line it will follow
                Vec3 p = position().lerp(measured, i / 12.0);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y + 0.15, p.z, 1, 0, 0, 0, 0);
            }
        }
        if (phase == EnemyAttackPhase.STRIKE && measured != null) {
            Vec3 d = measured.subtract(position());
            double flat = Math.max(0.1, Math.hypot(d.x, d.z)), push = Math.min(1.4, 0.3 + flat * 0.14);
            setDeltaMovement(d.x / flat * push, 0.34 + Math.max(0, d.y) * 0.08, d.z / flat * push);
            hasImpulse = true;
        }
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.COPPER_STEP; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.COPPER_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.COPPER_BREAK; }
    @Override public float getVoicePitch() { return 1.4F; }
}
