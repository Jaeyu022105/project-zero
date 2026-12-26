package com.projectzero.gods;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenGlobEntity;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The war god. He never stops coming: thrusts, sweeps, the shield, a charge across the arena. Whatever is shot at him from
 * the front while he is not striking glances off the shield. In his second half he calls two sworn swords and spears rain.
 */
public class AresEntity extends GodEntity {
    public AresEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, God.ARES, BossEvent.BossBarColor.RED);
    }

    @Override protected void registerGoals() { standardGoals(1.25, 3.4, true); }
    @Override protected SoundEvent roar() { return SoundEvents.RAVAGER_ROAR; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WARDEN_DEATH; }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "spear_thrust" -> "thrust";
            case "spear_sweep" -> "claw";
            case "shield_bash" -> "shove";
            case "charge" -> "dash";
            case "spear_throw" -> "shoot";
            case "war_call" -> "call";
            default -> "invoke";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return !attack.id().equals("war_call") || helperCount() < 1;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        switch (id) {
            case "spear_throw" -> volley(DenGlobEntity.Kind.SPEAR, position().add(facing().scale(1.8)).add(0, 4.8, 0), bossPhase() >= 2 ? 5 : 2, 9F, 0.85, 2.3F);
            case "war_call" -> {
                for (int side = -1; side <= 1; side += 2) callHelper(sl, ModEntities.VOWLESS_SWORN.get(), position().add(facing().yRot(side * 1.1F).scale(5)));
                puff(ParticleTypes.ANGRY_VILLAGER, 12, 2);
            }
            case "red_rain" -> {
                // rows of spears march over the arena; the gap between two rows is wide enough to stand in
                Vec3 ahead = facing(), side = ahead.yRot((float) Math.PI / 2);
                for (int row = 0; row < 6; row++) for (int i = -4; i <= 4; i++) {
                    Vec3 at = position().add(ahead.scale(row * 4.4 - 8)).add(side.scale(i * 3.4 + (row % 2) * 1.7));
                    mark(at, 1.5, 18 + row * 9, 0.9, ParticleTypes.CRIT, null, p -> fall(sl, p));
                }
            }
            default -> { }
        }
    }

    private static void fall(ServerLevel level, Vec3 p) {
        for (int i = 0; i < 6; i++) level.sendParticles(ParticleTypes.CRIT, p.x, p.y + i * 0.7, p.z, 2, 0.05, 0.2, 0.05, 0.05);
        level.playSound(null, p.x, p.y, p.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.HOSTILE, 0.6F, 0.8F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!asleep() && source.is(DamageTypeTags.IS_PROJECTILE) && syncedAttackPhase() == EnemyAttackPhase.IDLE && source.getSourcePosition() != null) {
            Vec3 from = source.getSourcePosition().subtract(position()).multiply(1, 0, 1).normalize();
            if (from.dot(facing()) > 0.35) {
                amount *= 0.25F;
                level().playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.4F, 0.6F);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void godTick(ServerLevel level) {
        if (bossPhase() >= 2 && tickCount % 4 == 0) level.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 6.4, getZ(), 2, 0.3, 0.2, 0.5, 0.02);
    }
}
