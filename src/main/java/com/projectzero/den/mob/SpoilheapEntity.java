package com.projectzero.den.mob;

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

/**
 * Spoilheap (the Cold Foundry): every blade that failed the master's eye, thrown on one heap until the heap stood up.
 * It whirls, it falls on people, and it throws its worst pieces.
 */
public class SpoilheapEntity extends WaveHostile {
    public static final String MOB_KEY = "spoilheap";

    public SpoilheapEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 16);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.SPOILHEAP_HEALTH, DenRules.SPOILHEAP_ATTACK, DenRules.SPOILHEAP_SPEED, 24).add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.ARMOR, DenRules.SPOILHEAP_ARMOR).add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 2.8, true); }
    @Override protected String styleFor(String id) { return id.equals("blade_whirl") ? "sweep" : id.equals("blade_fall") ? "slam" : "cast"; }
    @Override public boolean fireImmune() { return true; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!id.equals("blade_volley") || phase != EnemyAttackPhase.STRIKE || t == null || level().isClientSide) return;
        Vec3 from = position().add(0, 2.2, 0), d = t.position().add(0, t.getBbHeight() * 0.5, 0).subtract(from);
        d = d.add(0, Math.hypot(d.x, d.z) * 0.06, 0);
        for (int i = -2; i <= 2; i++) {
            Vec3 dir = d.yRot(i * 0.17F);
            DenGlobEntity blade = new DenGlobEntity(level(), this, DenGlobEntity.Kind.BLADE, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.8F, true);
            blade.setPos(from);
            blade.shoot(dir.x, dir.y, dir.z, 1.4F, 1F);
            level().addFreshEntity(blade);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.CHAIN_STEP; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ANVIL_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
}
