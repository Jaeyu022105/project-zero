package com.projectzero.network;

import com.projectzero.gates.hidden.HiddenDungeonService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client to server: player chose "Leave with your life" (false) or "Be judged" (true) in a Trial Room. */
public record HiddenTrialChoicePacket(int slot, boolean beJudged) {
    public static void encode(HiddenTrialChoicePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slot);
        buf.writeBoolean(msg.beJudged);
    }

    public static HiddenTrialChoicePacket decode(FriendlyByteBuf buf) {
        return new HiddenTrialChoicePacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(HiddenTrialChoicePacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            HiddenDungeonService.handleTrialChoice(player, msg.slot, msg.beJudged);
        }
        ctx.setPacketHandled(true);
    }
}
