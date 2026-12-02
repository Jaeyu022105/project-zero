package com.projectzero.network;

import com.projectzero.combat.ParryService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client to server: player started or released a guard. The server validates held item,
 * rate-limits packets, and decides parry vs plain block vs recovery.
 */
public record GuardPacket(boolean down) {
    public static void encode(GuardPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.down);
    }

    public static GuardPacket decode(FriendlyByteBuf buf) {
        return new GuardPacket(buf.readBoolean());
    }

    public static void handle(GuardPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            ParryService.handleGuardPacket(player, msg.down);
        }
        ctx.setPacketHandled(true);
    }
}
