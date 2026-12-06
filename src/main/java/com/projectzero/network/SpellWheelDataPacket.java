package com.projectzero.network;

import com.projectzero.client.magic.ClientWheelCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client: the spells the held catalyst can load, for the spell wheel (§3e).
 *
 * @param loaded the catalyst's loaded spell, or null for the default strike
 */
public record SpellWheelDataPacket(List<Entry> entries, ResourceLocation loaded) {
    /** One spell: its wheel segment ({@code SpellSpec.Role} ordinal), element, cast type, tiers, cost and cooldown. */
    public record Entry(ResourceLocation id, int role, int element, int castType, int maxTier, int manaCost,
                        int cooldownLeft, int cooldownTotal) {}

    private static final int MAX = 256;

    public static void encode(SpellWheelDataPacket m, FriendlyByteBuf buf) {
        int n = Math.min(MAX, m.entries.size());
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            Entry e = m.entries.get(i);
            buf.writeResourceLocation(e.id());
            buf.writeByte(e.role());
            buf.writeByte(e.element());
            buf.writeByte(e.castType());
            buf.writeByte(e.maxTier());
            buf.writeVarInt(e.manaCost());
            buf.writeVarInt(e.cooldownLeft());
            buf.writeVarInt(e.cooldownTotal());
        }
        buf.writeBoolean(m.loaded != null);
        if (m.loaded != null) buf.writeResourceLocation(m.loaded);
    }

    public static SpellWheelDataPacket decode(FriendlyByteBuf buf) {
        int n = Math.min(MAX, buf.readVarInt());
        List<Entry> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new Entry(buf.readResourceLocation(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }
        ResourceLocation loaded = buf.readBoolean() ? buf.readResourceLocation() : null;
        return new SpellWheelDataPacket(list, loaded);
    }

    public static void handle(SpellWheelDataPacket m, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientWheelCache.apply(m));
        ctx.setPacketHandled(true);
    }
}
