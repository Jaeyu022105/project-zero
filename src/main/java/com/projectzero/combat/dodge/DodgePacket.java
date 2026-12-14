package com.projectzero.combat.dodge;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** C2S request to execute a dodge roll in horizontal direction (dirX, dirZ) or a backstep. */
public record DodgePacket(float dirX, float dirZ, boolean backstep) {

    public static void encode(DodgePacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.dirX);
        buf.writeFloat(msg.dirZ);
        buf.writeBoolean(msg.backstep);
    }

    public static DodgePacket decode(FriendlyByteBuf buf) {
        return new DodgePacket(buf.readFloat(), buf.readFloat(), buf.readBoolean());
    }

    public static void handle(DodgePacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            DodgeService.handleDodgeRequest(player, msg.dirX, msg.dirZ, msg.backstep);
        }
        ctx.setPacketHandled(true);
    }
}
