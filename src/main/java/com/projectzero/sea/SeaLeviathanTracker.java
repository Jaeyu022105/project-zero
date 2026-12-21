package com.projectzero.sea;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/**
 * Tracks per-region (64-chunk grid) leviathan occupancy and 3-day respawn cooldowns
 * (DESIGN-DOCUMENT.md §33b).
 */
public final class SeaLeviathanTracker extends SavedData {
    private static final String DATA_NAME = "projectzero_sea_leviathans";

    private record RegionKey(String kind, int rx, int rz) {
        String key() { return kind + ":" + rx + ":" + rz; }
    }

    private final Map<String, Long> cooldownUntil = new HashMap<>();

    public static SeaLeviathanTracker get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new Factory<>(SeaLeviathanTracker::new, SeaLeviathanTracker::load, null),
                DATA_NAME);
    }

    private static RegionKey keyFor(String kind, int blockX, int blockZ) {
        int chunkX = blockX >> 4;
        int chunkZ = blockZ >> 4;
        return new RegionKey(kind, Math.floorDiv(chunkX, SeaRules.LEVIATHAN_REGION_CHUNKS),
                Math.floorDiv(chunkZ, SeaRules.LEVIATHAN_REGION_CHUNKS));
    }

    public boolean canSpawnInRegion(ServerLevel level, String kind, int blockX, int blockZ) {
        String k = keyFor(kind, blockX, blockZ).key();
        Long until = cooldownUntil.get(k);
        return until == null || level.getGameTime() >= until;
    }

    public void markKilled(ServerLevel level, String kind, int blockX, int blockZ) {
        String k = keyFor(kind, blockX, blockZ).key();
        cooldownUntil.put(k, level.getGameTime() + SeaRules.LEVIATHAN_RESPAWN_TICKS);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (Map.Entry<String, Long> e : cooldownUntil.entrySet()) {
            CompoundTag row = new CompoundTag();
            row.putString("k", e.getKey());
            row.putLong("t", e.getValue());
            list.add(row);
        }
        tag.put("cooldowns", list);
        return tag;
    }

    private static SeaLeviathanTracker load(CompoundTag tag, HolderLookup.Provider provider) {
        SeaLeviathanTracker tracker = new SeaLeviathanTracker();
        ListTag list = tag.getList("cooldowns", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag row = list.getCompound(i);
            tracker.cooldownUntil.put(row.getString("k"), row.getLong("t"));
        }
        return tracker;
    }
}
