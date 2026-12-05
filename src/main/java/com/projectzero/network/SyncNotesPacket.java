package com.projectzero.network;

import com.projectzero.client.ClientNotesCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/** Server to client: syncs unlocked Hunter's Notes entries and optionally opens the window. */
public record SyncNotesPacket(List<Entry> entries, boolean openScreen) {
    public record Entry(
            ResourceLocation entityId,
            String kind,
            List<String> weak,
            List<String> resist,
            List<String> immune
    ) {}

    public static void encode(SyncNotesPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.openScreen);
        buf.writeVarInt(msg.entries.size());
        for (Entry e : msg.entries) {
            buf.writeResourceLocation(e.entityId);
            buf.writeUtf(e.kind, 32);
            writeList(buf, e.weak);
            writeList(buf, e.resist);
            writeList(buf, e.immune);
        }
    }

    public static SyncNotesPacket decode(FriendlyByteBuf buf) {
        boolean open = buf.readBoolean();
        int count = Math.min(buf.readVarInt(), 256);
        List<Entry> list = new ArrayList<>(Math.max(0, count));
        for (int i = 0; i < count; i++) {
            ResourceLocation id = buf.readResourceLocation();
            String kind = buf.readUtf(32);
            list.add(new Entry(id, kind, readList(buf), readList(buf), readList(buf)));
        }
        return new SyncNotesPacket(list, open);
    }

    public static void handle(SyncNotesPacket msg, CustomPayloadEvent.Context ctx) {
        ClientNotesCache.update(msg.entries);
        if (msg.openScreen) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.projectzero.client.HuntersNotesScreen.open());
        }
        ctx.setPacketHandled(true);
    }

    private static void writeList(FriendlyByteBuf buf, List<String> vals) {
        buf.writeVarInt(vals.size());
        for (String s : vals) buf.writeUtf(s, 32);
    }

    private static List<String> readList(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 16);
        List<String> out = new ArrayList<>(Math.max(0, n));
        for (int i = 0; i < n; i++) out.add(buf.readUtf(32));
        return out;
    }
}
