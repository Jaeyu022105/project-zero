package com.projectzero.network;

import com.projectzero.client.ClientGroundRipples;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Server to client: a heavy blow hit the ground here and the blocks hop outward from it (DESIGN §40). */
public record GroundRipplePacket(double x, double y, double z, float radius) {
    public static void encode(GroundRipplePacket m, FriendlyByteBuf buf) {
        buf.writeDouble(m.x);
        buf.writeDouble(m.y);
        buf.writeDouble(m.z);
        buf.writeFloat(m.radius);
    }

    public static GroundRipplePacket decode(FriendlyByteBuf buf) {
        return new GroundRipplePacket(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat());
    }

    public static void handle(GroundRipplePacket m, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientGroundRipples.add(m));
        ctx.setPacketHandled(true);
    }
}
