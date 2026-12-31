package com.projectzero.lords;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.affinity.DamageTag;
import com.projectzero.affinity.AilmentService;
import com.projectzero.den.mob.DenGlobEntity;
import com.projectzero.registry.ModEntities;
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
 * The Rime Jarl of the Ice Cathedral, eleven blocks tall. Slow blows of an ice club that no guard stops, ground that
 * freezes in rows, and the frozen dead of his own hall to call on.
 */
public class RimeJarlEntity extends LordEntity {
    public RimeJarlEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, LordRules.Lord.RIME_JARL, BossEvent.BossBarColor.BLUE);
        addPart("legs", 3.6F, 4.0F, 0.9F, 0, 0);
        addPart("chest", 4.6F, 3.6F, 1.0F, 0, 5.0);
        addPart("head", 2.4F, 2.4F, 1.25F, 0.8, 8.6);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 5.2, true); }
    @Override protected SoundEvent roar() { return SoundEvents.WARDEN_ROAR; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WARDEN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PLAYER_HURT_FREEZE; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WARDEN_DEATH; }
    @Override public float getVoicePitch() { return 0.5F; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "club_sweep" -> "clubsweep";
            case "frozen_ground", "whiteout", "stamp" -> "quake";
            case "ice_throw" -> "invoke";
            case "hall_call" -> "call";
            default -> "clubslam";
        };
    }

    @Override public boolean canPickAttack(com.projectzero.combat.enemy.EnemyAttack a, LivingEntity t) {
        return !(a.id().equals("hall_call") && helperCount() >= 3) && super.canPickAttack(a, t);
    }

    private void freeze(LivingEntity e) {
        AilmentService.applyElementalAilment(DamageTag.FROST, e, this);
        e.setTicksFrozen(Math.max(e.getTicksFrozen(), 170));
    }

    @Override
    public void onAttackHit(com.projectzero.combat.enemy.EnemyAttack attack, LivingEntity target) {
        super.onAttackHit(attack, target);
        freeze(target);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        boolean two = bossPhase() >= 2;
        switch (id) {
            case "club_slam" -> {
                if (two) for (int i = -1; i <= 1; i++) row(position().add(facing().scale(7)), facing().yRot(i * 0.45F), 5, 2.8, 1.7, 8, 4, 0.6, ParticleTypes.SNOWFLAKE, this::freeze);
            }
            case "frozen_ground" -> {
                int rows = two ? 8 : 6;
                double turn = random.nextDouble() * Math.PI;
                for (int i = 0; i < rows; i++) {
                    double a = turn + i * Math.PI * 2 / rows;
                    row(position(), new Vec3(Math.cos(a), 0, Math.sin(a)), 9, 2.9, 1.8, 12, 5, 0.75, ParticleTypes.SNOWFLAKE, this::freeze);
                }
            }
            case "ice_throw" -> volley(DenGlobEntity.Kind.FROST, position().add(facing().scale(2)).add(0, 9, 0), two ? 7 : 5, 11F, 0.7, 1.6F);
            case "hall_call" -> {
                for (int i = 0; i < 3 && helperCount() < 3; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    callHelper(sl, ModEntities.RIME_HUSK.get(), position().add(Math.cos(a) * 10, 0, Math.sin(a) * 10));
                }
            }
            case "whiteout" -> {
                // the whole hall freezes but for the ground close to him and a few warm spots that show no snow
                for (int ring = 0; ring < 4; ring++) for (int i = 0; i < 8 + ring * 5; i++) {
                    if ((i + ring) % 4 == 0) continue;
                    double a = i * Math.PI * 2 / (8 + ring * 5), r = 7.5 + ring * 4.4;
                    mark(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 2.1, 34, 0.9, ParticleTypes.SNOWFLAKE, this::freeze, null);
                }
            }
            default -> { }
        }
    }

    @Override
    protected void lordTick(ServerLevel level) {
        if (tickCount % 3 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 7, getZ(), 2, 2, 3, 2, 0.02);
    }
}
