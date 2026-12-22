package com.projectzero.network;

import com.projectzero.city.VendingService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client request to buy one displayed stock row; the server re-derives the offer from the machine position. */
public record VendingBuyPacket(BlockPos pos, int index) {
    public static void encode(VendingBuyPacket msg, FriendlyByteBuf buf) { buf.writeBlockPos(msg.pos); buf.writeVarInt(msg.index); }
    public static VendingBuyPacket decode(FriendlyByteBuf buf) { return new VendingBuyPacket(buf.readBlockPos(), buf.readVarInt()); }
    public static void handle(VendingBuyPacket msg, CustomPayloadEvent.Context ctx) {
        if (ctx.getSender() instanceof ServerPlayer player) VendingService.buy(player, msg.pos, msg.index);
        ctx.setPacketHandled(true);
    }
}
