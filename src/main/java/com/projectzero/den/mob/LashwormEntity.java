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
 * Lashworm (the Swallowed Deep): a parasite rooted in the floor. It cannot follow anybody, but its two lashes reach five
 * blocks and it spits bile at those who keep out of them.
 */
public class LashwormEntity extends WaveHostile {
    public static final String MOB_KEY = "lashworm";

    public LashwormEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 12);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.LASHWORM_HEALTH, DenRules.LASHWORM_ATTACK, 0, 18).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 4.5, true); }
    @Override protected boolean canWanderNow() { return false; }
    @Override protected String styleFor(String id) { return id.equals("bile_spit") ? "spit" : "sweep"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!id.equals("bile_spit") || phase != EnemyAttackPhase.STRIKE || t == null) return;
        Vec3 from = getEyePosition().add(getLookAngle().multiply(0.9, 0, 0.9)), d = t.getEyePosition().add(0, -0.4, 0).subtract(from);
        DenGlobEntity glob = new DenGlobEntity(level(), this, DenGlobEntity.Kind.ACID, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.8F, true);
        glob.setPos(from);
        glob.shoot(d.x, d.y + Math.hypot(d.x, d.z) * 0.12, d.z, 1.15F, 2F);
        level().addFreshEntity(glob);
    }

    // Rooted: it turns, it never walks, and nothing moves it.
    @Override public boolean isPushable() { return false; }
    @Override public void push(double x, double y, double z) {}
    @Override public void knockback(double strength, double x, double z) {}
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SLIME_SQUISH; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SLIME_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SLIME_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }
}
