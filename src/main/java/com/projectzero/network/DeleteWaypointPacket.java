package com.projectzero.network;

import com.projectzero.waypoints.WaypointService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Owner-authorized request to remove a waypoint marker from the world. */
public record DeleteWaypointPacket(ResourceLocation dimension, long pos) {
    public static void encode(DeleteWaypointPacket packet, FriendlyByteBuf buf) {
        buf.writeResourceLocation(packet.dimension());
        buf.writeLong(packet.pos());
    }

    public static DeleteWaypointPacket decode(FriendlyByteBuf buf) {
        return new DeleteWaypointPacket(buf.readResourceLocation(), buf.readLong());
    }

    public static void handle(DeleteWaypointPacket packet, CustomPayloadEvent.Context ctx) {
        if (ctx.getSender() instanceof ServerPlayer player) WaypointService.delete(player, packet.dimension(), packet.pos());
    }
}
