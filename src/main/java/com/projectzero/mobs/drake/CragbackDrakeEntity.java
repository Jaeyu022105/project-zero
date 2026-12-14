package com.projectzero.mobs.drake;

import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.drake.climb.ClimbMoveControl;
import com.projectzero.mobs.drake.climb.ClimbNavigation;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 4. Cragback Drake (mountain drake, Rank A, 3.0 x 2.0, HP 220, DESIGN-DOCUMENT.md §26d).
 *
 * <p>Four-legged winged mountain drake that perches on high pillars, prefers climbing cliffs via
 * {@link ClimbMoveControl} + {@link ClimbNavigation} over sustained flight, and makes short
 * gliding hops between cliff faces. Attacks: {@code cliff_pounce}, {@code rock_fling}, and
 * {@code claw_combo_1} -> {@code claw_combo_2}.
 */
public class CragbackDrakeEntity extends AbstractWyrmEntity {
    private final ClimbNavigation climbNav;
    private final ClimbMoveControl climbControl;
    private int hopCooldown = 0;

    public CragbackDrakeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.CRAGBACK_DRAKE);
        this.climbNav = new ClimbNavigation(this);
        this.climbControl = new ClimbMoveControl(this, this.climbNav);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 20.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 16, true, false, this::canAutoAggroPlayer));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;

        if (hopCooldown > 0) hopCooldown--;
        if (this.isVehicle()) return;
        if (runTamedCompanion()) return;

        boolean climbed = climbControl.tickServer(false);
        if (!climbed && !surfaceFrame.isAttached()) {
            if (!this.onGround() && this.getDeltaMovement().y < -0.05) {
                // Short gliding hop descent between cliffs.
                this.setMoveState(WyrmKind.MoveState.GLIDING);
                Vec3 dm = this.getDeltaMovement();
                this.setDeltaMovement(dm.x, Math.max(dm.y, -0.18), dm.z);
            } else if (this.onGround() && this.getTarget() == null && this.getDeltaMovement().horizontalDistanceSqr() < 0.002
                    && this.getY() >= 82.0) {
                this.setMoveState(WyrmKind.MoveState.PERCHED);
            } else {
                this.setMoveState(WyrmKind.MoveState.GROUND);
            }
        }
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive()) return;
        double distSq = this.distanceToSqr(target);
        if (distSq > 12.0) {
            if (!climbNav.moveToSurface(target.blockPosition(), 1.15)) {
                this.getNavigation().moveTo(target, 1.15);
            }
            // Short gliding hop across pillar gaps when chasing.
            double dist = Math.sqrt(distSq);
            if (hopCooldown <= 0 && (this.onGround() || surfaceFrame.isAttached())
                    && dist >= 7.0 && dist <= WyrmRules.CRAGBACK_HOP_MAX_DIST) {
                hopCooldown = 70;
                climbControl.release(18);
                Vec3 to = target.position().subtract(this.position());
                double h = Math.max(0.1, Math.hypot(to.x, to.z));
                double dy = Math.clamp((target.getY() - this.getY()) * 0.08 + 0.52, 0.35, 0.75);
                this.setDeltaMovement(to.x / h * 0.78, dy, to.z / h * 0.78);
                this.setMoveState(WyrmKind.MoveState.GLIDING);
                this.level().playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP,
                        SoundSource.HOSTILE, 0.9F, 0.75F);
            }
        }
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if ("cliff_pounce".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE) {
            climbControl.release(18);
            LivingEntity target = this.getTarget();
            if (target != null) {
                Vec3 to = target.position().subtract(this.position());
                double h = Math.max(0.1, Math.hypot(to.x, to.z));
                this.setDeltaMovement(to.x / h * 0.95, 0.42, to.z / h * 0.95);
            }
        }
    }

    @Override
    protected void onRidingTickServer() {
        // Ridden, the rider climbs it (WyrmRiding.travelClimb); its own climb AI stays out of the way.
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    public static boolean canSpawnCragback(EntityType<CragbackDrakeEntity> type, ServerLevelAccessor level,
                                           MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWNER) {
            return true;
        }
        if (pos.getY() < 62 || !level.getBlockState(pos.below()).isSolid()) return false;
        return canSpawnWild(WyrmKind.CRAGBACK_DRAKE, level, spawnType, pos, random);
    }
}
