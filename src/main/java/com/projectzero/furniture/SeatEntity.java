package com.projectzero.furniture;

import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The invisible thing a player rides while sitting on a chair. It sits on the seat surface, keeps the
 * sitter facing roughly the chair's way (like a boat does), stands them up beside the chair, and
 * removes itself once empty or once the chair is gone.
 */
public class SeatEntity extends Entity {
    /** How far the sitter may turn their body from the chair's facing, in degrees. */
    private static final float MAX_TURN = 80F;

    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    static SeatEntity createAt(Level level, BlockPos chair, double seatHeight, float yaw) {
        SeatEntity seat = new SeatEntity(ModEntities.FURNITURE_SEAT.get(), level);
        seat.setPos(chair.getX() + 0.5, chair.getY() + seatHeight - 0.05, chair.getZ() + 0.5);
        seat.setYRot(yaw);
        seat.yRotO = yaw;
        return seat;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        // Leave no orphans: gone when nobody sits, or when the chair was broken or pushed away.
        if (!isVehicle() || !(level().getBlockState(blockPosition()).getBlock() instanceof SeatBlock)) {
            ejectPassengers();
            discard();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        return new Vec3(0.0, 0.05, 0.0);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        clampRotation(passenger);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        clampRotation(passenger);
    }

    /** Body follows the chair; the head may look around within the same limit, as in a boat. */
    private void clampRotation(Entity passenger) {
        passenger.setYBodyRot(getYRot());
        float delta = Mth.wrapDegrees(passenger.getYRot() - getYRot());
        float clamped = Mth.clamp(delta, -MAX_TURN, MAX_TURN);
        passenger.yRotO += clamped - delta;
        passenger.setYRot(passenger.getYRot() + clamped - delta);
        passenger.setYHeadRot(passenger.getYRot());
    }

    /** Stand up in front of the chair if there is room, else to a side, behind, or on top. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockPos chair = blockPosition();
        Direction front = Direction.fromYRot(getYRot());
        Direction[] order = {front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()};
        for (Direction d : order) {
            BlockPos spot = chair.relative(d);
            for (int dy : new int[]{0, 1, -1}) {
                Vec3 found = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), spot.above(dy), true);
                if (found != null) return found;
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    public boolean isPickable() { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    // Seats are spawned on demand and never saved: a sitter who logs out stands up.
    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
