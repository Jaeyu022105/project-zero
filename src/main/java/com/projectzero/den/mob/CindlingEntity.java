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

/** Cindling (the Pyrehold): the castle's vermin. Coughs up embers from a distance and hops in when nobody is looking. */
public class CindlingEntity extends WaveHostile implements PyreDemon {
    public static final String MOB_KEY = "cindling";

    public CindlingEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 7); }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.CINDLING_HEALTH, DenRules.CINDLING_ATTACK, DenRules.CINDLING_SPEED, 26).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 5.0, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "cough_ember" -> "spit";
            case "hop_bite" -> "bite";
            default -> "claw";
        };
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        if (id.equals("hop_bite")) push(0, 0.38, 0);
        LivingEntity t = getTarget();
        if (!id.equals("cough_ember") || t == null) return;
        Vec3 from = getEyePosition().add(getLookAngle().multiply(0.5, 0, 0.5)).subtract(0, 0.15, 0);
        DenGlobEntity.shootAt(this, t, DenGlobEntity.Kind.EMBER, from, 0, (float) getAttributeValue(Attributes.ATTACK_DAMAGE), 1.1F);
        sl.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 6, 0.1, 0.1, 0.1, 0.02);
    }

    @Override public boolean fireImmune() { return true; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.FOX_AGGRO; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.FOX_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.FOX_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
}
