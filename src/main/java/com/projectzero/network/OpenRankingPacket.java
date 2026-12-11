package com.projectzero.network;

import com.projectzero.client.AssociationClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client: opens the Association Ranking window (Hunters tab + Guilds tab, §16c & §23d).
 */
public record OpenRankingPacket(
        List<Row> top,
        int selfPlace,
        Row self,
        int total,
        List<GuildRow> topGuilds,
        int totalGuilds
) {
    /** Rows sent at most. The board shows the top 10; the window has room for this many. */
    public static final int MAX_ROWS = 10;

    /** One hunter: place is 1-based, {@code you} marks the viewer's own row. */
    public record Row(int place, String name, int level, String rank, boolean you) {}

    /** One guild on the Guilds tab: sorted by clears, highest gate rank cleared, and guild level. */
    public record GuildRow(int place, String name, String tag, int level, int clears, String bestGate, boolean yours) {}

    public static void encode(OpenRankingPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.total);
        buf.writeVarInt(msg.top.size());
        for (Row r : msg.top) writeRow(buf, r);
        buf.writeVarInt(msg.selfPlace);
        if (msg.selfPlace > 0) writeRow(buf, msg.self);
        buf.writeVarInt(msg.totalGuilds);
        buf.writeVarInt(msg.topGuilds.size());
        for (GuildRow g : msg.topGuilds) writeGuildRow(buf, g);
    }

    public static OpenRankingPacket decode(FriendlyByteBuf buf) {
        int total = buf.readVarInt();
        int size = Math.min(buf.readVarInt(), MAX_ROWS);
        List<Row> top = new ArrayList<>(size);
        for (int i = 0; i < size; i++) top.add(readRow(buf));
        int selfPlace = buf.readVarInt();
        Row self = selfPlace > 0 ? readRow(buf) : null;
        int totalGuilds = buf.readVarInt();
        int gSize = Math.min(buf.readVarInt(), MAX_ROWS);
        List<GuildRow> guilds = new ArrayList<>(gSize);
        for (int i = 0; i < gSize; i++) guilds.add(readGuildRow(buf));
        return new OpenRankingPacket(List.copyOf(top), selfPlace, self, total, List.copyOf(guilds), totalGuilds);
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

    private static void writeGuildRow(FriendlyByteBuf buf, GuildRow g) {
        buf.writeVarInt(g.place);
        buf.writeUtf(g.name, 32);
        buf.writeUtf(g.tag, 8);
        buf.writeVarInt(g.level);
        buf.writeVarInt(g.clears);
        buf.writeUtf(g.bestGate, 4);
        buf.writeBoolean(g.yours);
    }

    private static GuildRow readGuildRow(FriendlyByteBuf buf) {
        return new GuildRow(buf.readVarInt(), buf.readUtf(32), buf.readUtf(8),
                buf.readVarInt(), buf.readVarInt(), buf.readUtf(4), buf.readBoolean());
    }

    public static void handle(OpenRankingPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> AssociationClientHooks.openRanking(
                        msg.top, msg.selfPlace > 0 ? msg.self : null, msg.total, msg.topGuilds, msg.totalGuilds)));
        ctx.setPacketHandled(true);
    }
}
