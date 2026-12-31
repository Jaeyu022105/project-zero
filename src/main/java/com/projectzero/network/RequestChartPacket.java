package com.projectzero.network;

import com.projectzero.continent.ContinentChart;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** The world chart is open and wants this continent. */
public record RequestChartPacket(int continent) {
    public static void encode(RequestChartPacket m, FriendlyByteBuf buf) { buf.writeVarInt(m.continent); }

    public static RequestChartPacket decode(FriendlyByteBuf buf) { return new RequestChartPacket(buf.readVarInt()); }

    public static void handle(RequestChartPacket m, CustomPayloadEvent.Context ctx) {
        if (ctx.getSender() != null) ContinentChart.request(ctx.getSender(), m.continent);
        ctx.setPacketHandled(true);
    }
}
