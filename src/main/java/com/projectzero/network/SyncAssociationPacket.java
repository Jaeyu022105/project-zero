package com.projectzero.network;

import com.projectzero.client.ClientAssociationCache;
import net.minecraft.network.RegistryFriendlyByteBuf;

public record SyncAssociationPacket(boolean registered,boolean hasLicense,String rank) {
    public static void encode(SyncAssociationPacket p, RegistryFriendlyByteBuf b){b.writeBoolean(p.registered);b.writeBoolean(p.hasLicense);b.writeUtf(p.rank,8);}
    public static SyncAssociationPacket decode(RegistryFriendlyByteBuf b){return new SyncAssociationPacket(b.readBoolean(),b.readBoolean(),b.readUtf(8));}
    public static void handle(SyncAssociationPacket p, net.minecraftforge.event.network.CustomPayloadEvent.Context c){c.enqueueWork(()->ClientAssociationCache.set(p.registered,p.hasLicense,p.rank));c.setPacketHandled(true);}
}
