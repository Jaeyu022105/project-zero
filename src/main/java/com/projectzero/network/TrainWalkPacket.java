package com.projectzero.network;

import com.projectzero.transport.TrainService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client -> server: a passenger on their feet in a moving train took a step; where their feet are now in the train's
 * own frame (DESIGN-DOCUMENT §16f). {@code rev} is the last place of the server's that this follows on from. The
 * server checks the step ({@link com.projectzero.transport.TrainRiders}).
 */
public record TrainWalkPacket(int rev, double x, double y, double z) {
    public static void encode(TrainWalkPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.rev);
        buf.writeFloat((float) msg.x);
        buf.writeFloat((float) msg.y);
        buf.writeFloat((float) msg.z);
    }

    public static TrainWalkPacket decode(FriendlyByteBuf buf) {
        return new TrainWalkPacket(buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(TrainWalkPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender != null) ctx.enqueueWork(() -> TrainService.onWalk(sender, msg.rev, msg.x, msg.y, msg.z));
        ctx.setPacketHandled(true);
    }
}
