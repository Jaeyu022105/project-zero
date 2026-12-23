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
 * Slagling (the Cold Foundry): what was skimmed off the pour, up on its own two feet. It throws bits of itself, and it
 * splashes when it is broken.
 */
public class SlaglingEntity extends WaveHostile {
    public static final String MOB_KEY = "slagling";

    public SlaglingEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 6);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.SLAGLING_HEALTH, DenRules.SLAGLING_ATTACK, DenRules.SLAGLING_SPEED, 24).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.2, 1.7, true); }
    @Override protected String styleFor(String id) { return id.equals("slag_toss") ? "spit" : "claw"; }
    @Override public boolean fireImmune() { return true; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!id.equals("slag_toss") || phase != EnemyAttackPhase.STRIKE || t == null || level().isClientSide) return;
        DenGlobEntity glob = new DenGlobEntity(level(), this, DenGlobEntity.Kind.EMBER, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.8F, true);
        Vec3 d = t.getEyePosition().subtract(getEyePosition());
        glob.shoot(d.x, d.y + Math.hypot(d.x, d.z) * 0.1, d.z, 1.1F, 3F);
        level().addFreshEntity(glob);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel sl)) return;
        sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.5, getZ(), 14, 0.4, 0.2, 0.4, 0);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(DenRules.SLAG_BURST_RANGE, 0.5, DenRules.SLAG_BURST_RANGE),
                e -> e.isAlive() && !DenBossEntity.sameSide(this, e))) e.igniteForSeconds(2);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.MAGMA_CUBE_SQUISH_SMALL; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.BASALT_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.MAGMA_CUBE_DEATH_SMALL; }
    @Override public float getVoicePitch() { return 1.1F; }
}
