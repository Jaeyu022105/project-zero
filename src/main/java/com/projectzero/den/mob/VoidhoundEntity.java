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
 * Voidhound (the Watching Stage): a hound cut out of the night sky. It is gone in the middle of its own leap and bites
 * from behind.
 */
public class VoidhoundEntity extends WaveHostile {
    public static final String MOB_KEY = "voidhound";

    public VoidhoundEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 13);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.VOIDHOUND_HEALTH, DenRules.VOIDHOUND_ATTACK, DenRules.VOIDHOUND_SPEED, 30).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.2, 2.2, true); }
    @Override protected String styleFor(String id) { return id.equals("blink_bite") ? "pounce" : "bite"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!id.equals("blink_bite") || phase != EnemyAttackPhase.SIGNAL || t == null || !(level() instanceof ServerLevel sl)) return;
        Vec3 look = t.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 0.01) look = t.position().subtract(position()).multiply(1, 0, 1);
        Vec3 to = t.position().subtract(look.normalize().scale(2.0));
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 0.8, getZ(), 40, 0.5, 0.5, 0.5, 0.05);
        if (!randomTeleport(to.x, to.y, to.z, false)) return;                   // a wall at the hunter's back is protection
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 0.8, getZ(), 40, 0.5, 0.5, 0.5, 0.05);
        playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.6F);
        lookAt(t, 360, 90);
        yBodyRot = yHeadRot = getYRot();
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WOLF_GROWL; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOLF_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WOLF_DEATH; }
    @Override public float getVoicePitch() { return 0.55F; }
}
