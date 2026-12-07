package com.projectzero.network;

import com.projectzero.client.AssociationClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client: opens the Association Ranking window. Carries the top rows of the ranking,
 * the viewer's own row (when they are below the top rows) and the total number of hunters.
 */
public record OpenRankingPacket(List<Row> top, int selfPlace, Row self, int total) {
    /** Rows sent at most. The board shows the top 10; the window has room for this many. */
    public static final int MAX_ROWS = 10;

    /** One hunter: place is 1-based, {@code you} marks the viewer's own row. */
    public record Row(int place, String name, int level, String rank, boolean you) {}

    public static void encode(OpenRankingPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.total);
        buf.writeVarInt(msg.top.size());
        for (Row r : msg.top) writeRow(buf, r);
        buf.writeVarInt(msg.selfPlace);
        if (msg.selfPlace > 0) writeRow(buf, msg.self);
    }

    public static OpenRankingPacket decode(FriendlyByteBuf buf) {
        int total = buf.readVarInt();
        int size = Math.min(buf.readVarInt(), MAX_ROWS);
        List<Row> top = new ArrayList<>(size);
        for (int i = 0; i < size; i++) top.add(readRow(buf));
        int selfPlace = buf.readVarInt();
        Row self = selfPlace > 0 ? readRow(buf) : null;
        return new OpenRankingPacket(List.copyOf(top), selfPlace, self, total);
    }

    private static void writeRow(FriendlyByteBuf buf, Row r) {
        buf.writeVarInt(r.place);
        buf.writeUtf(r.name, 32);
        buf.writeVarInt(r.level);
        buf.writeUtf(r.rank, 4);
        buf.writeBoolean(r.you);
    }

    private static Row readRow(FriendlyByteBuf buf) {
        return new Row(buf.readVarInt(), buf.readUtf(32), buf.readVarInt(), buf.readUtf(4), buf.readBoolean());
    }

    public static void handle(OpenRankingPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> AssociationClientHooks.openRanking(msg.top, msg.selfPlace > 0 ? msg.self : null, msg.total)));
        ctx.setPacketHandled(true);
    }
}
