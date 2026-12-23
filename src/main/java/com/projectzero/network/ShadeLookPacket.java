package com.projectzero.network;

import com.projectzero.den.shade.Shades;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Tells a client that the monster with this id is a shade of the Umbral Monarch, and of which grade (plus one). */
public record ShadeLookPacket(int entity, int grade) {
    public static void encode(ShadeLookPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entity);
        buf.writeVarInt(msg.grade);
    }

    public static ShadeLookPacket decode(FriendlyByteBuf buf) { return new ShadeLookPacket(buf.readVarInt(), buf.readVarInt()); }

    public static void handle(ShadeLookPacket msg, CustomPayloadEvent.Context ctx) {
        Shades.seen(msg.entity, msg.grade);
        ctx.setPacketHandled(true);
    }
}
