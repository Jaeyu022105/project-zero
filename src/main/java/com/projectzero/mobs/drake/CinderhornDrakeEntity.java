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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 5. Cinderhorn Drake (fire drake, Rank A, 3.6 x 2.4, HP 300, DESIGN-DOCUMENT.md §26d).
 *
 * <p>Heavy four-legged winged volcanic drake. Circles wide in the sky, comes down to walk and to sit by its lava
 * ({@link RoamingWyrmEntity}), and lands to fight with an unparryable, dodge-rollable {@code horn_charge},
 * {@code fire_breath}, {@code wing_buffet}, and {@code tail_slam}.
 */
public class CinderhornDrakeEntity extends RoamingWyrmEntity {
    public CinderhornDrakeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.CINDERHORN_DRAKE, new Roam(WyrmRules.CINDERHORN_CIRCLE_RADIUS, WyrmRules.CINDERHORN_CRUISE_ALTITUDE, 0.36, 1000, 1200, 0.8, false));
        this.maneuvers = new WyrmManeuvers(this, new WyrmManeuvers.Kit("fire_breath", null, "wing_buffet", WyrmRules.CINDERHORN_BREATH_RANGE, 0.42, true));
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        if ("horn_charge".equals(attack.id())) {
            if (phase == EnemyAttackPhase.WINDUP) {
                this.setSpecialFlashTicks(12);
                sl.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.2F, 0.72F);
                sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.2, getZ(), 12, 0.9, 0.4, 0.9, 0.04);
            } else if (phase == EnemyAttackPhase.STRIKE) {
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.3, getZ(), 10, 0.8, 0.2, 0.8, 0.04);
            }
        } else if ("fire_breath".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE) {
            inCone(sl, WyrmRules.CINDERHORN_BREATH_RANGE, 0.45, this::burn);
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("fire_breath".equals(attack.id()) || "horn_charge".equals(attack.id())) burn(target);
    }

    private void burn(LivingEntity target) {
        target.igniteForSeconds(WyrmRules.CINDERHORN_BURN_SECONDS);
        AilmentService.applyElementalAilment(DamageTag.SUN, target, this);
    }

    public static boolean canSpawnCinderhorn(EntityType<CinderhornDrakeEntity> type, ServerLevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnRoaming(WyrmKind.CINDERHORN_DRAKE, 60, level, spawnType, pos, random);
    }
}
