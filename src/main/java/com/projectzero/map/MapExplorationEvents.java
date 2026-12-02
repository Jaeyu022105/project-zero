package com.projectzero.map;

import com.projectzero.ProjectZero;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Discovers only the area around a player after they enter a new chunk. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MapExplorationEvents {
    private MapExplorationEvents() {}
    private record Position(net.minecraft.resources.ResourceLocation dimension, int x, int z, long scannedAt) {}
    private static final Map<UUID, Position> LAST = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        Position last = LAST.get(player.getUUID());
        int x = player.chunkPosition().x, z = player.chunkPosition().z;
        long now = level.getGameTime();
        boolean moved = last == null || !last.dimension().equals(level.dimension().location()) || last.x() != x || last.z() != z;
        if (!moved || last != null && now - last.scannedAt() < 20L) return;
        LAST.put(player.getUUID(), new Position(level.dimension().location(), x, z, now));
        MapExplorationService.discoverPlayerArea(player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncAndDiscover(player);
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) syncAndDiscover(player);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer player) syncAndDiscover(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) { LAST.clear(); }

    private static void syncAndDiscover(ServerPlayer player) {
        MapExplorationService.syncFull(player);
        Position position = new Position(player.serverLevel().dimension().location(),
                player.chunkPosition().x, player.chunkPosition().z, player.serverLevel().getGameTime());
        LAST.put(player.getUUID(), position);
        MapExplorationService.discoverPlayerArea(player);
    }
}
