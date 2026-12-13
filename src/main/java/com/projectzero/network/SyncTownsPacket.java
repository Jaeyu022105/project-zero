package com.projectzero.network;

import com.projectzero.client.map.WorldMapMarkers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.ArrayList;
import java.util.List;

/** Syncs known Frontier Towns and higher-tier civilizations (plus reserved transport hubs) to client map markers. */
public record SyncTownsPacket(ResourceLocation dimension, List<Entry> towns) {
    public record Hub(String kind, BlockPos pos) {}
    public record Entry(String id, String name, BlockPos center, int tier, List<Hub> hubs) {
        public Entry { hubs = hubs == null ? List.of() : List.copyOf(hubs); }
    }

    public static void encode(SyncTownsPacket msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.dimension);
        buf.writeVarInt(msg.towns.size());
        for (Entry e : msg.towns) {
            buf.writeUtf(e.id, 64);
            buf.writeUtf(e.name, 64);
            buf.writeBlockPos(e.center);
            buf.writeVarInt(e.tier);
            buf.writeVarInt(e.hubs.size());
            for (Hub h : e.hubs) {
                buf.writeUtf(h.kind, 32);
                buf.writeBlockPos(h.pos);
            }
        }
    }

    public static SyncTownsPacket decode(FriendlyByteBuf buf) {
        ResourceLocation dim = buf.readResourceLocation();
        int count = Math.min(256, buf.readVarInt());
        List<Entry> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String id = buf.readUtf(64);
            String name = buf.readUtf(64);
            BlockPos center = buf.readBlockPos();
            int tier = buf.readVarInt();
            int hubCount = Math.min(16, buf.readVarInt());
            List<Hub> hubs = new ArrayList<>(hubCount);
            for (int h = 0; h < hubCount; h++) {
                hubs.add(new Hub(buf.readUtf(32), buf.readBlockPos()));
            }
            list.add(new Entry(id, name, center, tier, hubs));
        }
        return new SyncTownsPacket(dim, list);
    }

    public static void handle(SyncTownsPacket msg, CustomPayloadEvent.Context ctx) {
        WorldMapMarkers.setCivilizations(msg.dimension, msg.towns.stream()
                .map(e -> new WorldMapMarkers.Civilization(e.id, e.center, e.tier, e.name))
                .toList());
        List<WorldMapMarkers.Route> hubs = new ArrayList<>();
        for (Entry e : msg.towns) {
            for (int i = 0; i < e.hubs.size(); i++) {
                Hub h = e.hubs.get(i);
                String label = "train_station".equals(h.kind) ? e.name + " Train Station"
                        : ("train_halt".equals(h.kind) ? e.name + " Train Halt" : e.name + " (" + h.kind + ")");
                hubs.add(new WorldMapMarkers.Route(e.id + ":" + h.kind + ":" + i, List.of(h.pos), h.kind, label));
            }
        }
        WorldMapMarkers.setRoutes(msg.dimension, hubs);
        ctx.setPacketHandled(true);
    }
}
