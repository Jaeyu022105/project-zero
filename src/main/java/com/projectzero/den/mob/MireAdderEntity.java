package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Mire Adder (the Serpent Mire): lies buried with only its back showing and rises when a hunter comes close.
 * Sneaking halves the distance at which it wakes. Its bite poisons.
 */
public class MireAdderEntity extends WaveHostile {
    public static final String MOB_KEY = "mire_adder";
    private boolean buried = true;

    public MireAdderEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 7);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.ADDER_HEALTH, DenRules.ADDER_ATTACK, DenRules.ADDER_SPEED, 20);
    }

    @Override protected void registerGoals() { standardGoals(1.2, 2.0, true); }
    @Override protected boolean canFightNow() { return !buried; }
    @Override protected boolean canWanderNow() { return !buried; }
    @Override public boolean canStartAttack(LivingEntity target) { return !buried; }
    @Override public boolean isPushable() { return !buried && super.isPushable(); }
    @Override protected String styleFor(String id) { return id.equals("lash") ? "pounce" : "bite"; }

    @Override
    protected boolean wantsToHunt(LivingEntity target) {
        double r = DenRules.ADDER_AMBUSH_RANGE * (target.isShiftKeyDown() ? 0.5 : 1.0);
        return !buried || target.distanceToSqr(this) < r * r;
    }

    @Override
    protected void waveServerTick() {
        if (!buried) return;
        if (getTarget() != null || hurtTime > 0) {
            buried = false;
            playAction(ACT_ALERT, 12);
            playSound(SoundEvents.CAT_HISS, 1.0F, 0.7F);
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), getX(), getY() + 0.1, getZ(), 24, 0.4, 0.1, 0.4, 0.1);
            }
        } else {
            getNavigation().stop();
            if (waveAction() != ACT_HIDE) playAction(ACT_HIDE, 0);
        }
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (id.equals("lash") && phase == EnemyAttackPhase.STRIKE && t != null) {
            Vec3 d = t.position().subtract(position()).normalize();
            setDeltaMovement(d.x * 0.85, 0.26, d.z * 0.85);
            hasImpulse = true;
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (!(target instanceof Player p && p.isCreative())) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, DenRules.VENOM_TICKS, 0));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Buried", buried);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Buried")) buried = tag.getBoolean("Buried");
    }

    @Override protected SoundEvent getAmbientSound() { return buried ? null : SoundEvents.CAT_HISS; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SILVERFISH_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
}
