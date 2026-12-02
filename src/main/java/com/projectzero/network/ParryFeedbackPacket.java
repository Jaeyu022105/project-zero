package com.projectzero.network;

import com.projectzero.client.ClientParryFeedback;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Server to client: notifies the client of a clean parry, plain block, or riposte finisher
 * so client hitstop / camera feel can be wired by Claude later.
 */
public record ParryFeedbackPacket(int playerId, int attackerId, int kind, int hitstopTicks) {
    public static final int KIND_PARRY = 0;
    public static final int KIND_BLOCK = 1;
    public static final int KIND_RIPOSTE = 2;

    public static void encode(ParryFeedbackPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.playerId);
        buf.writeVarInt(msg.attackerId);
        buf.writeVarInt(msg.kind);
        buf.writeVarInt(msg.hitstopTicks);
    }

    public static ParryFeedbackPacket decode(FriendlyByteBuf buf) {
        return new ParryFeedbackPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(ParryFeedbackPacket msg, CustomPayloadEvent.Context ctx) {
        ClientParryFeedback.onFeedback(msg.playerId, msg.attackerId, msg.kind, msg.hitstopTicks);
        ctx.setPacketHandled(true);
    }
}
