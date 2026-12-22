package com.projectzero.network;

import com.projectzero.magic.WardService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client to server: Lattice Ward raised (right-click held with a catalyst) or dropped. Validated by {@link WardService}. */
public record WardPacket(boolean down) {
    public static void encode(WardPacket m, FriendlyByteBuf buf) {
        buf.writeBoolean(m.down);
    }

    public static WardPacket decode(FriendlyByteBuf buf) {
        return new WardPacket(buf.readBoolean());
    }

    public static void handle(WardPacket m, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null && !(m.down && player.getVehicle() instanceof com.projectzero.city.BicycleEntity)) {
            WardService.handle(player, m.down);
        }
        ctx.setPacketHandled(true);
    }
}
