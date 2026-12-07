package com.projectzero.network;

import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client-to-server riding control input for a mounted {@link YoungWyvernEntity}:
 * jump (flap/takeoff), sneak (brake/flare), and rider look angles for server-side validation and stamina.
 */
public record WyvernControlPacket(boolean flapHeld, boolean brakeHeld, float lookYaw, float lookPitch) {
    public static void encode(WyvernControlPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.flapHeld);
        buf.writeBoolean(msg.brakeHeld);
        buf.writeFloat(msg.lookYaw);
        buf.writeFloat(msg.lookPitch);
    }

    public static WyvernControlPacket decode(FriendlyByteBuf buf) {
        return new WyvernControlPacket(buf.readBoolean(), buf.readBoolean(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(WyvernControlPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender == null) return;
        if (sender.getVehicle() instanceof YoungWyvernEntity wyvern && wyvern.getControllingPassenger() == sender) {
            wyvern.applyRiderControls(msg.flapHeld, msg.brakeHeld, msg.lookYaw, msg.lookPitch);
        }
        ctx.setPacketHandled(true);
    }
}
