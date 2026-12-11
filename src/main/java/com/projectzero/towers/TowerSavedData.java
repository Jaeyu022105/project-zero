package com.projectzero.towers;

import com.projectzero.ProjectZero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Persists floor tower instances, server-wide cleared floors, per-player floor clears
 * (for Act III's {@code TOWER_FLOOR} objective and retroactive completion), and pending
 * worldgen / story Thornkeep placements (DESIGN-DOCUMENT.md §21c).
 */
public final class TowerSavedData extends SavedData {
    private static final String NAME = ProjectZero.MOD_ID + "_towers";

    /** One physical built tower in a dimension. */
    public static final class TowerInstance {
        public final String instanceId;
        public final String towerId;
        public final ResourceLocation dimension;
        public final BlockPos origin;
        public final long seed;
        public int highestClearedFloor;

        public TowerInstance(String instanceId, String towerId, ResourceLocation dimension,
                             BlockPos origin, long seed, int highestClearedFloor) {
            this.instanceId = instanceId;
            this.towerId = towerId;
            this.dimension = dimension;
            this.origin = origin.immutable();
            this.seed = seed;
            this.highestClearedFloor = Math.max(0, highestClearedFloor);
        }

        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("InstanceId", instanceId);
            t.putString("TowerId", towerId);
            t.putString("Dim", dimension.toString());
            t.putLong("Origin", origin.asLong());
            t.putLong("Seed", seed);
            t.putInt("HighestCleared", highestClearedFloor);
            return t;
        }

        public static TowerInstance load(CompoundTag t) {
            return new TowerInstance(
                    t.getString("InstanceId"),
                    t.getString("TowerId"),
                    ResourceLocation.parse(t.getString("Dim")),
                    BlockPos.of(t.getLong("Origin")),
                    t.getLong("Seed"),
                    t.getInt("HighestCleared"));
        }
    }

    /** A guaranteed story Thornkeep spot reserved north of the spawn town, built as soon as a player approaches. */
    public record PendingTower(String towerId, ResourceLocation dimension, BlockPos origin, long seed) {}

    private final Map<String, TowerInstance> instances = new LinkedHashMap<>();
    /** Server-wide highest cleared floor per tower id (shared across instances of that tower). */
    private final Map<String, Integer> serverCleared = new HashMap<>();
    /** Per-player bitmask of cleared floors: playerUUID -> (towerId -> bitmask where bit (floor-1) is set). */
    private final Map<UUID, Map<String, Integer>> playerCleared = new HashMap<>();
    private final List<PendingTower> pending = new ArrayList<>();
    private boolean storyThornkeepPlanned = false;

    public static TowerSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(TowerSavedData::new, TowerSavedData::load, null), NAME);
    }

    public Collection<TowerInstance> instances() {
        return List.copyOf(instances.values());
    }

    public @Nullable TowerInstance byInstanceId(String id) {
        return instances.get(id);
    }

    public List<TowerInstance> instancesOf(String towerId) {
        List<TowerInstance> out = new ArrayList<>();
        for (TowerInstance inst : instances.values()) {
            if (inst.towerId.equals(towerId)) out.add(inst);
        }
        return out;
    }

    public @Nullable TowerInstance findNearest(ResourceLocation dimension, BlockPos pos, @Nullable String towerIdFilter) {
        TowerInstance best = null;
        double bestDist = Double.MAX_VALUE;
        for (TowerInstance inst : instances.values()) {
            if (!inst.dimension.equals(dimension)) continue;
            if (towerIdFilter != null && !towerIdFilter.equals(inst.towerId)) continue;
            double d = inst.origin.distSqr(pos);
            if (d < bestDist) {
                bestDist = d;
                best = inst;
            }
        }
        return best;
    }

    public boolean hasInstanceNear(ResourceLocation dimension, BlockPos pos, int minDistance) {
        double minSq = (double) minDistance * minDistance;
        for (TowerInstance inst : instances.values()) {
            if (inst.dimension.equals(dimension) && inst.origin.distSqr(pos) <= minSq) {
                return true;
            }
        }
        return false;
    }

    public TowerInstance registerInstance(String towerId, ResourceLocation dimension, BlockPos origin, long seed) {
        // Deduplicate if worldgen calls twice near the same origin.
        for (TowerInstance existing : instances.values()) {
            if (existing.dimension.equals(dimension) && existing.origin.distSqr(origin) <= 16.0 * 16.0) {
                return existing;
            }
        }
        int cleared = serverCleared.getOrDefault(towerId, 0);
        String id = towerId + "_" + origin.getX() + "_" + origin.getZ();
        TowerInstance inst = new TowerInstance(id, towerId, dimension, origin, seed, cleared);
        instances.put(id, inst);
        setDirty();
        return inst;
    }

    public int serverClearedFloor(String towerId) {
        return serverCleared.getOrDefault(towerId, 0);
    }

    /** Marks floor {@code floor} cleared server-wide. Returns true if this was the first time on the server. */
    public boolean markServerFloorCleared(String towerId, int floor) {
        int prev = serverCleared.getOrDefault(towerId, 0);
        boolean firstTime = floor > prev;
        if (firstTime) {
            serverCleared.put(towerId, floor);
            for (TowerInstance inst : instances.values()) {
                if (inst.towerId.equals(towerId) && inst.highestClearedFloor < floor) {
                    inst.highestClearedFloor = floor;
                }
            }
            setDirty();
        }
        return firstTime;
    }

    /** Records that {@code playerId} personally participated in clearing {@code floor} of {@code towerId}. Returns true if first time for that player. */
    public boolean markPlayerFloorCleared(UUID playerId, String towerId, int floor) {
        if (floor < 1 || floor > 30) return false;
        Map<String, Integer> map = playerCleared.computeIfAbsent(playerId, k -> new HashMap<>());
        int mask = map.getOrDefault(towerId, 0);
        int bit = 1 << (floor - 1);
        if ((mask & bit) != 0) return false;
        map.put(towerId, mask | bit);
        setDirty();
        return true;
    }

    public boolean hasPlayerClearedFloor(UUID playerId, String towerId, int floor) {
        if (floor < 1 || floor > 30) return false;
        Map<String, Integer> map = playerCleared.get(playerId);
        if (map == null) return false;
        return (map.getOrDefault(towerId, 0) & (1 << (floor - 1))) != 0;
    }

    public int highestPlayerClearedFloor(UUID playerId, String towerId) {
        Map<String, Integer> map = playerCleared.get(playerId);
        if (map == null) return 0;
        int mask = map.getOrDefault(towerId, 0);
        int highest = 0;
        for (int f = 1; f <= 30; f++) {
            if ((mask & (1 << (f - 1))) != 0) highest = f;
        }
        return highest;
    }

    /** Resets server-wide progress for {@code towerId} (used by {@code /pz tower reset}). */
    public void resetTowerProgress(String towerId) {
        serverCleared.remove(towerId);
        for (TowerInstance inst : instances.values()) {
            if (inst.towerId.equals(towerId)) {
                inst.highestClearedFloor = 0;
            }
        }
        setDirty();
    }

    // ---- Pending story Thornkeep ----

    public boolean storyThornkeepPlanned() {
        return storyThornkeepPlanned;
    }

    public void setStoryThornkeepPlanned(boolean planned) {
        this.storyThornkeepPlanned = planned;
        setDirty();
    }

    public List<PendingTower> pendingTowers() {
        return List.copyOf(pending);
    }

    public void addPending(PendingTower p) {
        pending.add(p);
        setDirty();
    }

    public void removePending(PendingTower p) {
        if (pending.remove(p)) {
            setDirty();
        }
    }

    public @Nullable BlockPos findNearestBuiltOrPending(ResourceLocation dimension, BlockPos from, String towerId) {
        TowerInstance built = findNearest(dimension, from, towerId);
        BlockPos best = built != null ? built.origin : null;
        double bestSq = best != null ? best.distSqr(from) : Double.MAX_VALUE;
        for (PendingTower p : pending) {
            if (!p.dimension().equals(dimension) || !p.towerId().equals(towerId)) continue;
            double d = p.origin().distSqr(from);
            if (d < bestSq) {
                bestSq = d;
                best = p.origin();
            }
        }
        return best;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag instList = new ListTag();
        for (TowerInstance inst : instances.values()) {
            instList.add(inst.save());
        }
        tag.put("Instances", instList);

        CompoundTag serverTag = new CompoundTag();
        for (Map.Entry<String, Integer> e : serverCleared.entrySet()) {
            serverTag.putInt(e.getKey(), e.getValue());
        }
        tag.put("ServerCleared", serverTag);

        CompoundTag playersTag = new CompoundTag();
        for (Map.Entry<UUID, Map<String, Integer>> pe : playerCleared.entrySet()) {
            CompoundTag pt = new CompoundTag();
            for (Map.Entry<String, Integer> te : pe.getValue().entrySet()) {
                pt.putInt(te.getKey(), te.getValue());
            }
            playersTag.put(pe.getKey().toString(), pt);
        }
        tag.put("PlayerCleared", playersTag);

        ListTag pendList = new ListTag();
        for (PendingTower p : pending) {
            CompoundTag pt = new CompoundTag();
            pt.putString("TowerId", p.towerId());
            pt.putString("Dim", p.dimension().toString());
            pt.putLong("Origin", p.origin().asLong());
            pt.putLong("Seed", p.seed());
            pendList.add(pt);
        }
        tag.put("Pending", pendList);
        tag.putBoolean("StoryThornkeepPlanned", storyThornkeepPlanned);
        return tag;
    }

    public static TowerSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        TowerSavedData data = new TowerSavedData();
        ListTag instList = tag.getList("Instances", Tag.TAG_COMPOUND);
        for (int i = 0; i < instList.size(); i++) {
            TowerInstance inst = TowerInstance.load(instList.getCompound(i));
            data.instances.put(inst.instanceId, inst);
        }

        CompoundTag serverTag = tag.getCompound("ServerCleared");
        for (String key : serverTag.getAllKeys()) {
            data.serverCleared.put(key, serverTag.getInt(key));
        }

        CompoundTag playersTag = tag.getCompound("PlayerCleared");
        for (String uuidStr : playersTag.getAllKeys()) {
            try {
                UUID uuid = UUID.fromString(uuidStr);
                CompoundTag pt = playersTag.getCompound(uuidStr);
                Map<String, Integer> map = new HashMap<>();
                for (String tid : pt.getAllKeys()) {
                    map.put(tid, pt.getInt(tid));
                }
                data.playerCleared.put(uuid, map);
            } catch (IllegalArgumentException ignored) {}
        }

        ListTag pendList = tag.getList("Pending", Tag.TAG_COMPOUND);
        for (int i = 0; i < pendList.size(); i++) {
            CompoundTag pt = pendList.getCompound(i);
            data.pending.add(new PendingTower(
                    pt.getString("TowerId"),
                    ResourceLocation.parse(pt.getString("Dim")),
                    BlockPos.of(pt.getLong("Origin")),
                    pt.getLong("Seed")));
        }
        data.storyThornkeepPlanned = tag.getBoolean("StoryThornkeepPlanned");
        return data;
    }
}
