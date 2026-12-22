package com.projectzero.gates;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory per-player session travel tracker for natural gate spawning (DESIGN-DOCUMENT.md §23b),
 * plus a lightweight set of loaded gate anchors so unlinked worldgen ancient gates also count
 * toward the 256-block cap and 96-block spacing checks.
 */
public final class GateTravelTracker {
    private GateTravelTracker() {}

    private static final class PlayerState {
        final LongSet visitedChunks = new LongOpenHashSet();
        long lastChunk = Long.MIN_VALUE;
        int newChunksThisMinute = 0;
    }

    private static final Map<UUID, PlayerState> PLAYERS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Set<BlockPos>> LOADED_ANCHORS = new ConcurrentHashMap<>();

    /** Records the player's current overworld chunk; counts newly entered chunks for this session. */
    public static void recordPlayerPosition(ServerPlayer player) {
        if (!com.projectzero.worldgen.continent.Continent.isContinent(player.serverLevel())) return;
        ChunkPos cp = player.chunkPosition();
        long chunkKey = ChunkPos.asLong(cp.x, cp.z);

        PlayerState state = PLAYERS.computeIfAbsent(player.getUUID(), id -> new PlayerState());
        if (state.lastChunk == chunkKey) return;

        boolean firstSample = (state.lastChunk == Long.MIN_VALUE);
        state.lastChunk = chunkKey;
        if (state.visitedChunks.add(chunkKey) && !firstSample) {
            state.newChunksThisMinute++;
        }
    }

    /** Returns new chunks entered this minute without resetting (used by {@code /pz gate rates}). */
    public static int peekNewChunksThisMinute(UUID playerId) {
        PlayerState state = PLAYERS.get(playerId);
        return state == null ? 0 : state.newChunksThisMinute;
    }

    /** Returns and resets new chunks entered this minute when the 60s roll runs. */
    public static int consumeNewChunksThisMinute(UUID playerId) {
        PlayerState state = PLAYERS.get(playerId);
        if (state == null) return 0;
        int count = state.newChunksThisMinute;
        state.newChunksThisMinute = 0;
        return count;
    }

    public static void onPlayerLogout(UUID playerId) {
        PLAYERS.remove(playerId);
    }

    public static void clearAll() {
        PLAYERS.clear();
        LOADED_ANCHORS.clear();
    }

    /** Tracks a loaded overworld gate anchor (including unlinked worldgen ancient gates). */
    public static void trackLoadedAnchor(ServerLevel level, BlockPos anchor) {
        LOADED_ANCHORS.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet())
                .add(anchor.immutable());
    }

    public static void untrackLoadedAnchor(Level level, BlockPos anchor) {
        Set<BlockPos> set = LOADED_ANCHORS.get(level.dimension());
        if (set != null) set.remove(anchor);
    }

    public static Set<BlockPos> loadedAnchors(ServerLevel level) {
        return LOADED_ANCHORS.getOrDefault(level.dimension(), Set.of());
    }
}
