package com.projectzero.gates.red.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenGlobEntity;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
 * Lamp Husk (the Underside, §28b): somebody who grew into a street lamp. It spits its light, and when it opens the shade
 * whole, whoever is looking at it sees nothing for a moment: turn away from it.
 */
public class LampHuskEntity extends WaveHostile {
    public static final String MOB_KEY = "lamp_husk";

    public LampHuskEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 16); }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(RedMobRules.LAMP_HEALTH, RedMobRules.LAMP_ATTACK, RedMobRules.LAMP_SPEED, 30)
                .add(Attributes.ARMOR, RedMobRules.LAMP_ARMOR).add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 5.5, true); }
    @Override protected String styleFor(String id) { return id.equals("post_claw") ? "claw" : id.equals("open_glare") ? "invoke" : "shoot"; }

    /** Where the lamp hangs, bent forward over the chest. */
    private Vec3 lamp() {
        float rad = yBodyRot * Mth.DEG_TO_RAD;
        return position().add(-Mth.sin(rad) * 0.7, getBbHeight() * 0.86, Mth.cos(rad) * 0.7);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!(level() instanceof ServerLevel sl)) return;
        Vec3 l = lamp();
        if (id.equals("light_shot") && phase == EnemyAttackPhase.STRIKE && t != null) {
            for (int i = -1; i <= 1; i++) DenGlobEntity.shootAt(this, t, DenGlobEntity.Kind.STAR, l, i * 9F, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.75F, 1.5F);
        } else if (id.equals("open_glare")) {
            if (phase == EnemyAttackPhase.SIGNAL) {
                sl.sendParticles(ParticleTypes.END_ROD, l.x, l.y, l.z, 18, 0.25, 0.2, 0.25, 0.02);
                sl.playSound(null, l.x, l.y, l.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.2F, 1.6F);
            } else if (phase == EnemyAttackPhase.STRIKE) {
                sl.sendParticles(ParticleTypes.FLASH, l.x, l.y, l.z, 1, 0, 0, 0, 0);
                for (ServerPlayer p : sl.getPlayers(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceTo(this) < RedMobRules.GLARE_REACH)) {
                    if (p.getLookAngle().dot(l.subtract(p.getEyePosition()).normalize()) < 0.55 || !p.hasLineOfSight(this)) continue;
                    p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, RedMobRules.GLARE_TICKS, 0, false, false, true));
                }
            }
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.LANTERN_HIT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.LANTERN_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.LANTERN_BREAK; }
    @Override public float getVoicePitch() { return 0.55F; }
}
