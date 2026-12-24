package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.den.shade.Shades;
import com.projectzero.wave.base.WaveHostile;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Pyre Cantor (the Pyrehold): sings the list of who is owed. Whoever hears it and belongs to the castle fights harder. */
public class PyreCantorEntity extends WaveHostile implements PyreDemon {
    public static final String MOB_KEY = "pyre_cantor";

    public PyreCantorEntity(EntityType<? extends Monster> type, Level level) { super(type, level, MOB_KEY, 16); }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.CANTOR_HEALTH, DenRules.CANTOR_ATTACK, DenRules.CANTOR_SPEED, 32).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 10.0, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "three_names" -> "cast";
            case "call_the_roll" -> "invoke";
            default -> "sweep";
        };
    }

    private List<Monster> choir(ServerLevel level) {
        return level.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(DenRules.ROLL_CALL_RANGE, 6, DenRules.ROLL_CALL_RANGE),
                m -> m instanceof PyreDemon && m != this && m.isAlive() && Shades.sameSide(this, m));
    }

    /** Nobody to sing for, no song. */
    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !attack.id().equals("call_the_roll") || level() instanceof ServerLevel sl && !choir(sl).isEmpty();
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase != EnemyAttackPhase.STRIKE || t == null || !(level() instanceof ServerLevel sl)) return;
        if (id.equals("three_names")) {
            Vec3 from = getEyePosition().add(getLookAngle().multiply(0.9, 0, 0.9));
            for (int i = -1; i <= 1; i++) DenGlobEntity.shootAt(this, t, DenGlobEntity.Kind.EMBER, from, i * 9, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.75F, 1.35F);
        } else if (id.equals("call_the_roll")) {
            playSound(SoundEvents.BELL_BLOCK, 2.0F, 0.5F);
            for (Monster m : choir(sl)) {
                m.heal(m instanceof DenBossEntity ? 0 : m.getMaxHealth() * DenRules.ROLL_CALL_HEAL);
                m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, DenRules.ROLL_CALL_TICKS, 0));
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, DenRules.ROLL_CALL_TICKS, 0));
                if (m.getTarget() == null) m.setTarget(t);
                sl.sendParticles(ParticleTypes.FLAME, m.getX(), m.getY(0.5), m.getZ(), 18, m.getBbWidth() * 0.5, m.getBbHeight() * 0.35, m.getBbWidth() * 0.5, 0.03);
            }
        }
    }

    @Override
    protected void waveServerTick() {
        if (tickCount % 6 == 0 && level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.1, getZ(), 1, 0.3, 0.1, 0.3, 0.005);
    }

    @Override public boolean fireImmune() { return true; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.EVOKER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.EVOKER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.EVOKER_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }
}
