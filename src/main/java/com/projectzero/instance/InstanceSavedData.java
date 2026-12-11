package com.projectzero.instance;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Per-dimension persistent state for Project Zero instanced dimensions:
 * <ul>
 *     <li>Tracks blocks placed by players so survival players can break their own blocks
 *         without breaking dungeon terrain, walls, floors, or ruins.</li>
 *     <li>Stores registered {@link InstanceBounds} for every built instance slot/region so the
 *         break guard, teleport blocker, flight cap, safety net, and {@code /pz instance audit}
 *         all share one authoritative geometry record.</li>
 * </ul>
 */
public class InstanceSavedData extends SavedData {
    private static final String DATA_NAME = "projectzero_instance_protection";

    public record InstanceBounds(
            String id,
            int minX, int minY, int minZ,
            int maxX, int maxY, int maxZ,
            BlockPos safeSpawn,
            boolean circular,
            int centerX, int centerZ, int radius,
            int buildHeightCap
    ) {
        public boolean contains(double x, double y, double z, double margin) {
            if (y < minY - margin || y > maxY + margin) return false;
            if (circular) {
                double dx = x - (centerX + 0.5);
                double dz = z - (centerZ + 0.5);
                double limit = radius + margin;
                return dx * dx + dz * dz <= limit * limit;
            }
            return x >= minX - margin && x <= maxX + 1.0 + margin
                    && z >= minZ - margin && z <= maxZ + 1.0 + margin;
        }

        public boolean containsBlock(BlockPos pos) {
            return contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0.0);
        }

        public InstanceBounds expandedToInclude(int oMinX, int oMinY, int oMinZ, int oMaxX, int oMaxY, int oMaxZ) {
            return new InstanceBounds(
                    id,
                    Math.min(minX, oMinX), Math.min(minY, oMinY), Math.min(minZ, oMinZ),
                    Math.max(maxX, oMaxX), Math.max(maxY, oMaxY), Math.max(maxZ, oMaxZ),
                    safeSpawn, circular, centerX, centerZ, radius, buildHeightCap);
        }
    }

    private final Set<Long> playerPlaced = new HashSet<>();
    private final Map<String, InstanceBounds> instances = new HashMap<>();

    public static InstanceSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(InstanceSavedData::new, InstanceSavedData::load, null),
                DATA_NAME);
    }

    public boolean isPlayerPlaced(BlockPos pos) {
        return playerPlaced.contains(pos.asLong());
    }

    public void markPlayerPlaced(BlockPos pos) {
        if (playerPlaced.add(pos.asLong())) {
            setDirty();
        }
    }

    public void unmarkPlayerPlaced(BlockPos pos) {
        if (playerPlaced.remove(pos.asLong())) {
            setDirty();
        }
    }

    public void putBounds(InstanceBounds bounds) {
        instances.put(bounds.id(), bounds);
        setDirty();
    }

    public void expandBounds(String id, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        InstanceBounds existing = instances.get(id);
        if (existing != null) {
            instances.put(id, existing.expandedToInclude(minX, minY, minZ, maxX, maxY, maxZ));
            setDirty();
        }
    }

    public @Nullable InstanceBounds getBounds(String id) {
        return instances.get(id);
    }

    public Collection<InstanceBounds> allBounds() {
        return instances.values();
    }

    public @Nullable InstanceBounds findContaining(double x, double y, double z, double margin) {
        for (InstanceBounds b : instances.values()) {
            if (b.contains(x, y, z, margin)) return b;
        }
        return null;
    }

    public @Nullable InstanceBounds findNearest(double x, double z, double maxHorizDist) {
        InstanceBounds best = null;
        double bestDistSq = maxHorizDist * maxHorizDist;
        for (InstanceBounds b : instances.values()) {
            double cx = b.circular() ? b.centerX() + 0.5 : (b.minX() + b.maxX()) * 0.5;
            double cz = b.circular() ? b.centerZ() + 0.5 : (b.minZ() + b.maxZ()) * 0.5;
            double d2 = (x - cx) * (x - cx) + (z - cz) * (z - cz);
            if (d2 < bestDistSq) {
                bestDistSq = d2;
                best = b;
            }
        }
        return best;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (!playerPlaced.isEmpty()) {
            long[] arr = new long[playerPlaced.size()];
            int i = 0;
            for (Long l : playerPlaced) arr[i++] = l;
            tag.put("PlayerPlaced", new LongArrayTag(arr));
        }
        ListTag list = new ListTag();
        for (InstanceBounds b : instances.values()) {
            CompoundTag bt = new CompoundTag();
            bt.putString("Id", b.id());
            bt.putInt("MinX", b.minX());
            bt.putInt("MinY", b.minY());
            bt.putInt("MinZ", b.minZ());
            bt.putInt("MaxX", b.maxX());
            bt.putInt("MaxY", b.maxY());
            bt.putInt("MaxZ", b.maxZ());
            bt.putLong("SafeSpawn", b.safeSpawn().asLong());
            bt.putBoolean("Circular", b.circular());
            bt.putInt("CenterX", b.centerX());
            bt.putInt("CenterZ", b.centerZ());
            bt.putInt("Radius", b.radius());
            bt.putInt("BuildHeightCap", b.buildHeightCap());
            list.add(bt);
        }
        tag.put("Instances", list);
        return tag;
    }

    public static InstanceSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        InstanceSavedData data = new InstanceSavedData();
        for (long l : tag.getLongArray("PlayerPlaced")) {
            data.playerPlaced.add(l);
        }
        ListTag list = tag.getList("Instances", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag bt = list.getCompound(i);
            String id = bt.getString("Id");
            if (id.isEmpty()) continue;
            InstanceBounds b = new InstanceBounds(
                    id,
                    bt.getInt("MinX"), bt.getInt("MinY"), bt.getInt("MinZ"),
                    bt.getInt("MaxX"), bt.getInt("MaxY"), bt.getInt("MaxZ"),
                    BlockPos.of(bt.getLong("SafeSpawn")),
                    bt.getBoolean("Circular"),
                    bt.getInt("CenterX"), bt.getInt("CenterZ"), bt.getInt("Radius"),
                    bt.contains("BuildHeightCap") ? bt.getInt("BuildHeightCap") : Integer.MAX_VALUE
            );
            data.instances.put(id, b);
        }
        return data;
    }
}
