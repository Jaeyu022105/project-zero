package com.projectzero.network;

import com.projectzero.client.ClientGrandmasterCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/** Server -> Client sync of the player's Grandmaster Path progress and 6th stat (Martial Sum, §22i). */
public record SyncGrandmasterPacket(
        String activePathId,
        int currentStep,
        String masteredPathId,
        int specialStatValue,
        int morningsDone
) {
    public static void encode(SyncGrandmasterPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.activePathId, 64);
        buf.writeVarInt(msg.currentStep);
        buf.writeUtf(msg.masteredPathId, 64);
        buf.writeVarInt(msg.specialStatValue);
        buf.writeVarInt(msg.morningsDone);
    }

    public static SyncGrandmasterPacket decode(FriendlyByteBuf buf) {
        return new SyncGrandmasterPacket(
                buf.readUtf(64),
                buf.readVarInt(),
                buf.readUtf(64),
                buf.readVarInt(),
                buf.readVarInt()
        );
    }

    public static void handle(SyncGrandmasterPacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientGrandmasterCache.update(
                msg.activePathId, msg.currentStep, msg.masteredPathId, msg.specialStatValue, msg.morningsDone));
        ctx.setPacketHandled(true);
    }
}
