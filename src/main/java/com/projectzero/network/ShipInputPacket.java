package com.projectzero.network;

import com.projectzero.sea.ship.ShipEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client to server: how the ship the player steers lies in the water, for everyone else to see (§36l). */
public record ShipInputPacket(float sail, float rudder, float roll) {
    public static void encode(ShipInputPacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.sail);
        buf.writeFloat(msg.rudder);
        buf.writeFloat(msg.roll);
    }

    public static ShipInputPacket decode(FriendlyByteBuf buf) {
        return new ShipInputPacket(buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(ShipInputPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null && player.getVehicle() instanceof ShipEntity ship && ship.getControllingPassenger() == player
                && Float.isFinite(msg.sail) && Float.isFinite(msg.rudder) && Float.isFinite(msg.roll)) {
            ship.told(msg.sail, msg.rudder, msg.roll);
        }
        // the same three numbers climb the titan (§36u): ahead, left, leap
        if (player != null && player.getVehicle() instanceof com.projectzero.giants.titan.TitanEntity titan
                && Float.isFinite(msg.sail) && Float.isFinite(msg.rudder)) {
            if (msg.roll < -0.5F) titan.blow(player);
            else titan.told(player, msg.sail, msg.rudder, msg.roll > 0.5F);
        }
        ctx.setPacketHandled(true);
    }
}
