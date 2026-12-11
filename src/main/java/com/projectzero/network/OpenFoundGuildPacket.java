package com.projectzero.network;

import com.projectzero.client.FoundGuildScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/**
 * Server -> client: opens the System-styled Found Guild window from the Association receptionist (§23d).
 */
public record OpenFoundGuildPacket(long foundingFee) {
    public static void encode(OpenFoundGuildPacket msg, FriendlyByteBuf buf) {
        buf.writeVarLong(msg.foundingFee);
    }

    public static OpenFoundGuildPacket decode(FriendlyByteBuf buf) {
        return new OpenFoundGuildPacket(buf.readVarLong());
    }

    public static void handle(OpenFoundGuildPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> Minecraft.getInstance().setScreen(new FoundGuildScreen(msg.foundingFee))));
        ctx.setPacketHandled(true);
    }
}
