package com.projectzero.network;

import com.projectzero.client.ClientSuddenCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** The running Sudden Quest for its panel: sent when it starts, when something counts and when it ends. */
public record SyncSuddenPacket(int state, int kind, int have, int goal, int left, int total) {
    public static final int RUNNING = 0, DONE = 1, LOST = 2;

    public static void encode(SyncSuddenPacket m, FriendlyByteBuf b) {
        for (int v : new int[]{m.state, m.kind, m.have, m.goal, m.left, m.total}) b.writeVarInt(v);
    }

    public static SyncSuddenPacket decode(FriendlyByteBuf b) {
        return new SyncSuddenPacket(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt());
    }

    public static void handle(SyncSuddenPacket m, CustomPayloadEvent.Context ctx) {
        ClientSuddenCache.set(m);
        ctx.setPacketHandled(true);
    }
}
