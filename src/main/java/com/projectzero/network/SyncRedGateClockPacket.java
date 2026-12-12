package com.projectzero.network;

import com.projectzero.client.ClientRedGateCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Syncs a Red Gate's independent inside day/night clock and time dilation ratio to hunters inside it (§9).
 */
public record SyncRedGateClockPacket(
        boolean inRedGate,
        long insideTicks,
        int timeRatio,
        String worldNameKey,
        String hazardType
) {
    public static SyncRedGateClockPacket inactive() {
        return new SyncRedGateClockPacket(false, 0L, 24, "", "none");
    }

    public static void encode(SyncRedGateClockPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.inRedGate);
        buf.writeVarLong(Math.max(0L, msg.insideTicks));
        buf.writeVarInt(Math.max(1, msg.timeRatio));
        buf.writeUtf(msg.worldNameKey == null ? "" : msg.worldNameKey, 128);
        buf.writeUtf(msg.hazardType == null ? "none" : msg.hazardType, 32);
    }

    public static SyncRedGateClockPacket decode(FriendlyByteBuf buf) {
        return new SyncRedGateClockPacket(
                buf.readBoolean(),
                buf.readVarLong(),
                buf.readVarInt(),
                buf.readUtf(128),
                buf.readUtf(32)
        );
    }

    public static void handle(SyncRedGateClockPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientRedGateCache.update(
                msg.inRedGate, msg.insideTicks, msg.timeRatio, msg.worldNameKey, msg.hazardType));
        ctx.setPacketHandled(true);
    }
}
