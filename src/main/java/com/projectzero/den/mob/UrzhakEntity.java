package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.registry.ModEntities;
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
 * Urzhak, the Highcaller (B and A rank, the Orc Warhold). He keeps his distance behind fire that walks along the
 * ground and embers thrown from the staff, calls brutes to stand in front of him, and is weakest once someone gets
 * close. In his second half three spirits circle him and throw embers on their own.
 */
public class UrzhakEntity extends DenBossEntity {
    public static final String MOB_KEY = "urzhak";

    public UrzhakEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 260, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.URZHAK_HEALTH, DenRules.URZHAK_ATTACK, DenRules.URZHAK_SPEED, DenRules.URZHAK_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.05, 7.0, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "staff_sweep" -> "claw";
            case "walking_fire", "ember_fan" -> "cast";
            case "war_call" -> "call";
            default -> "slam";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !attack.id().equals("war_call") || helperCount() < 2;
    }

    private Vec3 staffHead() {
        return position().add(facing().scale(1.2)).add(0, 4.0, 0);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (!(level() instanceof ServerLevel sl) || phase != EnemyAttackPhase.STRIKE) return;
        LivingEntity t = getTarget();
        switch (id) {
            case "ember_fan" -> volley(DenGlobEntity.Kind.EMBER, staffHead(), bossPhase() >= 2 ? 5 : 3, 12F, 0.65, 1.4F);
            case "walking_fire" -> {
                Vec3 d = t != null ? t.position().subtract(position()).multiply(1, 0, 1).normalize() : facing();
                int lines = bossPhase() >= 2 ? 3 : 1;
                for (int k = 0; k < lines; k++) {
                    Vec3 dir = d.yRot((k - (lines - 1) * 0.5F) * 0.6F);
                    for (int i = 0; i < 6; i++) {
                        mark(position().add(dir.scale(3 + i * 2.6)), 1.7, 12 + i * 4, 0.9, ParticleTypes.FLAME,
                                e -> e.igniteForSeconds(3), null);
                    }
                }
            }
            case "staff_quake" -> puff(DUST, 30, 2.6);
            case "war_call" -> {
                for (int i = 0; i < 2; i++) {
                    double side = i == 0 ? 0.9 : -0.9;
                    callHelper(sl, i == 0 ? ModEntities.ORC_BRUTE.get() : ModEntities.ORC_RAVAGER.get(),
                            position().add(facing().yRot((float) side).scale(4)));
                }
                for (Monster m : sl.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(16), m -> sameSide(this, m) && m != this)) {
                    m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, DenRules.DRUM_BUFF_TICKS, 0));
                }
            }
            default -> { }
        }
    }

    @Override
    protected void fightTick(ServerLevel level) {
        if (bossPhase() < 2 || getTarget() == null || !canFightNow() || tickCount % DenRules.SPIRIT_EMBER_INTERVAL != 0) return;
        double a = tickCount * 0.08;
        volley(DenGlobEntity.Kind.EMBER, position().add(Math.cos(a) * 1.4, 3.0, Math.sin(a) * 1.4), 1, 0, 0.45, 1.1F);
    }

    @Override protected SoundEvent roar() { return SoundEvents.RAVAGER_ROAR; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PIGLIN_BRUTE_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PIGLIN_BRUTE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PIGLIN_BRUTE_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }
    @Override public String debugLabel() { return "Urzhak"; }
}
