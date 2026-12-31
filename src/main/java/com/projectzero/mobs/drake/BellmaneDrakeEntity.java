package com.projectzero.mobs.drake;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
 * The Bellmane (DESIGN-DOCUMENT.md §26h): a heavy, broad-faced drake with a curled mane and a bronze bell at its
 * throat, that watches over the old temples of the mountain continent. People carve its likeness at their gates,
 * and it stands so still that travellers take it for one of them ({@link com.projectzero.mobs.drake.habits.WyrmHabit#STATUE}).
 *
 * <p>No breath: {@code bell_roar} rings the bell and the ground jumps away in a ring, the paws strike twice
 * ({@code claw_combo_1}, {@code claw_combo_2}), {@code mane_pounce} lands on top of you, {@code tail_slam} covers its back.
 */
public class BellmaneDrakeEntity extends RoamingWyrmEntity {
    public BellmaneDrakeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.BELLMANE_DRAKE, new Roam(16.0, 10.0, 0.32, 500, 2600, 0.7, false));
        this.maneuvers = new WyrmManeuvers(this, new WyrmManeuvers.Kit(null, "dive_strike", "wing_buffet", 6.0, 0.38, true));
    }

    @Override
    protected double chase() {
        return 1.1;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        switch (attack.id()) {
            case "dive_strike" -> diveStrike(phase, 0.8F);
            case "bell_roar" -> {
                Vec3 bell = this.position().add(Vec3.directionFromRotation(0F, this.getYRot()).scale(getBbWidth() * 0.5))
                        .add(0, getBbHeight() * 0.7, 0);
                if (phase == EnemyAttackPhase.WINDUP) {
                    this.setSpecialFlashTicks(14);
                    sl.playSound(null, this.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2.0F, 0.7F);
                } else if (phase == EnemyAttackPhase.STRIKE) {
                    sl.playSound(null, this.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3.0F, 0.5F);
                    for (int ring = 1; ring <= 2; ring++) {
                        for (int i = 0; i < 40; i++) {
                            double a = i * Mth.TWO_PI / 40.0;
                            sl.sendParticles(ParticleTypes.WAX_ON, bell.x, bell.y, bell.z, 0, Math.cos(a), 0.02 * ring, Math.sin(a), 9.0 * ring);
                        }
                    }
                }
            }
            case "mane_pounce" -> {
                LivingEntity target = this.getTarget();
                if (phase != EnemyAttackPhase.STRIKE || target == null) return;
                Vec3 to = target.position().subtract(this.position());
                double h = Math.max(0.1, to.horizontalDistance());
                this.setDeltaMovement(to.x / h * 0.9, 0.44, to.z / h * 0.9);
            }
            default -> { }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("bell_roar".equals(attack.id())) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WyrmRules.BELLMANE_DAZE_TICKS, 0));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WyrmRules.BELLMANE_DAZE_TICKS, 1));
        }
    }

    public static boolean canSpawnBellmane(EntityType<BellmaneDrakeEntity> type, ServerLevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnRoaming(WyrmKind.BELLMANE_DRAKE, 60, level, spawnType, pos, random);
    }
}
