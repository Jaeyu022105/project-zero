package com.projectzero.network;

import com.projectzero.transport.TrainService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client -> server: requests purchasing a train ticket for {@code direction} ("up" or "down")
 * from {@code stationTownId} (DESIGN-DOCUMENT.md §16f). Server validates everything.
 */
public record BuyTrainTicketPacket(String stationTownId, String direction) {
    public static void encode(BuyTrainTicketPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.stationTownId, 64);
        buf.writeUtf(msg.direction, 8);
    }

    public static BuyTrainTicketPacket decode(FriendlyByteBuf buf) {
        return new BuyTrainTicketPacket(buf.readUtf(64), buf.readUtf(8));
    }

    public static void handle(BuyTrainTicketPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender != null) {
            ctx.enqueueWork(() -> TrainService.buyTicket(sender, msg.stationTownId, msg.direction));
        }
        ctx.setPacketHandled(true);
    }
}
