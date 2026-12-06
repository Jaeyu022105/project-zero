package com.projectzero.network;

import com.projectzero.client.magic.ClientMagicFx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Server to client: a one-off spell visual the client draws as a mesh (beams, shockwave rings),
 * so the particle budget stays for impacts (MAGIC-COMBAT-PLAN §9b, §9d, §9i).
 *
 * @param kind  {@code KIND_*}
 * @param width beam width or ring radius in blocks
 * @param rgb   element edge color
 * @param ticks lifetime
 * @param extra beam: charge tier; ring: start radius ×100
 */
public record SpellFxPacket(int kind, double x0, double y0, double z0, double x1, double y1, double z1,
                            float width, int rgb, int ticks, int extra) {
    public static final int KIND_BEAM = 0, KIND_RING = 1, KIND_BLINK = 2;

    public static void encode(SpellFxPacket m, FriendlyByteBuf buf) {
        buf.writeByte(m.kind);
        buf.writeDouble(m.x0); buf.writeDouble(m.y0); buf.writeDouble(m.z0);
        buf.writeDouble(m.x1); buf.writeDouble(m.y1); buf.writeDouble(m.z1);
        buf.writeFloat(m.width);
        buf.writeInt(m.rgb);
        buf.writeVarInt(m.ticks);
        buf.writeVarInt(m.extra);
    }

    public static SpellFxPacket decode(FriendlyByteBuf buf) {
        return new SpellFxPacket(buf.readByte(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readInt(),
                buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(SpellFxPacket m, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientMagicFx.add(m));
        ctx.setPacketHandled(true);
    }
}
