package com.projectzero.network;

import com.projectzero.client.map.ClientExploration;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.ArrayList;
import java.util.List;

/** Bounded client update of visited and charted chunk coordinates in one dimension. */
public record SyncExplorationPacket(ResourceLocation dimension, boolean charted, boolean reset,
                                    boolean clearTerrain, List<Long> chunks) {
    public SyncExplorationPacket { chunks = List.copyOf(chunks); }

    public static void encode(SyncExplorationPacket packet, FriendlyByteBuf buf) {
        buf.writeResourceLocation(packet.dimension());
        buf.writeBoolean(packet.charted());
        buf.writeBoolean(packet.reset());
        buf.writeBoolean(packet.clearTerrain());
        buf.writeVarInt(packet.chunks().size());
        for (long chunk : packet.chunks()) buf.writeLong(chunk);
    }

    public static SyncExplorationPacket decode(FriendlyByteBuf buf) {
        ResourceLocation dimension = buf.readResourceLocation();
        boolean charted = buf.readBoolean(), reset = buf.readBoolean(), clearTerrain = buf.readBoolean();
        int count = Math.min(buf.readVarInt(), 3500);
        List<Long> chunks = new ArrayList<>(count);
        for (int i = 0; i < count; i++) chunks.add(buf.readLong());
        return new SyncExplorationPacket(dimension, charted, reset, clearTerrain, chunks);
    }

    public static void handle(SyncExplorationPacket packet, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            if (packet.clearTerrain()) com.projectzero.client.map.MapTileCache.clearDimension(packet.dimension());
            ClientExploration.receive(packet.dimension(), packet.charted(), packet.reset(), packet.chunks());
        });
        ctx.setPacketHandled(true);
    }
}
