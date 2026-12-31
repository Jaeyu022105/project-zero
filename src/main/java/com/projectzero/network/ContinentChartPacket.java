package com.projectzero.network;

import com.projectzero.client.map.WorldChart;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/** A continent for the world chart: kinds of land, then heights, deflated ({@link com.projectzero.continent.ContinentChart}). */
public record ContinentChartPacket(int continent, boolean known, byte[] data) {
    public static void encode(ContinentChartPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.continent);
        buf.writeBoolean(m.known);
        buf.writeByteArray(m.data);
    }

    public static ContinentChartPacket decode(FriendlyByteBuf buf) {
        return new ContinentChartPacket(buf.readVarInt(), buf.readBoolean(), buf.readByteArray(1 << 16));
    }

    public static void handle(ContinentChartPacket m, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WorldChart.receive(m));
        ctx.setPacketHandled(true);
    }
}
