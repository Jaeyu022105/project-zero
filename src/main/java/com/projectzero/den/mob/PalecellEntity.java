package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Palecell (the Swallowed Deep): what a body sends when something gets in. It rolls onto its prey, slows it and feeds on
 * what it takes; one is nothing, and they never come as one.
 */
public class PalecellEntity extends WaveHostile {
    public static final String MOB_KEY = "palecell";

    public PalecellEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 6);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.PALECELL_HEALTH, DenRules.PALECELL_ATTACK, DenRules.PALECELL_SPEED, 24).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 2.6, true); }
    @Override protected String styleFor(String id) { return "pounce"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null) return;
        Vec3 d = t.position().subtract(position());
        double flat = Math.max(0.1, Math.hypot(d.x, d.z)), push = Math.min(0.9, 0.25 + flat * 0.14);
        setDeltaMovement(d.x / flat * push, 0.34, d.z / flat * push);
        hasImpulse = true;
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        heal(getMaxHealth() * 0.1F);
        if (target instanceof Player p && p.isCreative()) return;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DenRules.ENGULF_SLOW_TICKS, 1));
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SLIME_SQUISH_SMALL; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SLIME_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SLIME_DEATH; }
    @Override public float getVoicePitch() { return 0.8F; }
}
