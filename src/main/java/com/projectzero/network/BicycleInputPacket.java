package com.projectzero.network;

import com.projectzero.city.BicycleEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client-to-server throttle and steering input while riding a {@link BicycleEntity} (§34h). */
public record BicycleInputPacket(float throttle, float steer) {
    public static void encode(BicycleInputPacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.throttle);
        buf.writeFloat(msg.steer);
    }

    public static BicycleInputPacket decode(FriendlyByteBuf buf) {
        return new BicycleInputPacket(buf.readFloat(), buf.readFloat());
    }

    public static void handle(BicycleInputPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null && player.getVehicle() instanceof BicycleEntity bike) {
            bike.setRiderInput(Mth.clamp(msg.throttle, -1.0F, 1.0F), Mth.clamp(msg.steer, -1.0F, 1.0F));
        }
        ctx.setPacketHandled(true);
    }
}
