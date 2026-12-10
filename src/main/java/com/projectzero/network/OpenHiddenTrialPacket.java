package com.projectzero.network;

import com.projectzero.client.HiddenTrialScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/** Server to client: opens the System judgement window inside a Hidden Dungeon Trial Room (§9). */
public record OpenHiddenTrialPacket(int slot, boolean kneelingCourt) {
    public static void encode(OpenHiddenTrialPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slot);
        buf.writeBoolean(msg.kneelingCourt);
    }

    public static OpenHiddenTrialPacket decode(FriendlyByteBuf buf) {
        return new OpenHiddenTrialPacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(OpenHiddenTrialPacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                Minecraft.getInstance().setScreen(new HiddenTrialScreen(msg.slot, msg.kneelingCourt)));
        ctx.setPacketHandled(true);
    }
}
