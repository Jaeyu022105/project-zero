package com.projectzero.network;

import com.projectzero.client.ClientStaminaCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Syncs the local player's current stamina, max stamina, and exhausted flag to the client. */
public record SyncStaminaPacket(float current, float max, boolean exhausted) {

    public static void encode(SyncStaminaPacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.current);
        buf.writeFloat(msg.max);
        buf.writeBoolean(msg.exhausted);
    }

    public static SyncStaminaPacket decode(FriendlyByteBuf buf) {
        return new SyncStaminaPacket(buf.readFloat(), buf.readFloat(), buf.readBoolean());
    }

    public static void handle(SyncStaminaPacket msg, CustomPayloadEvent.Context ctx) {
        ClientStaminaCache.set(msg.current, msg.max, msg.exhausted);
        ctx.setPacketHandled(true);
    }
}
