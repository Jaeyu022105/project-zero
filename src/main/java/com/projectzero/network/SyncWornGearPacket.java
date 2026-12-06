package com.projectzero.network;

import com.projectzero.client.ClientWornGear;
import com.projectzero.jobs.JobRarity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Server to client: the gauntlets a player wears, for the worn-gear render layer.
 * Sent to the player and everyone tracking them. {@code itemId} null means bare hands.
 */
public record SyncWornGearPacket(int entityId, @Nullable ResourceLocation itemId, int rarityOrdinal,
                                 @Nullable ResourceLocation backpackId, ClientWornGear.Garb garb) {
    public static void encode(SyncWornGearPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeBoolean(msg.itemId != null);
        if (msg.itemId != null) buf.writeResourceLocation(msg.itemId);
        buf.writeVarInt(msg.rarityOrdinal + 1);
        buf.writeBoolean(msg.backpackId != null);
        if (msg.backpackId != null) buf.writeResourceLocation(msg.backpackId);
        ClientWornGear.Garb g = msg.garb;
        buf.writeVarInt(g.mantleSet() + 1);
        buf.writeInt(g.mantleColor());
        buf.writeVarInt(g.cloakSet() + 1);
        buf.writeInt(g.cloakColor());
        buf.writeVarInt(g.circle());
    }

    public static SyncWornGearPacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        ResourceLocation item = buf.readBoolean() ? buf.readResourceLocation() : null;
        int rarity = buf.readVarInt() - 1;
        ResourceLocation backpack = buf.readBoolean() ? buf.readResourceLocation() : null;
        ClientWornGear.Garb garb = new ClientWornGear.Garb(buf.readVarInt() - 1, buf.readInt(), buf.readVarInt() - 1, buf.readInt(),
                buf.readVarInt());
        return new SyncWornGearPacket(id, item, rarity, backpack, garb);
    }

    public static void handle(SyncWornGearPacket msg, CustomPayloadEvent.Context ctx) {
        ClientWornGear.setGauntlets(msg.entityId, msg.itemId == null ? null
                : new ClientWornGear.Worn(msg.itemId, JobRarity.byOrdinal(msg.rarityOrdinal)));
        ClientWornGear.setBackpack(msg.entityId, msg.backpackId == null ? null
                : new ClientWornGear.WornBackpack(msg.backpackId));
        ClientWornGear.setGarb(msg.entityId, msg.garb);
        ctx.setPacketHandled(true);
    }
}
