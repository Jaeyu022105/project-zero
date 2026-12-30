package com.projectzero.lords;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.affinity.DamageTag;
import com.projectzero.affinity.AilmentService;
import com.projectzero.den.mob.DenGlobEntity;
import com.projectzero.myth.LiftGrab;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Vyre, the venom mother of the Shattered Sky Plateau: the largest of the wyverns, on a slab of rock that floats. Her tail
 * and breath poison, she calls her brood, and she picks people up to let them go.
 */
public class VyreEntity extends WingedLord {
    private boolean carrying;

    public VyreEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, LordRules.Lord.VYRE, BossEvent.BossBarColor.GREEN);
        addPart("head", 2.4F, 2.2F, 1.2F, 6.0, 6.0);
        addPart("neck", 2.2F, 2.6F, 1.0F, 3.4, 4.6);
        addPart("tail", 2.6F, 2.4F, 0.85F, -4.6, 2.4);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 5.0, true); }
    @Override protected SoundEvent roar() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENDER_DRAGON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ENDER_DRAGON_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public float getVoicePitch() { return 0.75F; }
    @Override protected ParticleOptions diveLook() { return ParticleTypes.WITCH; }
    @Override protected double diveRadius() { return 5.5; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "tail_sting" -> "sting";
            case "venom_breath" -> "spit";
            case "brood_call" -> "call";
            case "wing_slam" -> "wingslam";
            case "sky_hunt", "wing_gust" -> "gust";
            case "tail_whirl" -> "sweep";
            default -> "bite";
        };
    }

    @Override public boolean canPickAttack(com.projectzero.combat.enemy.EnemyAttack a, LivingEntity t) {
        return !(a.id().equals("brood_call") && helperCount() >= 2) && super.canPickAttack(a, t);
    }

    private void venom(LivingEntity e) { AilmentService.applyElementalAilment(DamageTag.BLIGHT, e, this); }

    @Override
    public void onAttackHit(com.projectzero.combat.enemy.EnemyAttack attack, LivingEntity target) {
        super.onAttackHit(attack, target);
        if (attack.id().startsWith("tail")) venom(target);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        boolean two = bossPhase() >= 2;
        switch (id) {
            case "wing_slam" -> slamRound(sl, position().add(facing().scale(4.5)), 4.4, 1.2, 1.0, null);
            case "venom_breath" -> {
                volley(DenGlobEntity.Kind.VENOM, mouth(6, 6.2), two ? 9 : 6, 7F, 0.5, 1.5F);
                for (int i = -1; i <= 1; i++) row(position().add(facing().scale(8)), facing().yRot(i * 0.3F), 4, 3, 1.9, 14, 5, 0.5, ParticleTypes.WITCH, this::venom);
            }
            case "wing_gust" -> gust(sl, LordRules.GUST_REACH, LordRules.GUST_PUSH, ParticleTypes.CLOUD);
            case "sky_hunt" -> takeOff(sl, LordRules.CIRCLE_TICKS);
            case "brood_call" -> {
                for (int i = helperCount(); i < 2; i++) callHelper(sl, ModEntities.YOUNG_WYVERN.get(), position().add(facing().yRot(i == 0 ? 1.8F : -1.8F).scale(7)));
            }
            default -> { }
        }
    }

    @Override
    protected void circling(ServerLevel level, LivingEntity target, int n) {
        if (n % 30 == 15) {
            volley(DenGlobEntity.Kind.VENOM, position().add(0, 2, 0), bossPhase() >= 2 ? 4 : 2, 12F, 0.5, 1.6F);
            cry(SoundEvents.ENDER_DRAGON_SHOOT, 1.4F, 1.2F);
        }
    }

    @Override
    protected void struck(ServerLevel level, Vec3 at) {
        slamRound(level, at, diveRadius(), 1.0, 0.6, this::venom);
        if (bossPhase() < 2) return;
        // in the second half her claws close on whoever is under them
        for (LivingEntity e : foes(at, 3.8, 3)) {
            if (LiftGrab.tryLift(this, e, LordRules.CARRY_HEIGHT, LordRules.CARRY_TICKS, 200)) {
                carrying = true;
                setNoGravity(true);
                return;
            }
        }
    }

    @Override protected boolean busy() { return carrying || super.busy(); }

    @Override
    protected void lordTick(ServerLevel level) {
        super.lordTick(level);
        if (carrying && !LiftGrab.isLifting(this)) {
            carrying = false;
            setNoGravity(false);
        }
    }

    @Override
    public void resetFight() {
        LiftGrab.releaseGrabber(this);
        carrying = false;
        super.resetFight();
    }
}
