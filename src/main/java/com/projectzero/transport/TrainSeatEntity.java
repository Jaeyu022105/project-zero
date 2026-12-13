package com.projectzero.transport;

import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Tiny invisible, model-less seat entity spawned when a player sits in a parked train carriage seat
 * (DESIGN-DOCUMENT.md §16f). Discards itself as soon as unoccupied so no orphan entities accumulate.
 */
public class TrainSeatEntity extends Entity {
    private String stationTownId = "";
    private int seatNumber = 1;
    private int emptyTicks = 0;

    public TrainSeatEntity(EntityType<? extends TrainSeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static TrainSeatEntity createAt(Level level, BlockPos seatBlock, float lookYaw,
                                           String stationTownId, int seatNumber) {
        TrainSeatEntity seat = new TrainSeatEntity(ModEntities.TRAIN_SEAT.get(), level);
        seat.setPos(seatBlock.getX() + 0.5, seatBlock.getY() + 0.28, seatBlock.getZ() + 0.5);
        seat.setYRot(lookYaw);
        seat.stationTownId = stationTownId != null ? stationTownId : "";
        seat.seatNumber = Math.max(1, seatNumber);
        return seat;
    }

    public String stationTownId() { return stationTownId; }
    public int seatNumber() { return seatNumber; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (this.getPassengers().isEmpty()) {
                emptyTicks++;
                if (emptyTicks > 10) {
                    this.discard();
                }
            } else {
                emptyTicks = 0;
            }
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, net.minecraft.world.entity.EntityDimensions dimensions, float partialTick) {
        return new Vec3(0.0, 0.15, 0.0);
    }

    @Override
    public boolean isPickable() { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.stationTownId = tag.getString("StationTownId");
        this.seatNumber = Math.max(1, tag.getInt("SeatNumber"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("StationTownId", stationTownId);
        tag.putInt("SeatNumber", seatNumber);
    }
}
