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
 * Starhusk (the Watching Stage): the armour of a hunter who won every favour and gave the rest of themselves for it. A
 * watcher still lends it light to throw.
 */
public class StarhuskEntity extends WaveHostile {
    public static final String MOB_KEY = "starhusk";

    public StarhuskEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 14);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.STARHUSK_HEALTH, DenRules.STARHUSK_ATTACK, DenRules.STARHUSK_SPEED, 28).add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.ARMOR, DenRules.STARHUSK_ARMOR).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 3.0, true); }
    @Override protected String styleFor(String id) { return id.equals("star_cleave") ? "sweep" : id.equals("star_drop") ? "slam" : "cast"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!id.equals("lent_light") || phase != EnemyAttackPhase.STRIKE || t == null || level().isClientSide) return;
        DenGlobEntity star = new DenGlobEntity(level(), this, DenGlobEntity.Kind.STAR, (float) getAttributeValue(Attributes.ATTACK_DAMAGE), true);
        Vec3 d = t.position().add(0, t.getBbHeight() * 0.6, 0).subtract(getEyePosition());
        star.shoot(d.x, d.y + Math.hypot(d.x, d.z) * 0.05, d.z, 1.6F, 1F);
        level().addFreshEntity(star);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.AMETHYST_BLOCK_CHIME; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.AMETHYST_BLOCK_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.AMETHYST_CLUSTER_BREAK; }
    @Override public float getVoicePitch() { return 0.6F; }
}
