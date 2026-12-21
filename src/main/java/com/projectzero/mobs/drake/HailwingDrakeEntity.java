package com.projectzero.mobs.drake;

import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.PoiseService;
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
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Hailwing (DESIGN-DOCUMENT.md §32d): a four-winged frost drake of the Crystal Tundra, Ice Cathedral,
 * and Rimewatch heights.
 *
 * <p>Reuses {@link RimecrestWyvernEntity}'s frost breath attack with shorter puff cones, and gains steadier
 * four-wing lift and slightly lower flap stamina cost via {@link WyrmRules}. Uses Rimecrest's renderer rig
 * until Claude adds the second wing pair in {@code tools/mobs/wyrms.py}, {@code WyrmRigs}, and {@code WyrmModel}.
 */
public class HailwingDrakeEntity extends AbstractWyrmEntity {
    private Vec3 patrolAnchor = null;
    private float orbitAngle = 0.0F;

    public HailwingDrakeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.HAILWING);
        this.moveControl = new FlyingMoveControl(this, 22, true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(false);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 16, true, false, this::canAutoAggroPlayer));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;
        if (this.isVehicle()) return;
        if (runTamedCompanion()) return;

        if (patrolAnchor == null) {
            patrolAnchor = this.position();
            orbitAngle = this.random.nextFloat() * Mth.TWO_PI;
        }

        boolean staggered = PoiseService.isStaggered(this);
        this.setNoGravity(!staggered);

        if (staggered) {
            this.setMoveState(this.onGround() ? WyrmKind.MoveState.GROUND : WyrmKind.MoveState.GLIDING);
            return;
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            // Four-wing steady soaring loop above tundra & glacial peaks.
            orbitAngle += 0.028F;
            double rx = patrolAnchor.x + Math.cos(orbitAngle) * 18.0;
            double rz = patrolAnchor.z + Math.sin(orbitAngle) * 18.0;
            int surfY = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(rx), Mth.floor(rz));
            double targetY = Math.max(patrolAnchor.y, surfY + WyrmRules.HAILWING_CRUISE_ALTITUDE);
            steerAirborneToward(new Vec3(rx, targetY, rz), 0.34);
            this.setMoveState(this.getDeltaMovement().y < -0.06 ? WyrmKind.MoveState.GLIDING : WyrmKind.MoveState.FLYING);
        } else {
            this.setMoveState(this.onGround() ? WyrmKind.MoveState.GROUND
                    : (this.getDeltaMovement().y < -0.09 ? WyrmKind.MoveState.GLIDING : WyrmKind.MoveState.FLYING));
        }
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive()) return;
        orbitAngle += 0.042F;
        double desiredAlt = target.getY() + 6.0;
        double dist = this.distanceTo(target);
        if (dist > 13.0) {
            steerAirborneToward(new Vec3(target.getX(), desiredAlt, target.getZ()), 0.42);
        } else {
            double ox = target.getX() + Math.cos(orbitAngle) * 6.5;
            double oz = target.getZ() + Math.sin(orbitAngle) * 6.5;
            steerAirborneToward(new Vec3(ox, target.getY() + 4.0, oz), 0.36);
        }
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        LivingEntity target = this.getTarget();

        if ("dive_strike".equals(attack.id())) {
            if (phase == EnemyAttackPhase.WINDUP) {
                this.setSpecialFlashTicks(12);
                sl.playSound(null, this.blockPosition(), SoundEvents.PHANTOM_SWOOP,
                        SoundSource.HOSTILE, 1.25F, 1.2F);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1.0, this.getZ(),
                        12, 0.8, 0.5, 0.8, 0.04);
                this.setDeltaMovement(this.getDeltaMovement().scale(0.3).add(0.0, 0.16, 0.0));
            } else if (phase == EnemyAttackPhase.STRIKE && target != null) {
                Vec3 dir = target.position().add(0.0, 0.8, 0.0).subtract(this.position());
                double len = Math.max(0.1, dir.length());
                this.setDeltaMovement(dir.scale(1.12 / len));
            }
        } else if ("frost_puff_breath".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE) {
            emitFrostPuff(sl);
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("frost_puff_breath".equals(attack.id()) || "dive_strike".equals(attack.id())) {
            AilmentService.applyElementalAilment(DamageTag.FROST, target, this);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WyrmRules.HAILWING_SLOW_TICKS, 0));
        }
    }

    /** Short frost puff cone (reuses Rimecrest's frost cone logic at {@link WyrmRules#HAILWING_BREATH_RANGE}). */
    private void emitFrostPuff(ServerLevel sl) {
        Vec3 eye = this.getEyePosition();
        Vec3 look = this.getLookAngle().normalize();
        for (int i = 1; i <= 6; i++) {
            Vec3 p = eye.add(look.scale(i * 1.15));
            double spread = 0.22 + i * 0.16;
            sl.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 5, spread, spread * 0.55, spread, 0.04);
        }
        AABB box = this.getBoundingBox().inflate(WyrmRules.HAILWING_BREATH_RANGE);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                ent -> ent != this && ent.isAlive() && !(ent instanceof AbstractWyrmEntity))) {
            Vec3 to = e.getEyePosition().subtract(eye);
            double d = to.length();
            if (d > WyrmRules.HAILWING_BREATH_RANGE || d < 0.01) continue;
            if (to.normalize().dot(look) < 0.50) continue;
            AilmentService.applyElementalAilment(DamageTag.FROST, e, this);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WyrmRules.HAILWING_SLOW_TICKS, 0));
        }
    }

    private void steerAirborneToward(Vec3 dest, double speed) {
        Vec3 diff = dest.subtract(this.position());
        double len = diff.length();
        if (len < 0.25) return;
        Vec3 desired = diff.scale(speed / len);
        this.setDeltaMovement(this.getDeltaMovement().lerp(desired, 0.18));
        float targetYaw = (float) (Mth.atan2(diff.z, diff.x) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(Mth.rotLerp(0.18F, this.getYRot(), targetYaw));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    public static boolean canSpawnHailwing(EntityType<HailwingDrakeEntity> type, ServerLevelAccessor level,
                                           MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWNER) {
            return true;
        }
        if (!level.canSeeSky(pos) || pos.getY() < 60) return false;
        return canSpawnWild(WyrmKind.HAILWING, level, spawnType, pos, random);
    }
}
