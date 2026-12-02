package com.projectzero.client.map;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Client-side discovery view, independent of Minecraft client classes for safe packet access. */
public final class ClientExploration {
    private ClientExploration() {}
    private static final Map<ResourceLocation, Set<Long>> DISCOVERED = new HashMap<>();
    private static final Map<ResourceLocation, Set<Long>> CHARTED = new HashMap<>();

    public static void receive(ResourceLocation dimension, boolean charted, boolean reset, java.util.List<Long> chunks) {
        if (reset) {
            DISCOVERED.remove(dimension);
            CHARTED.remove(dimension);
        }
        Set<Long> destination = (charted ? CHARTED : DISCOVERED).computeIfAbsent(dimension, key -> new HashSet<>());
        destination.addAll(chunks);
        if (!charted) {
            Set<Long> chartedChunks = CHARTED.get(dimension);
            if (chartedChunks != null) chartedChunks.removeAll(chunks);
        }
    }

    public static boolean discovered(ResourceLocation dimension, int blockX, int blockZ) {
        Set<Long> chunks = DISCOVERED.get(dimension);
        return chunks != null && chunks.contains(ChunkPos.asLong(blockX >> 4, blockZ >> 4));
    }

    public static boolean charted(ResourceLocation dimension, int blockX, int blockZ) {
        Set<Long> chunks = CHARTED.get(dimension);
        return chunks != null && chunks.contains(ChunkPos.asLong(blockX >> 4, blockZ >> 4));
    }

    public static Set<Long> discoveredChunks(ResourceLocation dimension) {
        return Set.copyOf(DISCOVERED.getOrDefault(dimension, Set.of()));
    }

    public static Set<Long> chartedChunks(ResourceLocation dimension) {
        return Set.copyOf(CHARTED.getOrDefault(dimension, Set.of()));
    }

    public static void clear() {
        DISCOVERED.clear();
        CHARTED.clear();
    }
}
