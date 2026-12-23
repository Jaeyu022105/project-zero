package com.projectzero.network;

import com.projectzero.client.magic.glyph.ClientGlyphs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Server to client: a monster's magic circle that stands in the world on its own for {@code ticks}. */
public record WorldGlyphPacket(int kind, String style, int core, int edge, Vec3 at, Vec3 facing, float radius, int ticks) {
    /** On the floor, filling up until it goes off; where a shard will land; hanging in the air. */
    public static final int FLOOR = 0, LANDING = 1, PORTAL = 2;

    public static void encode(WorldGlyphPacket m, FriendlyByteBuf b) {
        b.writeByte(m.kind);
        b.writeUtf(m.style, 64);
        b.writeInt(m.core);
        b.writeInt(m.edge);
        b.writeVec3(m.at);
        b.writeFloat((float) m.facing.x);
        b.writeFloat((float) m.facing.y);
        b.writeFloat((float) m.facing.z);
        b.writeFloat(m.radius);
        b.writeVarInt(m.ticks);
    }

    public static WorldGlyphPacket decode(FriendlyByteBuf b) {
        return new WorldGlyphPacket(b.readByte(), b.readUtf(64), b.readInt(), b.readInt(), b.readVec3(),
                new Vec3(b.readFloat(), b.readFloat(), b.readFloat()), b.readFloat(), b.readVarInt());
    }

    public static void handle(WorldGlyphPacket m, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientGlyphs.add(m));
        ctx.setPacketHandled(true);
    }
}
