package com.projectzero.network;

import com.projectzero.client.sky.CloudMarks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Server to client: something went through the height of the clouds from {@code a} to {@code b} (DESIGN §43). The client
 * knows where its clouds are and drops what met none.
 *
 * @param kind   one of the constants below
 * @param source the entity that did it, so its next stretch carries on from this one; -1 for a single blow
 * @param radius how wide the cloud is touched, in blocks
 * @param ticks  how long the stretch took, for its speed
 */
public record CloudStirPacket(byte kind, int source, Vec3 a, Vec3 b, float radius, int ticks) {
    /** Burns a glowing hole; a round blast; a flyer's trail; thicker cloud and snow; lightning; a plain hole. */
    public static final byte FIRE = 0, BLAST = 1, WAKE = 2, FROST = 3, SPARK = 4, FORCE = 5;

    public static void encode(CloudStirPacket m, FriendlyByteBuf buf) {
        buf.writeByte(m.kind);
        buf.writeVarInt(m.source + 1);
        write(buf, m.a);
        write(buf, m.b);
        buf.writeFloat(m.radius);
        buf.writeVarInt(m.ticks);
    }

    public static CloudStirPacket decode(FriendlyByteBuf buf) {
        return new CloudStirPacket(buf.readByte(), buf.readVarInt() - 1, read(buf), read(buf), buf.readFloat(), buf.readVarInt());
    }

    private static void write(FriendlyByteBuf buf, Vec3 v) {
        buf.writeFloat((float) v.x);
        buf.writeFloat((float) v.y);
        buf.writeFloat((float) v.z);
    }

    private static Vec3 read(FriendlyByteBuf buf) {
        return new Vec3(buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(CloudStirPacket m, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> CloudMarks.stir(m));
        ctx.setPacketHandled(true);
    }
}
