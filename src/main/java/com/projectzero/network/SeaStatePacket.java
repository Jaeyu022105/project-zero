package com.projectzero.network;

import com.projectzero.sea.swell.ClientSeaState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Server to client: how rough the sea of the player's continent is, 0 fair to 1 storm (§36l). */
public record SeaStatePacket(float rough) {
    public static void encode(SeaStatePacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.rough);
    }

    public static SeaStatePacket decode(FriendlyByteBuf buf) {
        return new SeaStatePacket(buf.readFloat());
    }

    public static void handle(SeaStatePacket msg, CustomPayloadEvent.Context ctx) {
        ClientSeaState.rough = msg.rough;
        ctx.setPacketHandled(true);
    }
}
