package com.projectzero.gods;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The keeper of the dead. Hands come out of the floor to hold the living still, her breath freezes, and her dead stand up
 * for her; as long as one of them stands, her wounds close. In her second half she steps through her own shadow.
 */
public class HelEntity extends GodEntity {
    public HelEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, God.HEL, BossEvent.BossBarColor.PURPLE);
    }

    @Override protected void registerGoals() { standardGoals(0.95, 6.0, true); }
    @Override protected SoundEvent roar() { return SoundEvents.WITHER_SPAWN; }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s) { return SoundEvents.WITHER_SKELETON_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WITHER_DEATH; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "rake_sweep" -> "claw";
            case "rake_drag" -> "haul";
            case "grave_hands" -> "invoke";
            case "cold_breath" -> "spit";
            case "call_dead" -> "call";
            default -> "slam";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !attack.id().equals("call_dead") || helperCount() < 1;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity t = getTarget();
        boolean two = bossPhase() >= 2;
        if (id.equals("shadow_step") && phase == EnemyAttackPhase.SIGNAL && t != null) {
            step(sl, t);
            return;
        }
        if (phase != EnemyAttackPhase.STRIKE) return;
        switch (id) {
            case "rake_drag" -> {
                for (LivingEntity e : foes(position().add(facing().scale(7)), 6.5, 5)) draw(e, 1.5);
            }
            case "grave_hands" -> {
                for (LivingEntity e : foes(position(), 30, 10)) {
                    hands(e.position(), 24);
                    if (two) for (int i = 0; i < 4; i++) hands(e.position().add(new Vec3(4.2, 0, 0).yRot(i * (float) Math.PI / 2 + 0.6F)), 34);
                }
            }
            case "cold_breath" -> {
                Vec3 d = t != null ? t.position().subtract(position()).multiply(1, 0, 1).normalize() : facing();
                for (int i = 0; i < 7; i++) {
                    double wide = 0.35 + i * 0.12;
                    for (int s = -1; s <= 1; s++) {
                        Vec3 at = position().add(d.scale(3.5 + i * 2.3)).add(d.yRot((float) Math.PI / 2).scale(s * wide * 4));
                        mark(at, 1.4 + i * 0.14, 8 + i * 4, 0.6, ParticleTypes.SNOWFLAKE, e -> {
                            e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 120, e.getTicksFrozen() + 90));
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                        }, null);
                    }
                }
                sl.playSound(null, blockPosition(), SoundEvents.POWDER_SNOW_BREAK, SoundSource.HOSTILE, 2.5F, 0.5F);
            }
            case "call_dead" -> {
                for (int i = 0; i < 3; i++) callHelper(sl, ModEntities.RIME_HUSK.get(), position().add(facing().yRot((i - 1) * 1.3F).scale(5)));
            }
            default -> { }
        }
    }

    private void hands(Vec3 at, int ticks) {
        mark(at, 1.9, ticks, 0.8, ParticleTypes.SCULK_SOUL, e -> {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 5));
            e.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
        }, p -> {
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SOUL, p.x, p.y + 0.4, p.z, 14, 0.8, 0.3, 0.8, 0.03);
        });
    }

    /** Out of the shadow behind {@code t}, if there is floor and room. */
    private void step(ServerLevel level, LivingEntity t) {
        Vec3 look = t.getLookAngle().multiply(1, 0, 1).normalize();
        for (double back : new double[]{4.2, 3.2, -4.2}) {
            Vec3 to = t.position().subtract(look.scale(back));
            if (to.distanceToSqr(arenaMiddle()) > GodRules.FIGHT_RANGE * GodRules.FIGHT_RANGE) continue;
            if (!level.noCollision(this, getDimensions(getPose()).makeBoundingBox(to.add(0, 0.1, 0)))) continue;
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 3, getZ(), 70, 0.9, 2, 0.9, 0.02);
            teleportTo(to.x, to.y + 0.1, to.z);
            lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.FEET, t.position());
            level.sendParticles(ParticleTypes.SQUID_INK, to.x, to.y + 3, to.z, 70, 0.9, 2, 0.9, 0.02);
            level.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.6F, 0.4F);
            return;
        }
    }

    @Override
    protected void godTick(ServerLevel level) {
        if (tickCount % 6 == 0) level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 1, getZ(), 1, 1.2, 0.6, 1.2, 0.01);
        if (tickCount % 20 == 0 && helperCount() > 0 && getHealth() < getMaxHealth()) {
            heal(2F * helperCount());
            level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 4, getZ(), 5, 0.8, 1.4, 0.8, 0.03);
        }
    }
}
