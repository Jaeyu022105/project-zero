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
public record WyvernControlPacket(boolean flapHeld, boolean brakeHeld, float lookYaw, float lookPitch, float roll,
                                  int surface) {
    /** No surface held. Otherwise a ridden climber's surface normal, packed by packNormal. */
    public static final int NO_SURFACE = -1;

    public static int packNormal(double x, double y, double z) {
        return (q(x) << 16) | (q(y) << 8) | q(z);
    }

    private static int q(double v) {
        return (int) Math.round(Math.max(-1.0, Math.min(1.0, v)) * 127.0) + 127;
    }

    /** The normal from {@link #packNormal}, or null for NO_SURFACE. */
    public static net.minecraft.world.phys.Vec3 unpackNormal(int code) {
        if (code < 0) return null;
        return new net.minecraft.world.phys.Vec3((((code >> 16) & 0xFF) - 127) / 127.0,
                (((code >> 8) & 0xFF) - 127) / 127.0, ((code & 0xFF) - 127) / 127.0);
    }

    public WyvernControlPacket(boolean flapHeld, boolean brakeHeld, float lookYaw, float lookPitch, float roll) {
        this(flapHeld, brakeHeld, lookYaw, lookPitch, roll, NO_SURFACE);
    }

    public static void encode(WyvernControlPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.flapHeld);
        buf.writeBoolean(msg.brakeHeld);
        buf.writeFloat(msg.lookYaw);
        buf.writeFloat(msg.lookPitch);
        buf.writeFloat(msg.roll);
        buf.writeInt(msg.surface);
    }

    public static WyvernControlPacket decode(FriendlyByteBuf buf) {
        return new WyvernControlPacket(buf.readBoolean(), buf.readBoolean(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readInt());
    }

    public static void handle(WyvernControlPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender == null) return;
        if (sender.getVehicle() instanceof YoungWyvernEntity wyvern && wyvern.getControllingPassenger() == sender) {
            wyvern.applyRiderControls(msg.flapHeld, msg.brakeHeld, msg.lookYaw, msg.lookPitch, msg.roll);
        } else if (sender.getVehicle() instanceof com.projectzero.mobs.drake.AbstractWyrmEntity wyrm
                && wyrm.getControllingPassenger() == sender) {
            wyrm.applyRiderControls(msg.flapHeld, msg.brakeHeld, msg.lookYaw, msg.lookPitch, msg.roll);
            wyrm.applyRiderSurface(msg.surface);
        }
        ctx.setPacketHandled(true);
    }
}
