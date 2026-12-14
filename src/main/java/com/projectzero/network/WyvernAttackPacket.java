package com.projectzero.network;

import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client-to-server rider attack request for a mounted {@link YoungWyvernEntity}.
 * Reuses the enemy attack framework on the server so hitboxes, cooldowns, and model poses stay authoritative.
 */
public record WyvernAttackPacket(byte kind) {
    /** Left-click: bite in front, or tail whip when an enemy is behind with none in front. */
    public static final byte PRIMARY = 0;
    /** Fireball key (default R): wyvern fireball on its cooldown along rider's aim. */
    public static final byte FIREBALL = 1;

    public static void encode(WyvernAttackPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.kind);
    }

    public static WyvernAttackPacket decode(FriendlyByteBuf buf) {
        return new WyvernAttackPacket(buf.readByte());
    }

    public static void handle(WyvernAttackPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender == null) return;
        if (sender.getVehicle() instanceof YoungWyvernEntity wyvern && wyvern.getControllingPassenger() == sender) {
            wyvern.triggerRiderAttack(sender, msg.kind);
        } else if (sender.getVehicle() instanceof com.projectzero.mobs.drake.AbstractWyrmEntity wyrm
                && wyrm.getControllingPassenger() == sender) {
            wyrm.triggerRiderAttack(sender, msg.kind);
        }
        ctx.setPacketHandled(true);
    }
}
