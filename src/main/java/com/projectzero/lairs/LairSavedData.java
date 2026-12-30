package com.projectzero.lairs;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Per-world {@link SavedData} tracking which players have earned each biome lord's or
 * mythical beast's first-kill trophy (DESIGN-DOCUMENT.md §22d).
 */
public final class LairSavedData extends SavedData {
    private static final String NAME = "projectzero_lairs";
    private final Map<String, Set<UUID>> firstKills = new HashMap<>();

    public static LairSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new Factory<>(LairSavedData::new, LairSavedData::load, null), NAME);
    }

    /** Records a first kill for {@code playerId} on {@code lordId}. Returns true if this was their first kill. */
    public boolean markFirstKill(String lordId, UUID playerId) {
        boolean added = firstKills.computeIfAbsent(lordId, k -> new HashSet<>()).add(playerId);
        if (added) setDirty();
        return added;
    }

    public boolean hasFirstKill(String lordId, UUID playerId) {
        Set<UUID> set = firstKills.get(lordId);
        return set != null && set.contains(playerId);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag fk = new CompoundTag();
        for (Map.Entry<String, Set<UUID>> entry : firstKills.entrySet()) {
            ListTag list = new ListTag();
            for (UUID id : entry.getValue()) {
                list.add(StringTag.valueOf(id.toString()));
            }
            fk.put(entry.getKey(), list);
        }
        tag.put("FirstKills", fk);
        return tag;
    }

    private static LairSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        LairSavedData data = new LairSavedData();
        CompoundTag fk = tag.getCompound("FirstKills");
        for (String key : fk.getAllKeys()) {
            ListTag list = fk.getList(key, Tag.TAG_STRING);
            Set<UUID> set = new HashSet<>();
            for (int i = 0; i < list.size(); i++) {
                try {
                    set.add(UUID.fromString(list.getString(i)));
                } catch (IllegalArgumentException ignored) {}
            }
            data.firstKills.put(key, set);
        }
        return data;
    }
}
