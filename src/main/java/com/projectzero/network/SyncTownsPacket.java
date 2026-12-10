package com.projectzero.network;

import com.projectzero.client.map.WorldMapMarkers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.ArrayList;
import java.util.List;

/** Syncs known Frontier Towns (and future higher-tier civilizations) to client map markers. */
public record SyncTownsPacket(ResourceLocation dimension, List<Entry> towns) {
    public record Entry(String id, String name, BlockPos center, int tier) {}

    public static void encode(SyncTownsPacket msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.dimension);
        buf.writeVarInt(msg.towns.size());
        for (Entry e : msg.towns) {
            buf.writeUtf(e.id, 64);
            buf.writeUtf(e.name, 64);
            buf.writeBlockPos(e.center);
            buf.writeVarInt(e.tier);
        }
    }

    public static SyncTownsPacket decode(FriendlyByteBuf buf) {
        ResourceLocation dim = buf.readResourceLocation();
        int count = Math.min(256, buf.readVarInt());
        List<Entry> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(new Entry(buf.readUtf(64), buf.readUtf(64), buf.readBlockPos(), buf.readVarInt()));
        }
        return new SyncTownsPacket(dim, list);
    }

    public static void handle(SyncTownsPacket msg, CustomPayloadEvent.Context ctx) {
        WorldMapMarkers.setCivilizations(msg.dimension, msg.towns.stream()
                .map(e -> new WorldMapMarkers.Civilization(e.id, e.center, e.tier, e.name))
                .toList());
        ctx.setPacketHandled(true);
    }
}
