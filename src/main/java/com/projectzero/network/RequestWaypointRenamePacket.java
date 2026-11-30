package com.projectzero.network;

import com.projectzero.waypoints.WaypointRules;
import com.projectzero.waypoints.WaypointSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Opens the rename flow only after the server verifies that the player owns this waypoint. */
public record RequestWaypointRenamePacket(ResourceLocation dimension, long pos) {
    public static void encode(RequestWaypointRenamePacket packet, FriendlyByteBuf buf) {
        buf.writeResourceLocation(packet.dimension());
        buf.writeLong(packet.pos());
    }

    public static RequestWaypointRenamePacket decode(FriendlyByteBuf buf) {
        return new RequestWaypointRenamePacket(buf.readResourceLocation(), buf.readLong());
    }

    public static void handle(RequestWaypointRenamePacket packet, CustomPayloadEvent.Context ctx) {
        if (!(ctx.getSender() instanceof ServerPlayer player)) return;
        var level = player.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, packet.dimension()));
        if (level == null || !WaypointRules.isOverworldLike(level)) return;
        BlockPos pos = BlockPos.of(packet.pos());
        WaypointSavedData.Waypoint waypoint = WaypointSavedData.get(level).get(pos);
        if (waypoint == null || !waypoint.owner().equals(player.getUUID())
                || !level.getBlockState(pos).is(com.projectzero.registry.ModBlocks.WAYPOINT_STONE.get())) return;
        ModNetwork.sendToPlayer(player, SyncWaypointsPacket.renameRequest(packet.dimension(), packet.pos(), waypoint.name()));
    }
}
