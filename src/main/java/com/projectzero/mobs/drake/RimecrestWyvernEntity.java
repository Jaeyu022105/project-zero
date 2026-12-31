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
 * 3. Rimecrest Wyvern (glacial wyvern, Rank A, 2.8 x 1.8, HP 180, DESIGN-DOCUMENT.md §26d).
 *
 * <p>Soars high over frozen plains and comes down on the snow to walk, roll and rest ({@link RoamingWyrmEntity}).
 * Wing-fold {@code dive_strike}, cone {@code ice_shard_breath} that slows, and a launching {@code wing_buffet}.
 */
public class RimecrestWyvernEntity extends RoamingWyrmEntity {
    public RimecrestWyvernEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.RIMECREST_WYVERN, new Roam(16.0, WyrmRules.RIMECREST_CRUISE_ALTITUDE, 0.36, 900, 1300, 0.85, true));
        this.maneuvers = new WyrmManeuvers(this, new WyrmManeuvers.Kit("ice_shard_breath", "dive_strike", "wing_buffet", WyrmRules.RIMECREST_BREATH_RANGE, 0.42, false));
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        if ("dive_strike".equals(attack.id())) {
            diveStrike(phase, 1.35F);
            if (phase == EnemyAttackPhase.WINDUP) sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.0, getZ(), 12, 0.8, 0.5, 0.8, 0.04);
        } else if ("ice_shard_breath".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE) {
            inCone(sl, WyrmRules.RIMECREST_BREATH_RANGE, 0.45, this::chill);
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("ice_shard_breath".equals(attack.id()) || "dive_strike".equals(attack.id())) chill(target);
    }

    private void chill(LivingEntity target) {
        AilmentService.applyElementalAilment(DamageTag.FROST, target, this);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WyrmRules.RIMECREST_SLOW_TICKS, 0));
    }

    public static boolean canSpawnRimecrest(EntityType<RimecrestWyvernEntity> type, ServerLevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnRoaming(WyrmKind.RIMECREST_WYVERN, 60, level, spawnType, pos, random);
    }
}
