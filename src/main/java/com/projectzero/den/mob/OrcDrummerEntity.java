package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.mobs.orc.AbstractOrcEntity;
import com.projectzero.wave.base.WaveHostile;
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

/**
 * Orc War Drummer (the Warhold): stays behind the line and beats time. Every orc and warg that hears him hits
 * harder and moves faster for a few seconds; stagger him or kill him first and the rhythm stops.
 */
public class OrcDrummerEntity extends WaveHostile {
    public static final String MOB_KEY = "orc_drummer";
    private int nextDrum = 40;
    private int beating;

    public OrcDrummerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 14);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.DRUMMER_HEALTH, DenRules.DRUMMER_ATTACK, DenRules.DRUMMER_SPEED, 26)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 7.0, true); }
    @Override protected String styleFor(String id) { return "slam"; }
    @Override public boolean canStartAttack(LivingEntity target) { return beating <= 0; }
    @Override protected boolean canFightNow() { return beating <= 0; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase == EnemyAttackPhase.WINDUP) beating = 0;
    }

    @Override
    protected void waveServerTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        if (beating > 0) {
            if (com.projectzero.combat.PoiseService.isStaggered(this)) {
                beating = 0;
                playAction(ACT_NONE, 0);
                return;
            }
            getNavigation().stop();
            if (beating % 10 == 0) {
                playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 3.0F, beating % 20 == 0 ? 0.5F : 0.65F);
                sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + 2.6, getZ(), 2, 0.6, 0.2, 0.6, 1);
            }
            if (--beating == 0) rally(sl);
            return;
        }
        if (getTarget() != null && attackController.isIdle() && --nextDrum <= 0) {
            nextDrum = DenRules.DRUM_INTERVAL;
            beating = DenRules.DRUM_BEAT_TICKS;
            playAction(ACT_SPECIAL, DenRules.DRUM_BEAT_TICKS);
        }
    }

    private void rally(ServerLevel level) {
        for (Monster m : level.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(DenRules.DRUM_RANGE), OrcDrummerEntity::hears)) {
            m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, DenRules.DRUM_BUFF_TICKS, 0));
            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, DenRules.DRUM_BUFF_TICKS, 0));
            if (m.getTarget() == null && getTarget() != null) m.setTarget(getTarget());
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, m.getX(), m.getY(1.05), m.getZ(), 2, 0.3, 0.1, 0.3, 0);
        }
    }

    private static boolean hears(Monster m) {
        return m instanceof AbstractOrcEntity || m instanceof com.projectzero.mobs.orc.WargEntity || m instanceof UrzhakEntity;
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PIGLIN_BRUTE_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PIGLIN_BRUTE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PIGLIN_BRUTE_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
}
