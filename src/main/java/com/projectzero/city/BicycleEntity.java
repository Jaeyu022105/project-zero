package com.projectzero.city;

import com.projectzero.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rideable single-seat bicycle that works in every dimension (DESIGN-DOCUMENT §34h).
 *
 * <p>The rider's own game moves the bicycle, as with a boat, and the server follows it; everyone else sees it glide
 * to the synced position. Wheels and pedals turn by the distance really covered, so they match the ground on every
 * screen. Steering, lean and pedalling are synced. Drawn by {@code client/city/BicycleRenderer}.
 */
public class BicycleEntity extends Entity {
    private static final EntityDataAccessor<Float> DATA_STEER_ANGLE =
            SynchedEntityData.defineId(BicycleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LEAN =
            SynchedEntityData.defineId(BicycleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_PEDALLING =
            SynchedEntityData.defineId(BicycleEntity.class, EntityDataSerializers.BOOLEAN);

    private double forwardSpeed = 0.0;
    private float throttleInput = 0.0F;
    private float steerInput = 0.0F;
    private float wheelTurn = 0.0F;
    private float crankTurn = 0.0F;
    private float steerAngle = 0.0F;
    private float lean = 0.0F;
    private boolean pedalling = false;

    private float prevWheelTurn = 0.0F;
    private float prevCrankTurn = 0.0F;
    private float prevSteerAngle = 0.0F;
    private float prevLean = 0.0F;

    /** Where the last tick ended, to measure how far the wheels rolled whoever moved the bicycle. */
    private double lastX = Double.NaN, lastZ;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYRot;

    public BicycleEntity(EntityType<? extends BicycleEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_STEER_ANGLE, 0.0F);
        builder.define(DATA_LEAN, 0.0F);
        builder.define(DATA_PEDALLING, false);
    }

    @Override
    public float maxUpStep() {
        return BicycleRules.STEP_HEIGHT;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty() && passenger instanceof Player;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        Entity first = this.getFirstPassenger();
        return first instanceof LivingEntity living ? living : null;
    }

    /** The rider's hips rest on the saddle, a little behind the middle. */
    @Override
    public Vec3 getPassengerRidingPosition(Entity passenger) {
        return this.position().add(Vec3.directionFromRotation(0.0F, this.getYRot()).scale(-BicycleRules.SADDLE_BACK))
                .add(0.0, BicycleRules.SEAT_HEIGHT, 0.0);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        clampRider(passenger);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        clampRider(passenger);
    }

    /** The rider's body faces the way the bicycle goes; the head may look round. */
    private void clampRider(Entity rider) {
        rider.setYBodyRot(this.getYRot());
        float delta = Mth.wrapDegrees(rider.getYRot() - this.getYRot());
        float clamped = Mth.clamp(delta, -BicycleRules.MAX_LOOK_ASIDE, BicycleRules.MAX_LOOK_ASIDE);
        rider.yRotO += clamped - delta;
        rider.setYRot(rider.getYRot() + clamped - delta);
        rider.setYHeadRot(rider.getYRot());
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYRot = yRot;
        this.lerpSteps = 10;
    }

    @Override
    public double lerpTargetX() {
        return lerpSteps > 0 ? lerpX : getX();
    }

    @Override
    public double lerpTargetY() {
        return lerpSteps > 0 ? lerpY : getY();
    }

    @Override
    public double lerpTargetZ() {
        return lerpSteps > 0 ? lerpZ : getZ();
    }

    @Override
    public float lerpTargetYRot() {
        return lerpSteps > 0 ? (float) lerpYRot : getYRot();
    }

    /** Called server-side (from {@code BicycleInputPacket}) and locally on client for responsiveness. */
    public void setRiderInput(float throttle, float steer) {
        this.throttleInput = Mth.clamp(throttle, -1.0F, 1.0F);
        this.steerInput = Mth.clamp(steer, -1.0F, 1.0F);
    }

    /** Radians the wheels have rolled, forward positive. */
    public float getWheelTurn(float partialTick) {
        return Mth.lerp(partialTick, prevWheelTurn, wheelTurn);
    }

    /** Radians the pedals have turned; they stand still while coasting. */
    public float getCrankTurn(float partialTick) {
        return Mth.lerp(partialTick, prevCrankTurn, crankTurn);
    }

    /** Degrees the handlebars are turned, left positive. */
    public float getSteerAngle(float partialTick) {
        return Mth.lerp(partialTick, prevSteerAngle, steerAngle);
    }

    /** Degrees the whole bicycle leans, right positive. */
    public float getLean(float partialTick) {
        return Mth.lerp(partialTick, prevLean, lean);
    }

    public boolean isPedalling() {
        return entityData.get(DATA_PEDALLING);
    }

    public double getForwardSpeed() {
        return forwardSpeed;
    }

    @Override
    public void tick() {
        super.tick();
        prevWheelTurn = wheelTurn;
        prevCrankTurn = crankTurn;
        prevSteerAngle = steerAngle;
        prevLean = lean;

        boolean hasRider = getControllingPassenger() instanceof Player;
        if (!hasRider) {
            throttleInput = 0.0F;
            steerInput = 0.0F;
        }
        // The rider's own game moves a ridden bicycle, the server an empty one; moving it in both places would make
        // them pull against each other.
        boolean mover = this.isControlledByLocalInstance();
        if (mover) {
            lerpSteps = 0;
            this.syncPacketPositionCodec(this.getX(), this.getY(), this.getZ());
            drive(hasRider);
        } else if (lerpSteps > 0) {
            this.lerpPositionAndRotationStep(lerpSteps, lerpX, lerpY, lerpZ, lerpYRot, this.getXRot());
            lerpSteps--;
        }
        double rolled = roll();

        if (!mover && !this.level().isClientSide()) {
            forwardSpeed = rolled; // so an abandoned bicycle rolls on at the speed it had
            steer();
        }
        if (this.level().isClientSide() && !mover) {
            steerAngle = Mth.lerp(0.5F, steerAngle, entityData.get(DATA_STEER_ANGLE));
            lean = Mth.lerp(0.5F, lean, entityData.get(DATA_LEAN));
            pedalling = entityData.get(DATA_PEDALLING);
        } else {
            pedalling = hasRider && throttleInput > 0.05F;
        }
        if (!this.level().isClientSide()) {
            entityData.set(DATA_STEER_ANGLE, steerAngle);
            entityData.set(DATA_LEAN, lean);
            entityData.set(DATA_PEDALLING, pedalling);
        }
        if (pedalling && rolled > 0.0) crankTurn += (float) (rolled / BicycleRules.WHEEL_RADIUS / BicycleRules.GEAR);
    }

    /** One tick of riding or coasting. */
    private void drive(boolean hasRider) {
        double maxForward = BicycleRules.SPRINT_SPEED_BPT * surfaceMultiplierUnder();
        if (hasRider && throttleInput > 0.05F) {
            double target = maxForward * throttleInput;
            if (forwardSpeed < target) forwardSpeed = Math.min(target, forwardSpeed + BicycleRules.ACCEL);
            else forwardSpeed = Math.max(target, forwardSpeed * BicycleRules.COAST_DRAG);
        } else if (hasRider && throttleInput < -0.05F) {
            if (forwardSpeed > 0.02) {
                forwardSpeed *= BicycleRules.BRAKE_DRAG;
            } else {
                double target = -maxForward * BicycleRules.REVERSE_MULT * Math.abs(throttleInput);
                forwardSpeed = Math.max(target, forwardSpeed - BicycleRules.ACCEL * 0.6);
            }
        } else {
            forwardSpeed *= BicycleRules.COAST_DRAG;
            if (Math.abs(forwardSpeed) < BicycleRules.STOP_EPS) forwardSpeed = 0.0;
        }

        steer();
        // It only turns while it rolls, never on the spot.
        if (Math.abs(forwardSpeed) >= BicycleRules.MIN_SPEED_FOR_TURN) {
            float turn = -steerAngle * (float) forwardSpeed * BicycleRules.TURN_RATE_SCALE;
            this.setYRot(this.getYRot() + turn);
            for (Entity rider : this.getPassengers()) {
                rider.setYRot(rider.getYRot() + turn);
                rider.setYHeadRot(rider.getYHeadRot() + turn);
            }
        }

        double vy = Math.max(-BicycleRules.MAX_FALL_SPEED,
                (this.onGround() ? 0.0 : this.getDeltaMovement().y) - BicycleRules.GRAVITY);
        float rad = this.getYRot() * Mth.DEG_TO_RAD;
        double fromX = this.getX(), fromZ = this.getZ();
        this.setDeltaMovement(-Math.sin(rad) * forwardSpeed, vy, Math.cos(rad) * forwardSpeed);
        this.move(MoverType.SELF, this.getDeltaMovement());
        // Against a whole block it stops; along a wall it only loses what it scraped off.
        if (this.horizontalCollision) {
            double along = -Math.sin(rad) * (this.getX() - fromX) + Math.cos(rad) * (this.getZ() - fromZ);
            forwardSpeed = Math.abs(along) < Math.abs(forwardSpeed) * 0.5 ? 0.0 : along;
        }
    }

    /** Handlebars follow the keys, and the bicycle leans into the bend the faster it goes. */
    private void steer() {
        float rate = Math.abs(steerInput) > 0.05F ? BicycleRules.STEER_RATE_DEG : BicycleRules.STEER_RETURN_RATE;
        // At speed a rider leans more than they steer.
        float quick = (float) Math.min(1.0, Math.abs(forwardSpeed) / (BicycleRules.SPRINT_SPEED_BPT * BicycleRules.PAVED_MULT));
        steerAngle = approach(steerAngle, steerInput * BicycleRules.MAX_STEER_DEG * (1.0F - 0.45F * quick), rate);
        float into = -steerAngle / (BicycleRules.MAX_STEER_DEG * (1.0F - 0.45F * quick)) * quick * BicycleRules.MAX_LEAN_DEG;
        lean = Mth.lerp(BicycleRules.LEAN_LERP, lean, Mth.clamp(into, -BicycleRules.MAX_LEAN_DEG, BicycleRules.MAX_LEAN_DEG));
    }

    /** Turns the wheels by the way covered since the last tick; returns that distance, backwards negative. */
    private double roll() {
        double dx = Double.isNaN(lastX) ? 0.0 : this.getX() - lastX, dz = Double.isNaN(lastX) ? 0.0 : this.getZ() - lastZ;
        lastX = this.getX();
        lastZ = this.getZ();
        float rad = this.getYRot() * Mth.DEG_TO_RAD;
        double along = -Math.sin(rad) * dx + Math.cos(rad) * dz;
        if (Math.abs(along) > 4.0) return 0.0; // teleported
        wheelTurn += (float) (along / BicycleRules.WHEEL_RADIUS);
        return along;
    }

    private double surfaceMultiplierUnder() {
        BlockPos feet = this.blockPosition();
        BlockState here = this.level().getBlockState(feet);
        if (!here.isAir() && here.getFluidState().isEmpty() && !here.getCollisionShape(this.level(), feet).isEmpty()) {
            return BicycleRules.surfaceMultiplier(here);
        }
        return BicycleRules.surfaceMultiplier(this.level().getBlockState(feet.below()));
    }

    private static float approach(float current, float target, float maxDelta) {
        if (current < target) return Math.min(target, current + maxDelta);
        if (current > target) return Math.max(target, current - maxDelta);
        return current;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.level().isClientSide()) return InteractionResult.SUCCESS;
        if (!this.getPassengers().isEmpty()) return InteractionResult.PASS;
        if (player.isSecondaryUseActive()) {
            ItemStack item = new ItemStack(ModItems.BICYCLE.get());
            if (!player.getInventory().add(item)) {
                this.spawnAtLocation(item);
            }
            this.discard();
            return InteractionResult.CONSUME;
        }
        player.startRiding(this);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide() || this.isRemoved() || amount <= 0.0F) return false;
        Entity rider = this.getFirstPassenger();
        if (rider instanceof LivingEntity living) {
            BicycleEvents.knockOffRider(living);
            return true;
        }
        if (source.getEntity() instanceof Player player) {
            if (!player.getAbilities().instabuild) {
                this.spawnAtLocation(new ItemStack(ModItems.BICYCLE.get()));
            }
            this.discard();
            return true;
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        forwardSpeed = tag.getDouble("Speed");
        steerAngle = tag.getFloat("SteerAngle");
        entityData.set(DATA_STEER_ANGLE, steerAngle);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("Speed", forwardSpeed);
        tag.putFloat("SteerAngle", steerAngle);
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.BICYCLE.get());
    }
}
