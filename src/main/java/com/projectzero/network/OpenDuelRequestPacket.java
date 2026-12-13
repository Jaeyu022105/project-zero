package com.projectzero.network;

import com.projectzero.client.ScreenClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.UUID;

/** S2C packet opening the System-style duel challenge window on the invited player's client. */
public record OpenDuelRequestPacket(UUID challengerId, String challengerName) {

    public static void encode(OpenDuelRequestPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.challengerId);
        buf.writeUtf(msg.challengerName, 64);
    }

    public static OpenDuelRequestPacket decode(FriendlyByteBuf buf) {
        return new OpenDuelRequestPacket(buf.readUUID(), buf.readUtf(64));
    }

    public static void handle(OpenDuelRequestPacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ScreenClientHooks.openDuelRequest(msg.challengerId, msg.challengerName));
        ctx.setPacketHandled(true);
    }
}
