package com.projectzero.network;

import com.projectzero.magic.SpellWheelService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client to server: the spell wheel (MAGIC-COMBAT-PLAN §3e). {@code REQUEST} asks for the held
 * catalyst's spell list ({@link SpellWheelDataPacket} answers); {@code LOAD} loads {@code spell} on
 * its left-click ("" = back to the Mana Bolt chain / Piercing Ray). Nothing on the server pauses.
 */
public record SpellWheelPacket(int action, String spell) {
    public static final int REQUEST = 0, LOAD = 1;

    public static void encode(SpellWheelPacket m, FriendlyByteBuf buf) {
        buf.writeByte(m.action);
        buf.writeUtf(m.spell, 128);
    }

    public static SpellWheelPacket decode(FriendlyByteBuf buf) {
        return new SpellWheelPacket(buf.readByte(), buf.readUtf(128));
    }

    public static void handle(SpellWheelPacket m, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            if (m.action == REQUEST) SpellWheelService.sendList(player);
            else if (m.action == LOAD) SpellWheelService.load(player, m.spell.isEmpty() ? null : ResourceLocation.tryParse(m.spell));
        }
        ctx.setPacketHandled(true);
    }
}
