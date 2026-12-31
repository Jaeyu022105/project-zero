package com.projectzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/** Asks a new player on which continent they awaken (DESIGN-DOCUMENT §20). Answered by {@link ChooseStartPacket}. */
public record OpenAwakeningPacket() {
    public static void encode(OpenAwakeningPacket m, FriendlyByteBuf buf) {}

    public static OpenAwakeningPacket decode(FriendlyByteBuf buf) { return new OpenAwakeningPacket(); }

    public static void handle(OpenAwakeningPacket m, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.projectzero.client.menu.AwakeningScreen.openInWorld());
        ctx.setPacketHandled(true);
    }
}
