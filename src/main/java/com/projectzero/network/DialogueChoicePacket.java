package com.projectzero.network;

import com.projectzero.npc.dialogue.DialogueService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client to server: player selected a dialogue choice id for the active speaker. */
public record DialogueChoicePacket(int entityId, String optionId) {
    public static void encode(DialogueChoicePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeUtf(msg.optionId, 64);
    }

    public static DialogueChoicePacket decode(FriendlyByteBuf buf) {
        return new DialogueChoicePacket(buf.readVarInt(), buf.readUtf(64));
    }

    public static void handle(DialogueChoicePacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            DialogueService.choose(player, msg.entityId, msg.optionId);
        }
        ctx.setPacketHandled(true);
    }
}
