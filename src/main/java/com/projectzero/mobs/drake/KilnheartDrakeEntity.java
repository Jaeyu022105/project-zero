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
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * The Kilnheart (DESIGN-DOCUMENT.md §26h): the ember drake planned for the Under Reach, a low, broad drake with a
 * furnace behind its ribs. Until that realm is open it lives by the lava rivers of the fourth continent.
 *
 * <p>Wades through lava, flies seldom and low, and fights on foot: {@code horn_charge}, {@code fire_breath},
 * {@code tail_slam} and {@code vent_burst}, when the vents along its back blow open and burn everything round it.
 */
public class KilnheartDrakeEntity extends RoamingWyrmEntity {
    public KilnheartDrakeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.KILNHEART_DRAKE, new Roam(18.0, 9.0, 0.30, 500, 2400, 0.75, false));
        this.maneuvers = new WyrmManeuvers(this, new WyrmManeuvers.Kit("fire_breath", null, "wing_buffet", WyrmRules.KILNHEART_BREATH_RANGE, 0.36, true));
        this.setPathfindingMalus(PathType.LAVA, 0.0F);
        this.setPathfindingMalus(PathType.DANGER_FIRE, 0.0F);
        this.setPathfindingMalus(PathType.DAMAGE_FIRE, 0.0F);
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
            inCone(sl, WyrmRules.KILNHEART_BREATH_RANGE, 0.45, this::burn);
        } else if ("vent_burst".equals(attack.id())) {
            if (phase == EnemyAttackPhase.WINDUP) {
                this.setSpecialFlashTicks(14);
                sl.playSound(null, this.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.4F, 0.5F);
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + getBbHeight(), getZ(), 24, 1.2, 0.3, 1.2, 0.03);
            } else if (phase == EnemyAttackPhase.STRIKE) {
                double r = 6.0;
                for (int i = 0; i < 48; i++) {
                    double a = i * Mth.TWO_PI / 48.0;
                    sl.sendParticles(ParticleTypes.FLAME, getX() + Math.cos(a) * r * 0.45, getY() + 0.7, getZ() + Math.sin(a) * r * 0.45,
                            0, Math.cos(a), 0.12, Math.sin(a), 0.42);
                }
                sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + getBbHeight() * 0.9, getZ(), 26, 1.0, 0.3, 1.0, 0.0);
            }
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("fire_breath".equals(attack.id()) || "horn_charge".equals(attack.id()) || "vent_burst".equals(attack.id())) burn(target);
    }

    private void burn(LivingEntity target) {
        target.igniteForSeconds(WyrmRules.KILNHEART_BURN_SECONDS);
        AilmentService.applyElementalAilment(DamageTag.SUN, target, this);
    }

    @Override
    protected boolean canStandOn(BlockState under) {
        return under.getFluidState().is(FluidTags.LAVA) || super.canStandOn(under);
    }

    @Override
    protected double chase() {
        return 1.05;
    }

    /** Smoke from the vents along the back, more of it with the fire up. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide() || this.isInWater()) return;
        boolean hot = this.isBreathing() || !this.syncedAttackId().isEmpty();
        if (this.random.nextInt(hot ? 2 : 7) != 0) return;
        float s = this.getScale();
        Vec3 along = Vec3.directionFromRotation(0F, this.yBodyRot).scale((this.random.nextFloat() - 0.55) * 1.3 * s);
        Vec3 at = this.position().add(along).add(0, this.getBbHeight() * 0.98, 0);
        this.level().addParticle(hot ? ParticleTypes.LARGE_SMOKE : ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, 0, 0.035, 0);
        if (hot) this.level().addParticle(ParticleTypes.FLAME, at.x, at.y, at.z, 0, 0.05, 0);
    }

    public static boolean canSpawnKilnheart(EntityType<KilnheartDrakeEntity> type, ServerLevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnRoaming(WyrmKind.KILNHEART_DRAKE, 40, level, spawnType, pos, random);
    }
}
