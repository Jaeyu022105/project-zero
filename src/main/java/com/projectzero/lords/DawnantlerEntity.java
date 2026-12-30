package com.projectzero.lords;

import com.projectzero.combat.enemy.EnemyAttackPhase;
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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Dawnantler of the Elderwood: a stag as old as the ruins it guards. It gores and charges, its stamp sends snares of
 * root under everybody's feet, and its call wakes the trees. In the second half dawn burns in its antlers.
 */
public class DawnantlerEntity extends LordEntity {
    public DawnantlerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, LordRules.Lord.DAWNANTLER, BossEvent.BossBarColor.GREEN);
        addPart("head", 2.2F, 2.2F, 1.15F, 2.9, 4.2);
    }

    @Override protected SoundEvent roar() { return SoundEvents.HORSE_DEATH; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.HORSE_BREATHE; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.HORSE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.HORSE_DEATH; }
    @Override public float getVoicePitch() { return 0.55F; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "antler_charge" -> "charge";
            case "root_stamp", "ring_of_roots" -> "stomp";
            case "waking_call", "dawn_lances" -> "call";
            case "antler_sweep" -> "toss";
            default -> "bite";
        };
    }

    @Override public boolean canPickAttack(com.projectzero.combat.enemy.EnemyAttack a, LivingEntity t) {
        return !(a.id().equals("waking_call") && helperCount() >= LordRules.SLEEPERS) && super.canPickAttack(a, t);
    }

    private void snare(LivingEntity e) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LordRules.SNARE_TICKS, 5, false, true));
        e.setDeltaMovement(0, 0, 0);
        e.hurtMarked = true;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        boolean two = bossPhase() >= 2;
        switch (id) {
            case "root_stamp" -> {
                for (LivingEntity e : foes(position(), 26, 8)) {
                    mark(e.position(), 2.0, 20, 0.7, ParticleTypes.COMPOSTER, this::snare, null);
                    if (two) mark(e.position().add(e.getKnownMovement().scale(14)), 2.0, 34, 0.7, ParticleTypes.COMPOSTER, this::snare, null);
                }
                for (int i = -1; i <= 1; i++) row(position().add(facing().scale(4)), facing().yRot(i * 0.5F), 6, 2.6, 1.5, 12, 4, 0.75, ParticleTypes.COMPOSTER, this::snare);
            }
            case "ring_of_roots" -> {
                // two rings with a gap between them: the safe ground is where nobody likes to stand
                for (int ring = 0; ring < 2; ring++) for (int i = 0; i < 10 + ring * 8; i++) {
                    double a = i * Math.PI * 2 / (10 + ring * 8), r = 5 + ring * 6.5;
                    mark(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.7, 26 + ring * 16, 0.8, ParticleTypes.COMPOSTER, this::snare, null);
                }
            }
            case "dawn_lances" -> {
                for (LivingEntity e : foes(position(), 28, 10)) for (int i = 0; i < 4; i++) {
                    Vec3 at = e.position().add(e.getKnownMovement().scale(i * 9));
                    mark(at, 1.9, 20 + i * 9, 0.8, ParticleTypes.END_ROD, x -> x.igniteForSeconds(3), p -> sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 3, p.z, 40, 0.25, 3, 0.25, 0.02));
                }
            }
            case "waking_call" -> {
                for (int i = helperCount(); i < LordRules.SLEEPERS; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    callHelper(sl, ModEntities.ROOTWALKER.get(), position().add(Math.cos(a) * 9, 0, Math.sin(a) * 9));
                }
            }
            default -> { }
        }
    }

    @Override
    protected void lordTick(ServerLevel level) {
        if (tickCount % 4 == 0) level.sendParticles(bossPhase() >= 2 ? ParticleTypes.END_ROD : ParticleTypes.CHERRY_LEAVES, getX() + facing().x * 2.6, getY() + 5.6, getZ() + facing().z * 2.6, 1, 1.4, 0.8, 1.4, 0.01);
    }
}
