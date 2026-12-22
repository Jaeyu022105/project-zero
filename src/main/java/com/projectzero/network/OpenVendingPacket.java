package com.projectzero.network;

import com.projectzero.city.VendingOffer;
import com.projectzero.client.VendingClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/** Server-to-client snapshot for a vending machine menu. */
public record OpenVendingPacket(BlockPos pos, List<VendingOffer> offers) {
    public static OpenVendingPacket of(BlockPos pos, List<VendingOffer> offers) { return new OpenVendingPacket(pos, offers); }
    public static void encode(OpenVendingPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.offers.size());
        for (VendingOffer o : msg.offers) {
            buf.writeResourceLocation(o.itemId()); buf.writeVarInt(o.count()); buf.writeVarLong(o.price()); buf.writeVarInt(o.stock());
        }
    }
    public static OpenVendingPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos(); int n = Math.min(6, Math.max(0, buf.readVarInt()));
        List<VendingOffer> offers = new ArrayList<>(n);
        for (int i = 0; i < n; i++) offers.add(new VendingOffer(buf.readResourceLocation(), buf.readVarInt(), buf.readVarLong(), buf.readVarInt()));
        return new OpenVendingPacket(pos, List.copyOf(offers));
    }
    public static void handle(OpenVendingPacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> VendingClientHooks.open(msg.pos, msg.offers));
        ctx.setPacketHandled(true);
    }
}
