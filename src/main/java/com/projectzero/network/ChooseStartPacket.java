package com.projectzero.network;

import com.projectzero.continent.StartContinent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** The continent a new player chose to awaken on. The server takes it once, from somebody it asked. */
public record ChooseStartPacket(int continent) {
    public static void encode(ChooseStartPacket m, FriendlyByteBuf buf) { buf.writeVarInt(m.continent); }

    public static ChooseStartPacket decode(FriendlyByteBuf buf) { return new ChooseStartPacket(buf.readVarInt()); }

    public static void handle(ChooseStartPacket m, CustomPayloadEvent.Context ctx) {
        if (ctx.getSender() != null) StartContinent.choose(ctx.getSender(), m.continent);
        ctx.setPacketHandled(true);
    }
}
