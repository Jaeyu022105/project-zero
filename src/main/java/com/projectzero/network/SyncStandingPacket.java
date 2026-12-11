package com.projectzero.network;

import com.projectzero.client.ClientStandingCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.ArrayList;
import java.util.List;

/** Server to client: syncs every faction's standing, met status, and next-band unlock hint (§22i). */
public record SyncStandingPacket(List<Entry> entries) {
    public record Entry(String factionId, String displayNameKey, int standing, boolean met, String nextUnlockKey) {}

    public static void encode(SyncStandingPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entries.size());
        for (Entry e : msg.entries) {
            buf.writeUtf(e.factionId, 64);
            buf.writeUtf(e.displayNameKey, 128);
            buf.writeVarInt(e.standing);
            buf.writeBoolean(e.met);
            buf.writeUtf(e.nextUnlockKey, 128);
        }
    }

    public static SyncStandingPacket decode(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 64);
        List<Entry> list = new ArrayList<>(Math.max(0, n));
        for (int i = 0; i < n; i++) {
            list.add(new Entry(
                    buf.readUtf(64),
                    buf.readUtf(128),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readUtf(128)));
        }
        return new SyncStandingPacket(List.copyOf(list));
    }

    public static void handle(SyncStandingPacket msg, CustomPayloadEvent.Context ctx) {
        ClientStandingCache.set(msg.entries);
        ctx.setPacketHandled(true);
    }
}
