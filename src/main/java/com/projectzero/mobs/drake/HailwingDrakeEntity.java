package com.projectzero.mobs.drake;

import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * The Hailwing (DESIGN-DOCUMENT.md §32d): a four-winged frost drake of the Crystal Tundra, Ice Cathedral,
 * and Rimewatch heights.
 *
 * <p>The Rimecrest's frost in shorter puffs, and steadier lift and cheaper wing beats from its four wings
 * ({@link WyrmRules}).
 */
public class HailwingDrakeEntity extends RoamingWyrmEntity {
    public HailwingDrakeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.HAILWING, new Roam(18.0, WyrmRules.HAILWING_CRUISE_ALTITUDE, 0.34, 900, 1200, 0.85, true));
        this.maneuvers = new WyrmManeuvers(this, new WyrmManeuvers.Kit("frost_puff_breath", "dive_strike", "wing_buffet", WyrmRules.HAILWING_BREATH_RANGE, 0.40, false));
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        if ("dive_strike".equals(attack.id())) {
            diveStrike(phase, 1.2F);
            if (phase == EnemyAttackPhase.WINDUP) sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.0, getZ(), 12, 0.8, 0.5, 0.8, 0.04);
        } else if ("frost_puff_breath".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE) {
            inCone(sl, WyrmRules.HAILWING_BREATH_RANGE, 0.50, this::chill);
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("frost_puff_breath".equals(attack.id()) || "dive_strike".equals(attack.id())) chill(target);
    }

    private void chill(LivingEntity target) {
        AilmentService.applyElementalAilment(DamageTag.FROST, target, this);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WyrmRules.HAILWING_SLOW_TICKS, 0));
    }

    public static boolean canSpawnHailwing(EntityType<HailwingDrakeEntity> type, ServerLevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnRoaming(WyrmKind.HAILWING, 60, level, spawnType, pos, random);
    }
}
