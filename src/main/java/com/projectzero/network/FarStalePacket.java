package com.projectzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/** Server to client: these tiles of far land have changed since they were sent (§43). */
public record FarStalePacket(ResourceLocation dimension, long[] keys) {
    public static void encode(FarStalePacket msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.dimension);
        buf.writeLongArray(msg.keys);
    }

    public static FarStalePacket decode(FriendlyByteBuf buf) {
        return new FarStalePacket(buf.readResourceLocation(), buf.readLongArray());
    }

    public static void handle(FarStalePacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.projectzero.client.farview.FarView.stale(msg.dimension, msg.keys));
        ctx.setPacketHandled(true);
    }
}
