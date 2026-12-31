package com.projectzero.mobs.drake;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.drake.habits.WyrmHabit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Shared life of the kinds that live in the air and on the ground (DESIGN-DOCUMENT §26h, owner 2026-12-30: "dont
 * forget about drakes"). An adult soars round its home, picks a flat spot, glides down to it, walks about, rests and
 * does its habits there, and takes off again. Before this the flying kinds circled for ever, so nobody saw a habit.
 * Young ones stay on the ground. In a fight {@link WyrmManeuvers} flies it.
 */
public abstract class RoamingWyrmEntity extends AbstractWyrmEntity {
    /**
     * @param radius   how wide it soars round its home, in blocks
     * @param altitude how high over the land
     * @param speed    blocks a tick
     * @param airTicks about how long one flight lasts; {@code groundTicks}, one stay on the ground
     * @param stroll   walking speed factor while it wanders
     * @param hovers   finds its own way through the air when it follows its owner; the others walk after them
     */
    protected record Roam(double radius, double altitude, double speed, int airTicks, int groundTicks, double stroll,
                          boolean hovers) {}

    private enum Phase { SOAR, LAND, GROUND, RISE }

    private static final int GIVE_UP_LANDING = 360;

    private final Roam roam;
    private @Nullable Vec3 home;
    private float orbit;
    private @Nullable Phase phase;
    private int phaseTicks, phaseLimit;
    private @Nullable Vec3 landing;

    private final PathNavigation walkPath;
    private final MoveControl walkControl;
    private @Nullable PathNavigation flyPath;
    private @Nullable MoveControl flyControl;

    protected RoamingWyrmEntity(EntityType<? extends Monster> type, Level level, WyrmKind kind, Roam roam) {
        super(type, level, kind);
        this.roam = roam;
        this.walkPath = this.navigation;
        this.walkControl = this.moveControl;
        if (roam.hovers()) {
            FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
            nav.setCanOpenDoors(false);
            nav.setCanFloat(true);
            nav.setCanPassDoors(false);
            this.flyPath = nav;
            this.flyControl = new FlyingMoveControl(this, 22, true);
        }
        // Added here, not in registerGoals: the base constructor calls that before the kind's numbers are set.
        if (!level.isClientSide()) {
            this.goalSelector.addGoal(5, kind.canSwim()
                    ? new RandomStrollGoal(this, roam.stroll(), 90) {
                        @Override public boolean canUse() { return onFoot() && super.canUse(); }
                        @Override public boolean canContinueToUse() { return onFoot() && super.canContinueToUse(); }
                    }
                    : new WaterAvoidingRandomStrollGoal(this, roam.stroll()) {
                        @Override public boolean canUse() { return onFoot() && super.canUse(); }
                        @Override public boolean canContinueToUse() { return onFoot() && super.canContinueToUse(); }
                    });
            this.goalSelector.addGoal(7, new RandomLookAroundGoal(this) {
                @Override public boolean canUse() { return onFoot() && super.canUse(); }
            });
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 16, true, false, this::canAutoAggroPlayer));
    }

    /** Walking about, not on the wing. */
    private boolean onFoot() {
        return isTamed() ? !isSitting() && getOwnerNear() : phase == Phase.GROUND;
    }

    private boolean getOwnerNear() {
        Player o = owner();
        return o == null || distanceToSqr(o) < 100.0;
    }

    /** Habits need the ground (or the water, for swimmers) under the feet. */
    @Override
    public boolean canIdleHabit() {
        return this.onGround() || this.isInWater() && kind.canSwim();
    }

    /** Only adults fight on the wing; young ones have to stand their ground, so they can be beaten down and calmed. */
    private boolean fightsOnFoot() {
        return maneuvers == null || maneuvers.landed() || growth() != Growth.ADULT;
    }

    @Override
    public boolean canStartAttack(LivingEntity target) {
        return super.canStartAttack(target) || growth() != Growth.ADULT;
    }

    private void useFlight(boolean fly) {
        if (flyPath == null) return;
        PathNavigation want = fly ? flyPath : walkPath;
        if (this.navigation == want) return;
        this.navigation.stop();
        this.navigation = want;
        this.moveControl = fly ? flyControl : walkControl;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() || this.isVehicle()) return;
        if (isTamed()) {
            useFlight(true);
            runTamedCompanion();
            phase = null;
            return;
        }
        useFlight(false);
        if (home == null) {
            home = nestPos() != null ? Vec3.atBottomCenterOf(nestPos()) : this.position();
            orbit = this.random.nextFloat() * Mth.TWO_PI;
        }
        LivingEntity target = this.getTarget();
        boolean staggered = PoiseService.isStaggered(this);
        if (target != null && target.isAlive()) {
            fight(target, staggered);
            phase = null;
        } else {
            roam(staggered || isCalm());
        }
    }

    private void fight(LivingEntity target, boolean staggered) {
        if (!staggered && growth() == Growth.ADULT) maneuvers.tick(target);
        if (staggered || fightsOnFoot()) {
            settle();
            return;
        }
        this.setNoGravity(true);
        this.setMoveState(this.onGround() ? WyrmKind.MoveState.GROUND
                : this.getDeltaMovement().y < -0.09 ? WyrmKind.MoveState.GLIDING : WyrmKind.MoveState.FLYING);
    }

    /** Weight on its feet: falls on open wings when it is not down yet, swims when the water takes it. */
    private void settle() {
        this.setNoGravity(false);
        Vec3 v = this.getDeltaMovement();
        if (this.isInWater()) {
            this.setMoveState(WyrmKind.MoveState.SWIMMING);
            if (kind.canSwim()) swim();
        } else if (!this.onGround() && v.y < -0.08) {
            this.setMoveState(WyrmKind.MoveState.GLIDING);
            this.setDeltaMovement(v.x, Math.max(v.y, -0.24), v.z);
        } else if (this.onGround() || moveState() != WyrmKind.MoveState.GLIDING) {
            this.setMoveState(WyrmKind.MoveState.GROUND);
        }
    }

    /** Lies in the water with its back out and paddles about; goes hard for a target. */
    private void swim() {
        Vec3 v = this.getDeltaMovement();
        LivingEntity target = this.getTarget();
        double lift = this.isUnderWater() ? 0.03 : -0.004;
        if (target != null) {
            Vec3 to = target.position().subtract(this.position());
            double far = Math.max(0.1, to.horizontalDistance());
            v = v.scale(0.86).add(to.x / far * 0.085, 0, to.z / far * 0.085);
            lift = Mth.clamp(to.y * 0.06, -0.08, 0.1);
        } else if (habit() == WyrmHabit.NONE) {
            Vec3 on = Vec3.directionFromRotation(0F, this.getYRot() + Mth.sin(this.tickCount * 0.017F + this.getId()) * 1.2F);
            this.setYRot(this.getYRot() + Mth.sin(this.tickCount * 0.017F + this.getId()) * 1.1F);
            v = v.scale(0.94).add(on.scale(0.006));
        }
        this.setDeltaMovement(v.x, Mth.clamp(v.y * 0.7 + lift, -0.2, 0.2), v.z);
    }

    // ---- a day in its life: soar, glide down, walk and rest, rise again

    private void roam(boolean held) {
        if (phase == null) {
            boolean air = !this.onGround() && !this.isInWater() && growth() == Growth.ADULT;
            enter(air ? Phase.SOAR : Phase.GROUND);
        }
        if (held || growth() != Growth.ADULT) {
            phase = Phase.GROUND;
            settle();
            return;
        }
        phaseTicks++;
        switch (phase) {
            case SOAR -> {
                this.setNoGravity(true);
                orbit += (float) (roam.speed() / roam.radius());
                double x = home.x + Math.cos(orbit) * roam.radius(), z = home.z + Math.sin(orbit) * roam.radius();
                int land = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
                steer(new Vec3(x, Math.max(home.y, land + roam.altitude()), z), roam.speed(), 0.16);
                flightPose(-0.05);
                // looks for a place every second once it has flown long enough
                if (phaseTicks > phaseLimit && phaseTicks % 20 == 0) {
                    landing = findLanding();
                    if (landing != null) enter(Phase.LAND);
                }
            }
            case LAND -> {
                this.setNoGravity(true);
                Vec3 to = landing.subtract(this.position());
                double flat = to.horizontalDistance();
                if (this.onGround() || this.isInWater() || flat < 1.5 && to.y > -0.4) {
                    enter(Phase.GROUND);
                    settle();
                    return;
                }
                if (phaseTicks > GIVE_UP_LANDING) {
                    enter(Phase.SOAR);
                    return;
                }
                // a long slope down, slower and slower, then straight down the last few blocks
                Vec3 aim = landing.add(0, flat > 3 ? Math.min(roam.altitude(), flat * 0.42) : -0.5, 0);
                double near = Mth.clamp(this.position().distanceTo(landing) / 14.0, 0.0, 1.0);
                steer(aim, Mth.lerp(near, 0.13, roam.speed()), 0.14);
                flightPose(-0.12);
            }
            case GROUND -> {
                settle();
                if (phaseTicks > phaseLimit && habit() == WyrmHabit.NONE && !sleepy() && openAbove()) enter(Phase.RISE);
            }
            case RISE -> {
                this.setNoGravity(true);
                Vec3 ahead = Vec3.directionFromRotation(0F, this.getYRot());
                double k = Math.min(1.0, phaseTicks / 14.0);
                this.setDeltaMovement(this.getDeltaMovement().lerp(new Vec3(ahead.x * 0.26 * k, 0.36, ahead.z * 0.26 * k), 0.15));
                this.setMoveState(WyrmKind.MoveState.FLYING);
                if (phaseTicks > 34 || this.verticalCollision && phaseTicks > 12) enter(Phase.SOAR);
            }
        }
    }

    private void enter(Phase next) {
        phase = next;
        phaseTicks = 0;
        float some = 0.6F + this.random.nextFloat() * 0.8F;
        phaseLimit = (int) (some * (next == Phase.GROUND ? roam.groundTicks() : roam.airTicks()));
        if (next == Phase.RISE) {
            this.getNavigation().stop();
            this.level().playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE,
                    1.0F, 0.8F + this.random.nextFloat() * 0.15F);
        }
    }

    /** It stays down through the night. */
    private boolean sleepy() {
        return this.level().isNight() && !this.level().isThundering();
    }

    private boolean openAbove() {
        return this.level().noCollision(this, this.getBoundingBox().inflate(1.0, 0, 1.0).move(0, 4.0, 0).expandTowards(0, 6.0, 0));
    }

    /** Skips the wait in the air, for tests and commands. */
    public void landSoon() {
        phaseLimit = 0;
    }

    private void flightPose(double glideBelow) {
        this.setMoveState(this.getDeltaMovement().y < glideBelow ? WyrmKind.MoveState.GLIDING : WyrmKind.MoveState.FLYING);
    }

    private @Nullable Vec3 findLanding() {
        BlockPos nest = nestPos();
        for (int tries = 0; tries < 6; tries++) {
            double a = this.random.nextDouble() * Mth.TWO_PI;
            double r = nest != null ? 3.0 + this.random.nextDouble() * 4.0 : (0.2 + 0.8 * this.random.nextDouble()) * roam.radius();
            Vec3 at = landingAt(Mth.floor(home.x + Math.cos(a) * r), Mth.floor(home.z + Math.sin(a) * r));
            if (at != null) return at;
        }
        return null;
    }

    private @Nullable Vec3 landingAt(int x, int z) {
        int half = Mth.ceil(this.getBbWidth() * 0.5F);
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -half; dx <= half; dx += half) {
            for (int dz = -half; dz <= half; dz += half) {
                if (!this.level().isLoaded(p.set(x + dx, 0, z + dz))) return null;
                int y = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING, x + dx, z + dz);
                BlockState under = this.level().getBlockState(p.set(x + dx, y - 1, z + dz));
                if (under.is(BlockTags.LEAVES) || under.is(BlockTags.LOGS) || !canStandOn(under)) return null;
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        return high - low > 2 ? null : new Vec3(x + 0.5, high, z + 0.5);
    }

    /** What this kind is willing to come down on. */
    protected boolean canStandOn(BlockState under) {
        if (under.getFluidState().is(FluidTags.WATER)) return kind.canSwim();
        return under.getFluidState().isEmpty();
    }

    protected void steer(Vec3 dest, double speed, double grip) {
        Vec3 diff = dest.subtract(this.position());
        double len = diff.length();
        if (len < 0.25) return;
        Vec3 v = this.getDeltaMovement().lerp(diff.scale(speed / len), grip);
        if (this.horizontalCollision) v = v.add(0, 0.1, 0);
        this.setDeltaMovement(v);
        if (diff.horizontalDistanceSqr() < 1.0) return;
        float yaw = (float) (Mth.atan2(diff.z, diff.x) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(Mth.approachDegrees(this.getYRot(), Mth.rotLerp(0.16F, this.getYRot(), yaw), 7F));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
    }

    // ---- fighting

    /** Speed of the run at a target on foot. */
    protected double chase() {
        return 1.15;
    }

    @Override
    public void tickIdleBehaviour(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive()) return;
        if (fightsOnFoot() && canIdleHabit() && this.distanceToSqr(target) > 16.0) this.getNavigation().moveTo(target, chase());
        this.getLookControl().setLookAt(target, 28.0F, 28.0F);
    }

    @Override
    public boolean invertAttackFacing(EnemyAttack attack) {
        return attack.id().startsWith("tail");
    }

    /** The fall on folded wings, the same for every kind that has it. */
    protected void diveStrike(EnemyAttackPhase phase, float pitch) {
        LivingEntity target = this.getTarget();
        if (phase == EnemyAttackPhase.WINDUP) {
            this.setSpecialFlashTicks(12);
            this.level().playSound(null, this.blockPosition(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 1.3F, pitch);
            this.setDeltaMovement(this.getDeltaMovement().scale(0.3).add(0.0, 0.16, 0.0));
        } else if (phase == EnemyAttackPhase.STRIKE && target != null) {
            Vec3 dir = target.position().add(0.0, 0.8, 0.0).subtract(this.position());
            this.setDeltaMovement(dir.scale(1.13 / Math.max(0.1, dir.length())));
        }
    }

    /** Everyone in a cone from the jaws, except other wyrms and whoever this one spares. */
    protected void inCone(ServerLevel level, double range, double width, Consumer<LivingEntity> effect) {
        Vec3 eye = this.getEyePosition(), look = breathDirection();
        AABB box = this.getBoundingBox().inflate(range);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !breathSpares(e) && !(e instanceof AbstractWyrmEntity w && !w.isTamed()))) {
            Vec3 to = e.getEyePosition().subtract(eye);
            double d = to.length();
            if (d > range || d < 0.01 || to.scale(1 / d).dot(look) < width) continue;
            effect.accept(e);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    /** Open sky and high enough, or for a swimmer any shore. */
    public static boolean canSpawnRoaming(WyrmKind kind, int minY, ServerLevelAccessor level, MobSpawnType spawnType,
                                          BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWNER) return true;
        if (!level.canSeeSky(pos) || pos.getY() < minY) return false;
        return canSpawnWild(kind, level, spawnType, pos, random);
    }
}
