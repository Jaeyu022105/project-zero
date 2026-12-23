package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Velmira, the Pale Weaver (D and C rank, the Pale Hollow). Long front legs rake in twos, a net of silk holds a
 * hunter who stands off, and she leaps onto a marked spot. From half health her silk falls in patches that slow
 * whoever stays in them.
 */
public class VelmiraEntity extends DenBossEntity {
    public static final String MOB_KEY = "velmira";

    public VelmiraEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 180, BossEvent.BossBarColor.WHITE);
        addPart("head", 1.5F, 1.4F, 1.2F, 1.9, 1.3);
        addPart("abdomen", 2.6F, 2.4F, 1.0F, -2.6, 1.4);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.VELMIRA_HEALTH, DenRules.VELMIRA_ATTACK, DenRules.VELMIRA_SPEED, DenRules.VELMIRA_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 3.6, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "leg_rake", "leg_rake_back" -> "claw";
            case "silk_net" -> "spit";
            case "silk_drop" -> "pounce";
            case "brood_call", "silk_fall" -> "call";
            default -> "snap";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !attack.id().equals("brood_call") || helperCount() < 3;
    }

    private static void snare(LivingEntity e) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DenRules.WEB_SLOW_TICKS, 2));
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity t = getTarget();
        if (id.equals("silk_drop") && phase == EnemyAttackPhase.SIGNAL && t != null) {
            int air = 17;
            Vec3 d = t.position().subtract(position());
            setDeltaMovement(d.x / air * 1.1, 0.72, d.z / air * 1.1);
            hasImpulse = true;
            mark(t.position(), 3.6, air + 2, 1.2, ParticleTypes.WHITE_ASH, null, at -> puff(DUST, 24, 2.0));
        }
        if (phase != EnemyAttackPhase.STRIKE) return;
        switch (id) {
            case "silk_drop" -> setDeltaMovement(getDeltaMovement().multiply(1, 0, 1).add(0, -1.0, 0));
            case "brood_call" -> {
                for (int i = 0; i < 3; i++) {
                    double a = i * Math.PI * 2 / 3 + random.nextDouble();
                    callHelper(sl, ModEntities.SILKFANG_BROOD.get(), position().add(Math.cos(a) * 4, 0, Math.sin(a) * 4));
                }
            }
            case "silk_fall" -> {
                for (LivingEntity foe : foes(position(), 22, 8)) {
                    for (int i = 0; i < 4; i++) {
                        Vec3 at = i == 0 ? foe.position()
                                : foe.position().add(random.nextGaussian() * 4.5, 0, random.nextGaussian() * 4.5);
                        mark(at, 2.3, 26 + i * 6, 0.6, ParticleTypes.WHITE_ASH, VelmiraEntity::snare, null);
                    }
                }
            }
            default -> { }
        }
    }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 slow) {
        if (!state.is(Blocks.COBWEB)) super.makeStuckInBlock(state, slow);
    }

    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected void checkFallDamage(double y, boolean ground, BlockState state, BlockPos pos) {}
    @Override protected SoundEvent roar() { return SoundEvents.SPIDER_DEATH; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }
    @Override public String debugLabel() { return "Velmira"; }
}
