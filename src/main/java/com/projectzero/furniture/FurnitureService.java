package com.projectzero.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Public API for furniture: sitting on chairs. */
public final class FurnitureService {
    private FurnitureService() {}

    /** Players must be this close (squared, to the seat's centre) to sit, like vanilla's reach for beds. */
    private static final double MAX_SIT_DIST_SQ = 3.0 * 3.0;

    /**
     * Seats {@code player} on the chair at {@code pos}, facing {@code facing}. Server side only.
     *
     * @return false when the seat is taken, too far, or the player is already riding something
     */
    public static boolean sit(Player player, BlockPos pos, Direction facing, double seatHeight) {
        Level level = player.level();
        if (level.isClientSide || player.isPassenger() || player.isSpectator()) return false;
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + seatHeight, pos.getZ() + 0.5) > MAX_SIT_DIST_SQ) return false;
        if (isOccupied(level, pos)) {
            player.displayClientMessage(Component.translatable("block.projectzero.seat.occupied"), true);
            return false;
        }
        SeatEntity seat = SeatEntity.createAt(level, pos, seatHeight, facing.toYRot());
        level.addFreshEntity(seat);
        if (!player.startRiding(seat, true)) {
            seat.discard();
            return false;
        }
        player.setYRot(facing.toYRot());
        player.setYHeadRot(facing.toYRot());
        player.setYBodyRot(facing.toYRot());
        return true;
    }

    /** True when someone already sits on the chair at {@code pos}. */
    public static boolean isOccupied(Level level, BlockPos pos) {
        for (SeatEntity seat : level.getEntitiesOfClass(SeatEntity.class, new AABB(pos))) {
            if (seat.isVehicle()) return true;
        }
        return false;
    }
}
