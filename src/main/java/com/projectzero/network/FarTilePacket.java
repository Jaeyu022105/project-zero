package com.projectzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/** Server to client: one tile of far land, packed by {@code FarTile} (§43). */
public record FarTilePacket(ResourceLocation dimension, long key, byte[] tile) {
    public static void encode(FarTilePacket msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.dimension);
        buf.writeLong(msg.key);
        buf.writeByteArray(msg.tile);
    }

    public static FarTilePacket decode(FriendlyByteBuf buf) {
        return new FarTilePacket(buf.readResourceLocation(), buf.readLong(), buf.readByteArray());
    }

    public static void handle(FarTilePacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.projectzero.client.farview.FarView.receive(msg.dimension, msg.key, msg.tile));
        ctx.setPacketHandled(true);
    }
}
