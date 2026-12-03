package com.projectzero.network;

import com.projectzero.client.DialogueClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/** Server to client: closes the active NPC dialogue screen if open. */
public record CloseDialoguePacket() {
    public static void encode(CloseDialoguePacket msg, FriendlyByteBuf buf) {}

    public static CloseDialoguePacket decode(FriendlyByteBuf buf) {
        return new CloseDialoguePacket();
    }

    public static void handle(CloseDialoguePacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> DialogueClientHooks::close);
        ctx.setPacketHandled(true);
    }
}
