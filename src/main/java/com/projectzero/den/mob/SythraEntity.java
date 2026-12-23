package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Sythra, the Ringed Coil (C and B rank, the Serpent Mire). A long, narrow, very fast bite from above; a tail that
 * clears everything around her; coils that drag a hunter in before they close. Her rings burn brighter from half
 * health, and venom starts to rain.
 */
public class SythraEntity extends DenBossEntity {
    public static final String MOB_KEY = "sythra";

    public SythraEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 230, BossEvent.BossBarColor.BLUE);
        addPart("head", 1.6F, 1.4F, 1.3F, 1.3, 4.0);
        addPart("coil", 1.6F, 1.4F, 0.9F, -2.4, 0.0);
        addPart("coil_mid", 1.6F, 1.4F, 0.9F, -4.4, 0.0);
        addPart("tail", 1.4F, 1.2F, 0.8F, -6.4, 0.0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.SYTHRA_HEALTH, DenRules.SYTHRA_ATTACK, DenRules.SYTHRA_SPEED, DenRules.SYTHRA_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 4.5, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "tail_whirl", "closing_coils" -> "sweep";
            case "venom_fan" -> "spit";
            case "venom_rain" -> "call";
            default -> "bite";
        };
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (id.equals("closing_coils") && phase == EnemyAttackPhase.SIGNAL) {
            // The pull is the warning: roll or run out before the coils close.
            for (LivingEntity e : foes(position(), DenRules.COIL_PULL_RANGE, 4)) {
                Vec3 in = position().subtract(e.position()).multiply(1, 0, 1);
                if (in.lengthSqr() > 4) {
                    e.setDeltaMovement(e.getDeltaMovement().add(in.normalize().scale(0.75)));
                    e.hurtMarked = true;
                }
            }
            puff(ParticleTypes.CLOUD, 30, 3);
        }
        if (phase != EnemyAttackPhase.STRIKE) return;
        switch (id) {
            case "venom_fan" -> volley(DenGlobEntity.Kind.VENOM, position().add(facing().scale(2.4)).add(0, 4.2, 0),
                    bossPhase() >= 2 ? 5 : 3, 11F, 0.6, 1.3F);
            case "tail_whirl" -> puff(DUST, 24, 3.2);
            case "venom_rain" -> {
                for (LivingEntity foe : foes(position(), 24, 8)) {
                    for (int i = 0; i < 6; i++) {
                        Vec3 at = i == 0 ? foe.position()
                                : foe.position().add(random.nextGaussian() * 5, 0, random.nextGaussian() * 5);
                        mark(at, 2.0, 22 + i * 5, 0.6, ParticleTypes.WITCH,
                                e -> e.addEffect(new MobEffectInstance(MobEffects.POISON, DenRules.VENOM_TICKS, 0)), null);
                    }
                }
            }
            default -> { }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if (attack.id().equals("fang_strike")) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, DenRules.VENOM_TICKS, 0));
        }
    }

    @Override protected SoundEvent roar() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.CAT_HISS; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 0.6F; }
    @Override public String debugLabel() { return "Sythra"; }
}
