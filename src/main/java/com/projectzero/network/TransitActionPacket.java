package com.projectzero.network;

import com.projectzero.city.VendingMachineBlock;
import com.projectzero.city.transit.ElevatorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client to server: a button pressed on something in a city (DESIGN-DOCUMENT §37). At an elevator's machine block,
 * {@code choice} is the stop the rider picked; at a vending machine it is the product. The server checks that the
 * player is really in that car, or in reach of that machine.
 */
public record TransitActionPacket(BlockPos pos, int choice) {
    private static final double REACH_SQR = 36;

    public static void encode(TransitActionPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.choice);
    }

    public static TransitActionPacket decode(FriendlyByteBuf buf) {
        return new TransitActionPacket(buf.readBlockPos(), buf.readVarInt());
    }

    public static void handle(TransitActionPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null && !player.isSpectator() && player.isAlive() && player.level().isLoaded(msg.pos)) {
            if (player.level().getBlockEntity(msg.pos) instanceof ElevatorBlockEntity car) {
                if (car.car().inflate(1).intersects(player.getBoundingBox())) car.call(msg.choice);
            } else if (player.level().getBlockState(msg.pos).getBlock() instanceof VendingMachineBlock machine
                    && player.distanceToSqr(msg.pos.getCenter()) <= REACH_SQR) {
                machine.buy(player, msg.pos, msg.choice);
            }
        }
        ctx.setPacketHandled(true);
    }
}
