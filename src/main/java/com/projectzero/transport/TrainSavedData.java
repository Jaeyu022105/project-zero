package com.projectzero.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Per-dimension persistent cache of train stations, their exact lot geometry, and their lazily resolved
 * up-tier / down-tier rail destinations (DESIGN-DOCUMENT.md §16f).
 *
 * <p>Destinations are resolved lazily (never during worldgen, never every tick) and saved here so
 * subsequent ticket-window opens and departures are instant.
 */
public final class TrainSavedData extends SavedData {
    private static final String DATA_NAME = "projectzero_trains";

    public record TrainLink(
            String destTownId,
            String destTownName,
            int destTier,
            BlockPos destTownCenter,
            TrainStationLayout.LotGeom destLot,
            int distanceBlocks
    ) {
        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("TownId", destTownId);
            t.putString("TownName", destTownName);
            t.putInt("Tier", destTier);
            t.putLong("Center", destTownCenter.asLong());
            saveGeom(t, destLot);
            t.putInt("Dist", distanceBlocks);
            return t;
        }

        public static @Nullable TrainLink load(CompoundTag t) {
            if (!t.contains("TownName") || !t.contains("LotCX")) return null;
            return new TrainLink(
                    t.getString("TownId"),
                    t.getString("TownName"),
                    Math.max(1, t.getInt("Tier")),
                    BlockPos.of(t.getLong("Center")),
                    loadGeom(t),
                    Math.max(0, t.getInt("Dist"))
            );
        }
    }

    public record StationRecord(
            String townId,
            String townName,
            int tier,
            BlockPos townCenter,
            boolean hasStation,
            @Nullable TrainStationLayout.LotGeom lot,
            boolean linksResolved,
            @Nullable TrainLink upLink,
            @Nullable TrainLink downLink
    ) {
        public StationRecord withLinks(@Nullable TrainLink up, @Nullable TrainLink down) {
            return new StationRecord(townId, townName, tier, townCenter, hasStation, lot, true, up, down);
        }

        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("TownId", townId);
            t.putString("TownName", townName);
            t.putInt("Tier", tier);
            t.putLong("Center", townCenter.asLong());
            t.putBoolean("HasStation", hasStation);
            if (lot != null) saveGeom(t, lot);
            t.putBoolean("LinksResolved", linksResolved);
            if (upLink != null) t.put("UpLink", upLink.save());
            if (downLink != null) t.put("DownLink", downLink.save());
            return t;
        }

        public static StationRecord load(CompoundTag t) {
            boolean hasStation = t.getBoolean("HasStation");
            TrainStationLayout.LotGeom lot = hasStation && t.contains("LotCX") ? loadGeom(t) : null;
            return new StationRecord(
                    t.getString("TownId"),
                    t.getString("TownName"),
                    Math.max(1, t.getInt("Tier")),
                    BlockPos.of(t.getLong("Center")),
                    hasStation && lot != null,
                    lot,
                    t.getBoolean("LinksResolved"),
                    t.contains("UpLink") ? TrainLink.load(t.getCompound("UpLink")) : null,
                    t.contains("DownLink") ? TrainLink.load(t.getCompound("DownLink")) : null
            );
        }
    }

    private final Map<String, StationRecord> stations = new LinkedHashMap<>();

    public static TrainSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(TrainSavedData::new, TrainSavedData::load, null), DATA_NAME);
    }

    public Collection<StationRecord> allStations() {
        return List.copyOf(stations.values());
    }

    public @Nullable StationRecord byTownId(String townId) {
        return stations.get(townId);
    }

    public void removeStation(String townId) {
        if (stations.remove(townId) != null) setDirty();
    }

    public void putStation(StationRecord record) {
        stations.put(record.townId(), record);
        setDirty();
    }

    public @Nullable StationRecord nearestStation(BlockPos pos, double maxDistanceBlocks) {
        StationRecord best = null;
        double bestSq = maxDistanceBlocks > 0 ? maxDistanceBlocks * maxDistanceBlocks : Double.MAX_VALUE;
        for (StationRecord s : stations.values()) {
            BlockPos ref = s.lot() != null
                    ? new BlockPos(s.lot().centerX(), s.lot().floorY(), s.lot().centerZ())
                    : s.townCenter();
            double dSq = ref.distSqr(pos);
            if (dSq <= bestSq) {
                bestSq = dSq;
                best = s;
            }
        }
        return best;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (StationRecord s : stations.values()) {
            list.add(s.save());
        }
        tag.put("Stations", list);
        return tag;
    }

    public static TrainSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        TrainSavedData data = new TrainSavedData();
        ListTag list = tag.getList("Stations", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            StationRecord rec = StationRecord.load(list.getCompound(i));
            if (!rec.townId().isEmpty()) {
                data.stations.put(rec.townId(), rec);
            }
        }
        return data;
    }

    private static void saveGeom(CompoundTag t, TrainStationLayout.LotGeom g) {
        t.putInt("LotCX", g.centerX());
        t.putInt("LotFY", g.floorY());
        t.putInt("LotCZ", g.centerZ());
        t.putInt("LotW", g.width());
        t.putInt("LotD", g.depth());
        t.putInt("LotFace", g.facing().get2DDataValue());
        t.putBoolean("FullStation", g.fullStation());
    }

    private static TrainStationLayout.LotGeom loadGeom(CompoundTag t) {
        return new TrainStationLayout.LotGeom(
                t.getInt("LotCX"),
                t.getInt("LotFY"),
                t.getInt("LotCZ"),
                Math.max(1, t.getInt("LotW")),
                Math.max(1, t.getInt("LotD")),
                Direction.from2DDataValue(t.getInt("LotFace")),
                t.getBoolean("FullStation")
        );
    }
}
