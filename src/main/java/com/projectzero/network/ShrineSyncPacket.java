package com.projectzero.network;

import com.projectzero.client.shrine.ClientShrine;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Server to client: which chains of the Chained Edge have fallen for this player, and whether they took the sword. */
public record ShrineSyncPacket(int fallen, boolean taken) {
    public static void encode(ShrineSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.fallen);
        buf.writeBoolean(msg.taken);
    }

    public static ShrineSyncPacket decode(FriendlyByteBuf buf) { return new ShrineSyncPacket(buf.readByte() & 31, buf.readBoolean()); }

    public static void handle(ShrineSyncPacket msg, CustomPayloadEvent.Context ctx) {
        ClientShrine.set(msg.fallen, msg.taken);
        ctx.setPacketHandled(true);
    }
}
