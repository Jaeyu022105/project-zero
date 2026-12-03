package com.projectzero.network;

import com.projectzero.client.ClientWalletCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Server to client: synchronizes the player's Marks balance. */
public record SyncWalletPacket(long balance) {
    public static void encode(SyncWalletPacket msg, FriendlyByteBuf buf) { buf.writeVarLong(msg.balance); }
    public static SyncWalletPacket decode(FriendlyByteBuf buf) { return new SyncWalletPacket(Math.max(0L, buf.readVarLong())); }
    public static void handle(SyncWalletPacket msg, CustomPayloadEvent.Context ctx) {
        ClientWalletCache.set(msg.balance);
        ctx.setPacketHandled(true);
    }
}
