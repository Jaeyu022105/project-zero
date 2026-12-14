package com.projectzero.network;

import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client-to-server riding control input for a mounted {@link YoungWyvernEntity}:
 * jump (flap/takeoff), sneak (brake/flare), rider look angles, and in free flight the wyvern's heading,
 * pitch and roll (so other players see loops and rolls, and rider fireballs fly out of the nose).
 */
public record WyvernControlPacket(boolean flapHeld, boolean brakeHeld, float lookYaw, float lookPitch, float roll) {
    public static void encode(WyvernControlPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.flapHeld);
        buf.writeBoolean(msg.brakeHeld);
        buf.writeFloat(msg.lookYaw);
        buf.writeFloat(msg.lookPitch);
        buf.writeFloat(msg.roll);
    }

    public static WyvernControlPacket decode(FriendlyByteBuf buf) {
        return new WyvernControlPacket(buf.readBoolean(), buf.readBoolean(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(WyvernControlPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender == null) return;
        if (sender.getVehicle() instanceof YoungWyvernEntity wyvern && wyvern.getControllingPassenger() == sender) {
            wyvern.applyRiderControls(msg.flapHeld, msg.brakeHeld, msg.lookYaw, msg.lookPitch, msg.roll);
        } else if (sender.getVehicle() instanceof com.projectzero.mobs.drake.AbstractWyrmEntity wyrm
                && wyrm.getControllingPassenger() == sender) {
            wyrm.applyRiderControls(msg.flapHeld, msg.brakeHeld, msg.lookYaw, msg.lookPitch, msg.roll);
        }
        ctx.setPacketHandled(true);
    }
}
