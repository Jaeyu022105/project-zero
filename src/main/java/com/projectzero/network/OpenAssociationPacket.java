package com.projectzero.network;

import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;

public record OpenAssociationPacket(BlockPos pos) {
    public static void encode(OpenAssociationPacket p,RegistryFriendlyByteBuf b){b.writeBlockPos(p.pos);}
    public static OpenAssociationPacket decode(RegistryFriendlyByteBuf b){return new OpenAssociationPacket(b.readBlockPos());}
    public static void handle(OpenAssociationPacket p,net.minecraftforge.event.network.CustomPayloadEvent.Context c){c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.projectzero.client.AssociationClientHooks.open(p.pos)));c.setPacketHandled(true);}
}
