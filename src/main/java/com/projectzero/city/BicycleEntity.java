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
 * <p><b>TODO(claude-art) — model part names &amp; synced animation channels:</b>
 * <ul>
 *   <li>{@code frame} — main diamond frame (root, pitches/rolls with {@code lean}).</li>
 *   <li>{@code fork} — front fork (steers on Y axis by {@link #getSteerAngle(float)} degrees, {@code -28..+28}).</li>
 *   <li>{@code handlebars} — child of {@code fork}, turns with {@code steerAngle}.</li>
 *   <li>{@code front_wheel} — spins on X axis by {@link #getWheelTurn(float)} radians (inside {@code fork}).</li>
 *   <li>{@code rear_wheel} — spins on X axis by {@link #getWheelTurn(float)} radians.</li>
 *   <li>{@code crank} — bottom-bracket crank arms; rotates while {@link #isPedalling()} is true.</li>
 *   <li>{@code left_pedal}, {@code right_pedal} — counter-rotated children of {@code crank}.</li>
 *   <li>{@code seat} — rider saddle resting point.</li>
 * </ul>
 * Lean ({@link #getLean(float)} degrees, {@code -18..+18}) rolls the whole body on the Z axis when turning.
 */
public class BicycleEntity extends Entity {
    private static final EntityDataAccessor<Float> DATA_WHEEL_TURN =
            SynchedEntityData.defineId(BicycleEntity.class, EntityDataSerializers.FLOAT);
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
    private float steerAngle = 0.0F;
    private float lean = 0.0F;
    private boolean pedalling = false;

    private float prevWheelTurn = 0.0F;
    private float prevSteerAngle = 0.0F;
    private float prevLean = 0.0F;

    public BicycleEntity(EntityType<? extends BicycleEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_WHEEL_TURN, 0.0F);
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

    @Override
    public Vec3 getPassengerRidingPosition(Entity passenger) {
        return this.position().add(0.0, 0.62, 0.0);
    }

    /** Called server-side (from {@code BicycleInputPacket}) and locally on client for responsiveness. */
    public void setRiderInput(float throttle, float steer) {
        this.throttleInput = Mth.clamp(throttle, -1.0F, 1.0F);
        this.steerInput = Mth.clamp(steer, -1.0F, 1.0F);
    }

    public float getWheelTurn(float partialTick) {
        return Mth.lerp(partialTick, prevWheelTurn, entityData.get(DATA_WHEEL_TURN));
    }

    public float getSteerAngle(float partialTick) {
        return Mth.lerp(partialTick, prevSteerAngle, entityData.get(DATA_STEER_ANGLE));
    }

    public float getLean(float partialTick) {
        return Mth.lerp(partialTick, prevLean, entityData.get(DATA_LEAN));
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
        prevWheelTurn = entityData.get(DATA_WHEEL_TURN);
        prevSteerAngle = entityData.get(DATA_STEER_ANGLE);
        prevLean = entityData.get(DATA_LEAN);

        boolean hasRider = getControllingPassenger() instanceof Player;
        if (!hasRider) {
            throttleInput = 0.0F;
            steerInput = 0.0F;
        }

        if (!this.level().isClientSide() || this.isControlledByLocalInstance()) {
            double surfaceMult = surfaceMultiplierUnder();
            double maxForward = BicycleRules.SPRINT_SPEED_BPT * surfaceMult;
            double maxReverse = maxForward * BicycleRules.REVERSE_MULT;

            if (hasRider && throttleInput > 0.05F) {
                double target = maxForward * throttleInput;
                if (forwardSpeed < target) {
                    forwardSpeed = Math.min(target, forwardSpeed + BicycleRules.ACCEL);
                } else {
                    forwardSpeed *= BicycleRules.COAST_DRAG;
                }
            } else if (hasRider && throttleInput < -0.05F) {
                if (forwardSpeed > 0.02) {
                    forwardSpeed *= BicycleRules.BRAKE_DRAG;
                } else {
                    double target = -maxReverse * Math.abs(throttleInput);
                    forwardSpeed = Math.max(target, forwardSpeed - BicycleRules.ACCEL * 0.6);
                }
            } else {
                // Coast gently when letting go.
                forwardSpeed *= BicycleRules.COAST_DRAG;
                if (Math.abs(forwardSpeed) < BicycleRules.STOP_EPS) forwardSpeed = 0.0;
            }

            // Smooth steering angle toward input (positive leftImpulse steers left = negative yaw delta).
            float targetSteer = steerInput * BicycleRules.MAX_STEER_DEG;
            float rate = Math.abs(steerInput) > 0.05F ? BicycleRules.STEER_RATE_DEG : BicycleRules.STEER_RETURN_RATE;
            steerAngle = approach(steerAngle, targetSteer, rate);

            // Does NOT turn on the spot: yaw only changes while rolling.
            float targetLean = 0.0F;
            if (Math.abs(forwardSpeed) >= BicycleRules.MIN_SPEED_FOR_TURN) {
                float speedSign = forwardSpeed >= 0.0 ? 1.0F : -1.0F;
                float turnDelta = -steerAngle * (float) Math.abs(forwardSpeed) * BicycleRules.TURN_RATE_SCALE * speedSign;
                this.setYRot(this.getYRot() + turnDelta);
                this.yRotO = this.getYRot() - turnDelta;
                targetLean = Mth.clamp(-steerAngle * (float) (Math.abs(forwardSpeed) / BicycleRules.SPRINT_SPEED_BPT) * 0.65F,
                        -BicycleRules.MAX_LEAN_DEG, BicycleRules.MAX_LEAN_DEG);
            }
            lean = Mth.lerp(BicycleRules.LEAN_LERP, lean, targetLean);

            double vy = this.getDeltaMovement().y;
            if (!this.onGround()) {
                vy = Math.max(-BicycleRules.MAX_FALL_SPEED, vy - BicycleRules.GRAVITY);
            } else if (vy < 0.0) {
                vy = 0.0;
            }

            float rad = this.getYRot() * Mth.DEG_TO_RAD;
            double vx = -Math.sin(rad) * forwardSpeed;
            double vz = Math.cos(rad) * forwardSpeed;
            this.setDeltaMovement(vx, vy, vz);
            double prevX = this.getX(), prevZ = this.getZ();
            this.move(MoverType.SELF, this.getDeltaMovement());

            // Hit a full 1-block wall/step: stop cleanly.
            if (this.horizontalCollision) {
                forwardSpeed = 0.0;
            }

            double moved = Math.hypot(this.getX() - prevX, this.getZ() - prevZ);
            if (moved > 0.0001) {
                float sign = forwardSpeed >= 0.0 ? 1.0F : -1.0F;
                wheelTurn = Mth.wrapDegrees((wheelTurn + (float) (moved / BicycleRules.WHEEL_RADIUS) * sign) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
            }
            pedalling = hasRider && throttleInput > 0.05F && Math.abs(forwardSpeed) > 0.01;

            if (!this.level().isClientSide()) {
                entityData.set(DATA_WHEEL_TURN, wheelTurn);
                entityData.set(DATA_STEER_ANGLE, steerAngle);
                entityData.set(DATA_LEAN, lean);
                entityData.set(DATA_PEDALLING, pedalling);
            }
        }
        // Keep rider body loosely aligned with the bike frame.
        if (getControllingPassenger() instanceof Player rider) {
            rider.setYBodyRot(this.getYRot());
        }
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
        wheelTurn = tag.getFloat("WheelTurn");
        steerAngle = tag.getFloat("SteerAngle");
        entityData.set(DATA_WHEEL_TURN, wheelTurn);
        entityData.set(DATA_STEER_ANGLE, steerAngle);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("Speed", forwardSpeed);
        tag.putFloat("WheelTurn", wheelTurn);
        tag.putFloat("SteerAngle", steerAngle);
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.BICYCLE.get());
    }
}
