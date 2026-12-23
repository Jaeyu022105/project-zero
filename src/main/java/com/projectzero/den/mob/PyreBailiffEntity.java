package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.wave.base.WaveHostile;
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

/** Pyre Bailiff (the Pyrehold): collects. The hook behind the blade brings you, the blade settles it. */
public class PyreBailiffEntity extends WaveHostile implements PyreDemon {
    public static final String MOB_KEY = "pyre_bailiff";

    public PyreBailiffEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 16); }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.BAILIFF_HEALTH, DenRules.BAILIFF_ATTACK, DenRules.BAILIFF_SPEED, 30)
                .add(Attributes.ARMOR, DenRules.BAILIFF_ARMOR).add(Attributes.KNOCKBACK_RESISTANCE, 0.4).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.05, 3.2, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "collect" -> "thrust";
            case "pole_vault" -> "slam";
            default -> "sweep";
        };
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (id.equals("pole_vault") && phase == EnemyAttackPhase.STRIKE) push(0, 0.52, 0);
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (!attack.id().equals("collect")) return;
        Vec3 d = position().subtract(target.position()).multiply(1, 0, 1);
        if (d.lengthSqr() < 1) return;
        d = d.normalize().scale(Math.min(1.1, d.length() * 0.2));
        target.setDeltaMovement(d.x, 0.22, d.z);
        target.hurtMarked = true;
        playSound(SoundEvents.CHAIN_PLACE, 1.4F, 0.6F);
    }

    @Override public boolean fireImmune() { return true; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PIGLIN_BRUTE_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PIGLIN_BRUTE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PIGLIN_BRUTE_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }
}
