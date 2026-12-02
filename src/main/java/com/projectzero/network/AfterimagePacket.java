package com.projectzero.network;

import com.projectzero.client.ClientAfterimageCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Server to client: spawns a purely visual fading afterimage of a player at a captured pose
 * (DESIGN-DOCUMENT.md §4 "Shadow Step afterimage"). Sent to tracking clients and the caster.
 */
public record AfterimagePacket(
        int playerId,
        double x, double y, double z,
        float bodyYaw, float headYaw, float pitch,
        boolean crouching,
        int animId, float animProgress,
        int durationTicks,
        int tintRgb
) {
    public static void encode(AfterimagePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.playerId);
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeFloat(msg.bodyYaw);
        buf.writeFloat(msg.headYaw);
        buf.writeFloat(msg.pitch);
        buf.writeBoolean(msg.crouching);
        buf.writeVarInt(msg.animId);
        buf.writeFloat(msg.animProgress);
        buf.writeVarInt(msg.durationTicks);
        buf.writeInt(msg.tintRgb);
    }

    public static AfterimagePacket decode(FriendlyByteBuf buf) {
        return new AfterimagePacket(
                buf.readVarInt(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readBoolean(),
                buf.readVarInt(), buf.readFloat(),
                buf.readVarInt(),
                buf.readInt()
        );
    }

    public static void handle(AfterimagePacket msg, CustomPayloadEvent.Context ctx) {
        ClientAfterimageCache.add(msg);
        ctx.setPacketHandled(true);
    }
}
