package com.projectzero.network;

import com.projectzero.combat.pvp.PvpService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.UUID;

/** C2S packet sent when the challenged player clicks Accept or Decline on the System duel request window. */
public record DuelResponsePacket(UUID challengerId, boolean accept) {

    public static void encode(DuelResponsePacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.challengerId);
        buf.writeBoolean(msg.accept);
    }

    public static DuelResponsePacket decode(FriendlyByteBuf buf) {
        return new DuelResponsePacket(buf.readUUID(), buf.readBoolean());
    }

    public static void handle(DuelResponsePacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            PvpService.respondDuel(player, msg.challengerId, msg.accept);
        }
        ctx.setPacketHandled(true);
    }
}
