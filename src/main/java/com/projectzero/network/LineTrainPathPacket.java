package com.projectzero.network;

import com.projectzero.transport.LineTrainEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Server -> client: the rail line a {@link LineTrainEntity} runs along (track centres and rail heights, delta coded),
 * sent when a player starts seeing the train (DESIGN-DOCUMENT §16f, the ride through real land). With {@code keep}
 * above zero only the end of the path is new: the first {@code keep} cells stay (the platform the train was given).
 */
public record LineTrainPathPacket(int entityId, int keep, int[] x, int[] z, int[] y) {
    public static void encode(LineTrainPathPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.keep);
        int n = msg.x.length;
        buf.writeVarInt(n);
        int px = 0, pz = 0, py = 0;
        for (int i = 0; i < n; i++) {
            buf.writeVarLong(zig(msg.x[i] - px));
            buf.writeVarLong(zig(msg.z[i] - pz));
            buf.writeVarLong(zig(msg.y[i] - py));
            px = msg.x[i];
            pz = msg.z[i];
            py = msg.y[i];
        }
    }

    public static LineTrainPathPacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        int keep = buf.readVarInt();
        int n = buf.readVarInt();
        if (n < 0 || n > 200_000) n = 0;
        int[] x = new int[n], z = new int[n], y = new int[n];
        int px = 0, pz = 0, py = 0;
        for (int i = 0; i < n; i++) {
            px += (int) unzig(buf.readVarLong());
            pz += (int) unzig(buf.readVarLong());
            py += (int) unzig(buf.readVarLong());
            x[i] = px;
            z[i] = pz;
            y[i] = py;
        }
        return new LineTrainPathPacket(id, keep, x, z, y);
    }

    private static long zig(long v) {
        return (v << 1) ^ (v >> 63);
    }

    private static long unzig(long v) {
        return (v >>> 1) ^ -(v & 1);
    }

    public static void handle(LineTrainPathPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> LineTrainEntity.receivePath(msg.entityId, msg.keep, msg.x, msg.z, msg.y));
        ctx.setPacketHandled(true);
    }
}
