package com.projectzero.mobs.drake;

import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * The Skerryfin (DESIGN-DOCUMENT.md §26h): a sea drake of the northern islands, dark above and white below, with a sail
 * down its back and a fluke for a tail. It comes down on the water as gladly as on the beach.
 *
 * <p>{@code brine_breath} is a jet of cold sea, {@code tail_surge} throws a wave behind it, {@code breach_lunge} is a leap
 * out of the water or off the sand with the jaws first, {@code claw_combo_1} and {@code claw_combo_2} follow on foot.
 */
public class SkerryfinDrakeEntity extends RoamingWyrmEntity {
    public SkerryfinDrakeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.SKERRYFIN_DRAKE, new Roam(26.0, 11.0, 0.40, 800, 1800, 0.85, false));
        this.maneuvers = new WyrmManeuvers(this, new WyrmManeuvers.Kit("brine_breath", "dive_strike", "wing_buffet", WyrmRules.SKERRYFIN_BREATH_RANGE, 0.42, true));
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public int getAirSupply() {
        return this.getMaxAirSupply();
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        switch (attack.id()) {
            case "dive_strike" -> diveStrike(phase, 1.0F);
            case "brine_breath" -> {
                if (phase == EnemyAttackPhase.STRIKE) inCone(sl, WyrmRules.SKERRYFIN_BREATH_RANGE, 0.5, this::soak);
            }
            case "tail_surge" -> {
                if (phase != EnemyAttackPhase.STRIKE) return;
                sl.playSound(null, this.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 1.6F, 0.6F);
                Vec3 back = Vec3.directionFromRotation(0F, this.getYRot() + 180F);
                for (int i = -12; i <= 12; i++) {
                    Vec3 d = back.yRot(i * 0.09F);
                    sl.sendParticles(ParticleTypes.SPLASH, getX() + d.x * 4.5, getY() + 0.5, getZ() + d.z * 4.5, 8, 0.3, 0.4, 0.3, 0.2);
                    sl.sendParticles(ParticleTypes.CLOUD, getX() + d.x * 4.0, getY() + 0.4, getZ() + d.z * 4.0, 0, d.x, 0.15, d.z, 0.3);
                }
            }
            case "breach_lunge" -> {
                LivingEntity target = this.getTarget();
                if (phase != EnemyAttackPhase.STRIKE || target == null) return;
                Vec3 to = target.position().subtract(this.position());
                double h = Math.max(0.1, to.horizontalDistance());
                this.setDeltaMovement(to.x / h * 1.0, this.isInWater() ? 0.62 : 0.4, to.z / h * 1.0);
                sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.4, getZ(), 40, 1.2, 0.3, 1.2, 0.3);
            }
            default -> { }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("brine_breath".equals(attack.id()) || "tail_surge".equals(attack.id())) soak(target);
    }

    private void soak(LivingEntity target) {
        target.extinguishFire();
        AilmentService.applyElementalAilment(DamageTag.FROST, target, this);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WyrmRules.SKERRYFIN_SOAK_TICKS, 0));
    }

    public static boolean canSpawnSkerryfin(EntityType<SkerryfinDrakeEntity> type, ServerLevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnRoaming(WyrmKind.SKERRYFIN_DRAKE, 58, level, spawnType, pos, random);
    }
}
