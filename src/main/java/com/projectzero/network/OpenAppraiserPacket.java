package com.projectzero.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Server -> Client: opens {@link com.projectzero.client.AppraiserScreen} for {@code entityId}. */
public record OpenAppraiserPacket(int entityId) {
    public static void encode(OpenAppraiserPacket p, RegistryFriendlyByteBuf b) {
        b.writeVarInt(p.entityId);
    }

    public static OpenAppraiserPacket decode(RegistryFriendlyByteBuf b) {
        return new OpenAppraiserPacket(b.readVarInt());
    }

    public static void handle(OpenAppraiserPacket p, net.minecraftforge.event.network.CustomPayloadEvent.Context c) {
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.projectzero.client.AssociationClientHooks.openAppraiser(p.entityId)));
        c.setPacketHandled(true);
    }
}
