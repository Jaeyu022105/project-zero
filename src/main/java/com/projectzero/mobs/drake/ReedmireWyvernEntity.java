package com.projectzero.mobs.drake;

import com.projectzero.combat.enemy.EnemyAttack;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 2. Reedmire Wyvern (swamp wyvern, Rank B, 2.6 x 1.4, HP 140, DESIGN-DOCUMENT.md §26d).
 *
 * <p>Swims half-submerged in sunken marshes and ambushes players who step within 14 blocks.
 * Uses short low glides (no high soaring flight) and fights with {@code venom_glob},
 * {@code lunge_bite}, and {@code tail_sweep}.
 */
public class ReedmireWyvernEntity extends AbstractWyrmEntity {
    public ReedmireWyvernEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.REEDMIRE_WYVERN);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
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
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;
        if (this.isVehicle()) return;
        if (runTamedCompanion()) return;

        LivingEntity target = this.getTarget();
        if (!isTamed() && (target == null || !target.isAlive())) {
            // Half-submerged ambush wait: wake when a player enters 14 blocks.
            List<Player> nearby = this.level().getEntitiesOfClass(Player.class,
                    this.getBoundingBox().inflate(WyrmRules.REEDMIRE_AMBUSH_RADIUS),
                    p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && canAutoAggroPlayer(p));
            if (!nearby.isEmpty()) {
                this.setTarget(nearby.get(0));
            }
        }

        if (this.isInWater()) {
            this.setMoveState(WyrmKind.MoveState.SWIMMING);
            if (target != null && target.isAlive()) {
                // Strong swim burst toward prey.
                Vec3 to = target.position().subtract(this.position());
                double horiz = Math.hypot(to.x, to.z);
                if (horiz > 1.5) {
                    Vec3 dir = new Vec3(to.x / horiz, 0.0, to.z / horiz);
                    double dy = Math.clamp((target.getY() - this.getY()) * 0.08, -0.08, 0.12);
                    this.setDeltaMovement(this.getDeltaMovement().scale(0.8).add(dir.scale(0.11)).add(0.0, dy, 0.0));
                }
            } else {
                // Lie low, half-submerged at water surface.
                Vec3 dm = this.getDeltaMovement();
                this.setDeltaMovement(dm.x * 0.85, Math.min(dm.y, 0.01), dm.z * 0.85);
            }
        } else if (!this.onGround() && this.getDeltaMovement().y < -0.05) {
            // Short low glide instead of heavy falling.
            this.setMoveState(WyrmKind.MoveState.GLIDING);
            Vec3 dm = this.getDeltaMovement();
            this.setDeltaMovement(dm.x, Math.max(dm.y, -0.16), dm.z);
        } else {
            this.setMoveState(WyrmKind.MoveState.GROUND);
        }
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive()) return;
        double distSq = this.distanceToSqr(target);
        if (distSq > 16.0) {
            this.getNavigation().moveTo(target, 1.15);
            // Low short glide-hop across marsh pools when chasing at mid range.
            if (this.onGround() && !this.isInWater() && distSq > 49.0 && distSq < 196.0 && this.tickCount % 50 == 0) {
                Vec3 to = target.position().subtract(this.position());
                double h = Math.max(0.1, Math.hypot(to.x, to.z));
                this.setDeltaMovement(to.x / h * 0.55, 0.42, to.z / h * 0.55);
                this.setMoveState(WyrmKind.MoveState.GLIDING);
            }
        }
    }

    @Override
    public boolean invertAttackFacing(EnemyAttack attack) {
        return "tail_sweep".equals(attack.id());
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    public static boolean canSpawnReedmire(EntityType<ReedmireWyvernEntity> type, ServerLevelAccessor level,
                                           MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWNER) {
            return true;
        }
        boolean nearWater = level.getFluidState(pos).is(FluidTags.WATER)
                || level.getFluidState(pos.below()).is(FluidTags.WATER)
                || level.getBlockState(pos.below()).isSolid();
        if (!nearWater) return false;
        return canSpawnWild(WyrmKind.REEDMIRE_WYVERN, level, spawnType, pos, random);
    }
}
