package com.projectzero.map;

import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncExplorationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.List;

/** Server-side entry point for charting, discovery, synchronization and map statistics. */
public final class MapExplorationService {
    private MapExplorationService() {}

    public static List<Long> reveal(ServerPlayer player, int radius, boolean charted) {
        ServerLevel level = player.serverLevel();
        int cx = player.chunkPosition().x;
        int cz = player.chunkPosition().z;
        ExplorationSavedData data = ExplorationSavedData.get(level);
        List<Long> changed = new ArrayList<>();
        for (int z = cz - radius; z <= cz + radius; z++) {
            for (int x = cx - radius; x <= cx + radius; x++) {
                if (data.mark(player.getUUID(), x, z, charted)) {
                    changed.add(ChunkPos.asLong(x, z));
                }
            }
        }
        if (!changed.isEmpty()) send(player, charted, false, false, changed);
        return changed;
    }

    public static void discoverPlayerArea(ServerPlayer player) {
        int radius = MapRules.discoveryRadius(player.serverLevel(), !player.serverLevel().canSeeSky(player.blockPosition()));
        reveal(player, radius, false);
    }

    public static void syncFull(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        ExplorationSavedData data = ExplorationSavedData.get(level);
        List<Long> discovered = data.chunks(player.getUUID(), false);
        List<Long> charted = data.chunks(player.getUUID(), true);
        send(player, false, true, false, discovered);
        send(player, true, false, false, charted);
    }

    public static void reset(ServerPlayer player) {
        ExplorationSavedData.get(player.serverLevel()).reset(player.getUUID());
        ModNetwork.sendToPlayer(player, new SyncExplorationPacket(player.serverLevel().dimension().location(), false, true, true, List.of()));
    }

    public static long discoveredCount(ServerPlayer player) {
        return ExplorationSavedData.get(player.serverLevel()).count(player.getUUID(), false);
    }

    public static long chartedCount(ServerPlayer player) {
        return ExplorationSavedData.get(player.serverLevel()).count(player.getUUID(), true);
    }

    private static void send(ServerPlayer player, boolean charted, boolean reset, boolean clearTerrain, List<Long> chunks) {
        for (int offset = 0; offset < chunks.size(); offset += MapRules.SYNC_CHUNKS_PER_PACKET) {
            int end = Math.min(chunks.size(), offset + MapRules.SYNC_CHUNKS_PER_PACKET);
            ModNetwork.sendToPlayer(player, new SyncExplorationPacket(player.serverLevel().dimension().location(), charted,
                    reset && offset == 0, clearTerrain && offset == 0, chunks.subList(offset, end)));
        }
        if (chunks.isEmpty() && reset) {
            ModNetwork.sendToPlayer(player, new SyncExplorationPacket(player.serverLevel().dimension().location(), charted, true, clearTerrain, List.of()));
        }
    }

}
