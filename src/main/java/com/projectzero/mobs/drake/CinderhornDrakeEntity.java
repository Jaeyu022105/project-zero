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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 5. Cinderhorn Drake (fire drake, Rank A, 3.6 x 2.4, HP 300, DESIGN-DOCUMENT.md §26d).
 *
 * <p>Heavy four-legged winged volcanic drake. Circles wide in the sky while patrolling, then lands
 * to fight on the ground with an unparryable, dodge-rollable {@code horn_charge},
 * {@code fire_breath}, {@code wing_buffet}, and {@code tail_slam}.
 */
public class CinderhornDrakeEntity extends AbstractWyrmEntity {
    private Vec3 patrolAnchor = null;
    private float orbitAngle = 0.0F;

    public CinderhornDrakeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, WyrmKind.CINDERHORN_DRAKE);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 16, true, false, this::canAutoAggroPlayer));
    }

    @Override
    public boolean fireImmune() {
        return true;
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
        LivingEntity target = this.getTarget();

        if (!staggered && (target == null || !target.isAlive())) {
            // Wide flying patrol circles over volcanic plains.
            this.setNoGravity(true);
            orbitAngle += 0.022F;
            double rx = patrolAnchor.x + Math.cos(orbitAngle) * WyrmRules.CINDERHORN_CIRCLE_RADIUS;
            double rz = patrolAnchor.z + Math.sin(orbitAngle) * WyrmRules.CINDERHORN_CIRCLE_RADIUS;
            int surfY = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(rx), Mth.floor(rz));
            double targetY = Math.max(patrolAnchor.y, surfY + WyrmRules.CINDERHORN_CRUISE_ALTITUDE);
            steerAirborneToward(new Vec3(rx, targetY, rz), 0.34);
            this.setMoveState(this.getDeltaMovement().y < -0.05 ? WyrmKind.MoveState.GLIDING : WyrmKind.MoveState.FLYING);
            return;
        }

        // In combat (or staggered): land to fight on the ground; swoop briefly only if target is very far/high.
        if (!staggered && target != null && target.isAlive() && this.distanceToSqr(target) > 484.0) {
            this.setNoGravity(true);
            steerAirborneToward(target.position().add(0.0, 5.0, 0.0), 0.44);
            this.setMoveState(WyrmKind.MoveState.FLYING);
        } else {
            this.setNoGravity(false);
            if (!this.onGround() && this.getDeltaMovement().y < -0.08) {
                this.setMoveState(WyrmKind.MoveState.GLIDING);
                Vec3 dm = this.getDeltaMovement();
                this.setDeltaMovement(dm.x, Math.max(dm.y, -0.22), dm.z);
            } else {
                this.setMoveState(WyrmKind.MoveState.GROUND);
            }
        }
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive()) return;
        double distSq = this.distanceToSqr(target);
        if (this.onGround() && distSq > 16.0) {
            this.getNavigation().moveTo(target, 1.15);
        }
        this.getLookControl().setLookAt(target, 28.0F, 28.0F);
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        if ("horn_charge".equals(attack.id())) {
            if (phase == EnemyAttackPhase.WINDUP) {
                this.setSpecialFlashTicks(12);
                sl.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR,
                        SoundSource.HOSTILE, 1.2F, 0.72F);
                sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.2, this.getZ(),
                        12, 0.9, 0.4, 0.9, 0.04);
            } else if (phase == EnemyAttackPhase.STRIKE) {
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 0.3, this.getZ(),
                        10, 0.8, 0.2, 0.8, 0.04);
            }
        } else if ("fire_breath".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE) {
            emitFireCone(sl);
        }
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        if ("fire_breath".equals(attack.id()) || "horn_charge".equals(attack.id())) {
            target.igniteForSeconds(WyrmRules.CINDERHORN_BURN_SECONDS);
            AilmentService.applyElementalAilment(DamageTag.SUN, target, this);
        }
    }

    @Override
    public boolean invertAttackFacing(EnemyAttack attack) {
        return "tail_slam".equals(attack.id());
    }

    private void emitFireCone(ServerLevel sl) {
        Vec3 eye = this.getEyePosition();
        Vec3 look = this.getLookAngle().normalize();
        for (int i = 1; i <= 9; i++) {
            Vec3 p = eye.add(look.scale(i * 1.25));
            double spread = 0.25 + i * 0.16;
            sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 7, spread, spread * 0.6, spread, 0.05);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 2, spread, spread * 0.5, spread, 0.02);
        }
        AABB box = this.getBoundingBox().inflate(WyrmRules.CINDERHORN_BREATH_RANGE);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                ent -> ent != this && ent.isAlive() && !(ent instanceof AbstractWyrmEntity))) {
            Vec3 to = e.getEyePosition().subtract(eye);
            double d = to.length();
            if (d > WyrmRules.CINDERHORN_BREATH_RANGE || d < 0.01) continue;
            if (to.normalize().dot(look) < 0.45) continue;
            e.igniteForSeconds(WyrmRules.CINDERHORN_BURN_SECONDS);
            AilmentService.applyElementalAilment(DamageTag.SUN, e, this);
        }
    }

    private void steerAirborneToward(Vec3 dest, double speed) {
        Vec3 diff = dest.subtract(this.position());
        double len = diff.length();
        if (len < 0.25) return;
        Vec3 desired = diff.scale(speed / len);
        this.setDeltaMovement(this.getDeltaMovement().lerp(desired, 0.16));
        float targetYaw = (float) (Mth.atan2(diff.z, diff.x) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(Mth.rotLerp(0.16F, this.getYRot(), targetYaw));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    public static boolean canSpawnCinderhorn(EntityType<CinderhornDrakeEntity> type, ServerLevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWNER) {
            return true;
        }
        if (!level.canSeeSky(pos) || pos.getY() < 60) return false;
        return canSpawnWild(WyrmKind.CINDERHORN_DRAKE, level, spawnType, pos, random);
    }
}
