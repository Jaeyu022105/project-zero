package com.projectzero.network;

import com.projectzero.farview.FarService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client to server: the far land tiles the player still wants, best first (§43). */
public record FarWantPacket(long[] keys) {
    private static final int MOST = 512;
    /** Sent once when the far view is switched off. */
    public static final long[] NO_MORE = {-1};

    public static void encode(FarWantPacket msg, FriendlyByteBuf buf) {
        buf.writeLongArray(msg.keys);
    }

    public static FarWantPacket decode(FriendlyByteBuf buf) {
        return new FarWantPacket(buf.readLongArray(null, MOST));
    }

    public static void handle(FarWantPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) FarService.want(player, msg.keys);
        ctx.setPacketHandled(true);
    }
}
