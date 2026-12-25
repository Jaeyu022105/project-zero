package com.projectzero.network;

import com.projectzero.client.magic.ClientWardCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Server to client: a caster's Lattice Ward (MAGIC-COMBAT-PLAN §5a, §9e). Sent to the caster and
 * everyone tracking them whenever it is raised, dropped, hit, breaks a panel or regrows one.
 *
 * @param active  ward is up
 * @param hp      each panel's HP as 0..255 of its max (0 = shattered)
 * @param event   {@code EVENT_*}
 * @param panel   the panel the event happened on (hits, shatters)
 * @param element palette ({@link com.projectzero.magic.MagicElement} ordinal)
 */
public record WardStatePacket(int entityId, boolean active, byte[] hp, int event, int panel, int element) {
    public static final int EVENT_NONE = 0, EVENT_RAISE = 1, EVENT_HIT = 2, EVENT_PERFECT = 3, EVENT_SHATTER = 4,
            EVENT_BREAK = 5, EVENT_REGROW = 6, EVENT_DROP = 7,
            /** A blow broke the panel and part of it reached the caster. */
            EVENT_PIERCE = 8;

    public static void encode(WardStatePacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.entityId);
        buf.writeBoolean(m.active);
        buf.writeByteArray(m.hp);
        buf.writeByte(m.event);
        buf.writeByte(m.panel);
        buf.writeByte(m.element);
    }

    public static WardStatePacket decode(FriendlyByteBuf buf) {
        return new WardStatePacket(buf.readVarInt(), buf.readBoolean(), buf.readByteArray(16), buf.readByte(),
                buf.readByte(), buf.readByte());
    }

    public static void handle(WardStatePacket m, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientWardCache.apply(m));
        ctx.setPacketHandled(true);
    }
}
