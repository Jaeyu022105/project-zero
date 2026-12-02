package com.projectzero.network;

import com.projectzero.client.ClientSealedZoneCache;
import com.projectzero.gates.GateRank;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server to client: syncs all active Sealed Zones in the player's current dimension
 * so the client can draw dome visuals, sky tint, and minimap rings.
 */
public record SealedZoneSyncPacket(List<ZoneView> zones) {
    public record ZoneView(UUID id, BlockPos center, int radius, GateRank rank, int stateOrdinal) {}

    public static void encode(SealedZoneSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.zones.size());
        for (ZoneView z : msg.zones) {
            buf.writeUUID(z.id);
            buf.writeBlockPos(z.center);
            buf.writeVarInt(z.radius);
            buf.writeVarInt(z.rank.ordinal());
            buf.writeVarInt(z.stateOrdinal);
        }
    }

    public static SealedZoneSyncPacket decode(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<ZoneView> list = new ArrayList<>(count);
        GateRank[] ranks = GateRank.values();
        for (int i = 0; i < count; i++) {
            UUID id = buf.readUUID();
            BlockPos center = buf.readBlockPos();
            int radius = buf.readVarInt();
            int rankOrd = buf.readVarInt();
            GateRank rank = rankOrd >= 0 && rankOrd < ranks.length ? ranks[rankOrd] : GateRank.B;
            int stateOrd = buf.readVarInt();
            list.add(new ZoneView(id, center, radius, rank, stateOrd));
        }
        return new SealedZoneSyncPacket(list);
    }

    public static void handle(SealedZoneSyncPacket msg, CustomPayloadEvent.Context ctx) {
        ClientSealedZoneCache.set(msg.zones);
        ctx.setPacketHandled(true);
    }
}
