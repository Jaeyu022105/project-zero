package com.projectzero.network;

import com.projectzero.city.transit.ElevatorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client to server: a floor button pressed inside an elevator (DESIGN-DOCUMENT §37b). {@code stop} is a height above
 * the machine block; the server checks that the player is really in that car and that the shaft has a door there.
 */
public record ElevatorCallPacket(BlockPos machine, int stop) {
    public static void encode(ElevatorCallPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.machine);
        buf.writeVarInt(msg.stop);
    }

    public static ElevatorCallPacket decode(FriendlyByteBuf buf) {
        return new ElevatorCallPacket(buf.readBlockPos(), buf.readVarInt());
    }

    public static void handle(ElevatorCallPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null && !player.isSpectator() && player.level().isLoaded(msg.machine)
                && player.level().getBlockEntity(msg.machine) instanceof ElevatorBlockEntity car
                && car.car().inflate(1).intersects(player.getBoundingBox())) {
            car.call(msg.stop);
        }
        ctx.setPacketHandled(true);
    }
}
