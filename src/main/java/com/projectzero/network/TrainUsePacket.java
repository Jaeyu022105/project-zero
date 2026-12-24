package com.projectzero.network;

import com.projectzero.transport.TrainService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client -> server: a passenger of a moving train right-clicked something in it (the bell cord or a seat), given as a
 * cell of the train (DESIGN-DOCUMENT §16f). The server checks that it is there and within reach.
 */
public record TrainUsePacket(BlockPos cell) {
    public static void encode(TrainUsePacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.cell);
    }

    public static TrainUsePacket decode(FriendlyByteBuf buf) {
        return new TrainUsePacket(buf.readBlockPos());
    }

    public static void handle(TrainUsePacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender != null) ctx.enqueueWork(() -> TrainService.onUseAboard(sender, msg.cell));
        ctx.setPacketHandled(true);
    }
}
