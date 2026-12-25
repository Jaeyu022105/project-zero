package com.projectzero.network;

import com.projectzero.client.ClientSense;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.ArrayList;
import java.util.List;

/** Server to client: the creatures the player's Sense reaches right now (DESIGN §40). Replaces the last list. */
public record SensedMobsPacket(List<Sensed> mobs) {
    public static final int MOST = 128;
    public static final byte CALM = 0, HOSTILE = 1, HUNTING = 2, OWN = 3;

    /** @param type the entity type's registry number, @param mood one of the constants above */
    public record Sensed(int id, int type, float x, float y, float z, byte mood) {}

    public static void encode(SensedMobsPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.mobs.size());
        for (Sensed s : m.mobs) {
            buf.writeVarInt(s.id);
            buf.writeVarInt(s.type);
            buf.writeFloat(s.x);
            buf.writeFloat(s.y);
            buf.writeFloat(s.z);
            buf.writeByte(s.mood);
        }
    }

    public static SensedMobsPacket decode(FriendlyByteBuf buf) {
        int size = Math.min(MOST, buf.readVarInt());
        List<Sensed> mobs = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            mobs.add(new Sensed(buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readByte()));
        }
        return new SensedMobsPacket(mobs);
    }

    public static void handle(SensedMobsPacket m, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientSense.set(m.mobs));
        ctx.setPacketHandled(true);
    }
}
