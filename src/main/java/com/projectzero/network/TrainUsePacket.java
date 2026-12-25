package com.projectzero.network;

import com.projectzero.transport.TrainService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client -> server: a passenger of a moving train right-clicked something in it (the bell cord, a seat, the cab door
 * or the driver's controls), given as a cell of the train and the point of that cell they hit (DESIGN-DOCUMENT §16f). The server checks that it is there and within reach.
 */
public record TrainUsePacket(BlockPos cell, Vec3 hit) {
    public static void encode(TrainUsePacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.cell);
        buf.writeVec3(msg.hit);
    }

    public static TrainUsePacket decode(FriendlyByteBuf buf) {
        return new TrainUsePacket(buf.readBlockPos(), buf.readVec3());
    }

    public static void handle(TrainUsePacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender != null) ctx.enqueueWork(() -> TrainService.onUseAboard(sender, msg.cell, msg.hit));
        ctx.setPacketHandled(true);
    }
}
