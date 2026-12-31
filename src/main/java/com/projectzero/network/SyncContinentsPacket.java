package com.projectzero.network;

import com.projectzero.client.map.ClientContinents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.List;

/** A player's own progress on the four continents (§16k): for the world chart, the licence and the minimap. */
public record SyncContinentsPacket(int start, List<Entry> continents) {
    /** {@code beaten} holds the entity ids of the mythical bosses this player has defeated there. */
    public record Entry(boolean reached, boolean open, boolean seal, int done, int needed, boolean bosses, List<String> beaten) {}

    public static void encode(SyncContinentsPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.start);
        buf.writeCollection(m.continents, (b, e) -> {
            b.writeBoolean(e.reached);
            b.writeBoolean(e.open);
            b.writeBoolean(e.seal);
            b.writeVarInt(e.done);
            b.writeVarInt(e.needed);
            b.writeBoolean(e.bosses);
            b.writeCollection(e.beaten, FriendlyByteBuf::writeUtf);
        });
    }

    public static SyncContinentsPacket decode(FriendlyByteBuf buf) {
        return new SyncContinentsPacket(buf.readVarInt(), buf.readList(b -> new Entry(b.readBoolean(), b.readBoolean(), b.readBoolean(),
                b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readList(FriendlyByteBuf::readUtf))));
    }

    public static void handle(SyncContinentsPacket m, CustomPayloadEvent.Context ctx) {
        ClientContinents.set(m);
        ctx.setPacketHandled(true);
    }
}
