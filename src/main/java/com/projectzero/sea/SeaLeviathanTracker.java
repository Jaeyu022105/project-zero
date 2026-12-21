package com.projectzero.sea;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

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
    /** Region key -> the leviathan living there and the last game time it was seen ticking (Claude 2026-12-21). */
    private final Map<String, UUID> occupant = new HashMap<>();
    private final Map<String, Long> occupantSeen = new HashMap<>();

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

    /**
     * False while the region is on its after-kill cooldown, or while another leviathan of this kind lives there.
     * A living one counts even when its chunk is unloaded (the old loaded-entities check missed those, so every
     * visit could add one more). A claim not refreshed for {@link SeaRules#LEVIATHAN_CLAIM_STALE_TICKS} is dropped.
     */
    public boolean canSpawnInRegion(ServerLevel level, String kind, int blockX, int blockZ) {
        String k = keyFor(kind, blockX, blockZ).key();
        Long until = cooldownUntil.get(k);
        if (until != null && level.getGameTime() < until) return false;
        Long seen = occupantSeen.get(k);
        return seen == null || level.getGameTime() - seen > SeaRules.LEVIATHAN_CLAIM_STALE_TICKS;
    }

    /** Claims (or refreshes the claim on) the region for this leviathan. False if another one already holds it. */
    public boolean claim(ServerLevel level, String kind, int blockX, int blockZ, UUID id) {
        String k = keyFor(kind, blockX, blockZ).key();
        UUID held = occupant.get(k);
        Long seen = occupantSeen.get(k);
        boolean stale = seen == null || level.getGameTime() - seen > SeaRules.LEVIATHAN_CLAIM_STALE_TICKS;
        if (held != null && !held.equals(id) && !stale) return false;
        occupant.put(k, id);
        occupantSeen.put(k, level.getGameTime());
        setDirty();
        return true;
    }

    public void markKilled(ServerLevel level, String kind, int blockX, int blockZ) {
        String k = keyFor(kind, blockX, blockZ).key();
        cooldownUntil.put(k, level.getGameTime() + SeaRules.LEVIATHAN_RESPAWN_TICKS);
        occupant.remove(k);
        occupantSeen.remove(k);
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
        ListTag claims = new ListTag();
        for (Map.Entry<String, UUID> e : occupant.entrySet()) {
            CompoundTag row = new CompoundTag();
            row.putString("k", e.getKey());
            row.putUUID("id", e.getValue());
            row.putLong("seen", occupantSeen.getOrDefault(e.getKey(), 0L));
            claims.add(row);
        }
        tag.put("claims", claims);
        return tag;
    }

    private static SeaLeviathanTracker load(CompoundTag tag, HolderLookup.Provider provider) {
        SeaLeviathanTracker tracker = new SeaLeviathanTracker();
        ListTag list = tag.getList("cooldowns", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag row = list.getCompound(i);
            tracker.cooldownUntil.put(row.getString("k"), row.getLong("t"));
        }
        ListTag claims = tag.getList("claims", Tag.TAG_COMPOUND);
        for (int i = 0; i < claims.size(); i++) {
            CompoundTag row = claims.getCompound(i);
            tracker.occupant.put(row.getString("k"), row.getUUID("id"));
            tracker.occupantSeen.put(row.getString("k"), row.getLong("seen"));
        }
        return tracker;
    }
}
