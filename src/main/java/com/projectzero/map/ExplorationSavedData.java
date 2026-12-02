package com.projectzero.map;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Per-dimension chunk discovery for every player, stored as 32×32 region bitsets. */
public final class ExplorationSavedData extends SavedData {
    private static final String DATA_NAME = "projectzero_exploration";
    private final Map<UUID, PlayerRegions> players = new HashMap<>();

    private static final class PlayerRegions {
        final Map<Long, long[]> discovered = new HashMap<>();
        final Map<Long, long[]> charted = new HashMap<>();
    }

    public static ExplorationSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(ExplorationSavedData::new, ExplorationSavedData::load, null), DATA_NAME);
    }

    public boolean mark(UUID player, int chunkX, int chunkZ, boolean chartedOnly) {
        PlayerRegions data = players.computeIfAbsent(player, id -> new PlayerRegions());
        long region = regionKey(chunkX >> 5, chunkZ >> 5);
        int bit = ((chunkZ & 31) << 5) | (chunkX & 31);
        int word = bit >>> 6;
        long mask = 1L << (bit & 63);
        Map<Long, long[]> destination = chartedOnly ? data.charted : data.discovered;
        long[] bits = destination.computeIfAbsent(region, key -> new long[16]);
        if ((bits[word] & mask) != 0L) return false;
        bits[word] |= mask;
        if (!chartedOnly) {
            long[] chartBits = data.charted.get(region);
            if (chartBits != null) chartBits[word] &= ~mask;
        }
        setDirty();
        return true;
    }

    public void reset(UUID player) {
        if (players.remove(player) != null) setDirty();
    }

    public long count(UUID player, boolean chartedOnly) {
        PlayerRegions data = players.get(player);
        if (data == null) return 0L;
        Map<Long, long[]> regions = chartedOnly ? data.charted : data.discovered;
        long count = 0L;
        for (long[] bits : regions.values()) for (long word : bits) count += Long.bitCount(word);
        return count;
    }

    public List<Long> chunks(UUID player, boolean chartedOnly) {
        PlayerRegions data = players.get(player);
        if (data == null) return List.of();
        List<Long> chunks = new ArrayList<>();
        Map<Long, long[]> regions = chartedOnly ? data.charted : data.discovered;
        for (Map.Entry<Long, long[]> region : regions.entrySet()) {
            int regionX = (int) (region.getKey() >> 32);
            int regionZ = (int) (long) region.getKey();
            long[] words = region.getValue();
            for (int wi = 0; wi < words.length; wi++) {
                long word = words[wi];
                while (word != 0L) {
                    int bit = Long.numberOfTrailingZeros(word);
                    int local = (wi << 6) | bit;
                    int cx = (regionX << 5) + (local & 31);
                    int cz = (regionZ << 5) + (local >>> 5);
                    chunks.add(net.minecraft.world.level.ChunkPos.asLong(cx, cz));
                    word &= word - 1;
                }
            }
        }
        return chunks;
    }

    private static long regionKey(int x, int z) { return ((long) x << 32) | (z & 0xffffffffL); }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, PlayerRegions> player : players.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", player.getKey());
            entry.put("Discovered", saveRegions(player.getValue().discovered));
            entry.put("Charted", saveRegions(player.getValue().charted));
            list.add(entry);
        }
        tag.put("Players", list);
        return tag;
    }

    private static ListTag saveRegions(Map<Long, long[]> regions) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, long[]> region : regions.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Key", region.getKey());
            entry.putLongArray("Bits", region.getValue());
            list.add(entry);
        }
        return list;
    }

    public static ExplorationSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ExplorationSavedData data = new ExplorationSavedData();
        ListTag players = tag.getList("Players", Tag.TAG_COMPOUND);
        for (int i = 0; i < players.size(); i++) {
            CompoundTag entry = players.getCompound(i);
            if (!entry.hasUUID("Id")) continue;
            PlayerRegions regions = new PlayerRegions();
            loadRegions(entry.getList("Discovered", Tag.TAG_COMPOUND), regions.discovered);
            loadRegions(entry.getList("Charted", Tag.TAG_COMPOUND), regions.charted);
            data.players.put(entry.getUUID("Id"), regions);
        }
        return data;
    }

    private static void loadRegions(ListTag list, Map<Long, long[]> target) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            long[] bits = entry.getLongArray("Bits");
            if (bits.length == 16) target.put(entry.getLong("Key"), bits);
        }
    }
}
