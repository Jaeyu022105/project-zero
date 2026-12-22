package com.projectzero.transport;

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

/** One continent's airports and where their plane flies to (DESIGN-DOCUMENT §36d). Saved per continent. */
public final class AirportSavedData extends SavedData {
    private static final String DATA_NAME = "projectzero_airports";

    /** The airport at the other end: its continent's number, its city and its lot. */
    public record Route(int continent, String townId, String townName, TrainStationLayout.LotGeom lot) {
        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putInt("Continent", continent);
            t.putString("TownId", townId);
            t.putString("TownName", townName);
            t.put("Lot", saveLot(lot));
            return t;
        }

        static Route load(CompoundTag t) {
            return new Route(t.getInt("Continent"), t.getString("TownId"), t.getString("TownName"), loadLot(t.getCompound("Lot")));
        }
    }

    public record Airport(String townId, String townName, TrainStationLayout.LotGeom lot, @Nullable Route route) {
        public Airport withRoute(@Nullable Route r) {
            return new Airport(townId, townName, lot, r);
        }

        boolean sameField(TrainStationLayout.LotGeom g) {
            return lot.centerX() == g.centerX() && lot.centerZ() == g.centerZ();
        }
    }

    private final Map<String, Airport> airports = new LinkedHashMap<>();

    public static AirportSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(AirportSavedData::new, AirportSavedData::load, null), DATA_NAME);
    }

    public Collection<Airport> all() {
        return List.copyOf(airports.values());
    }

    public @Nullable Airport byTown(String townId) {
        return airports.get(townId);
    }

    public @Nullable Airport at(TrainStationLayout.LotGeom lot) {
        for (Airport a : airports.values()) if (a.sameField(lot)) return a;
        return null;
    }

    /** Stores an airport. A record of the same field under another id (made by an arrival) gives way and hands on its route. */
    public void put(Airport airport) {
        Airport old = at(airport.lot());
        if (old != null) {
            airports.remove(old.townId());
            if (airport.route() == null) airport = airport.withRoute(old.route());
        }
        airports.put(airport.townId(), airport);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Airport a : airports.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("TownId", a.townId());
            t.putString("TownName", a.townName());
            t.put("Lot", saveLot(a.lot()));
            if (a.route() != null) t.put("Route", a.route().save());
            list.add(t);
        }
        tag.put("Airports", list);
        return tag;
    }

    public static AirportSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        AirportSavedData data = new AirportSavedData();
        ListTag list = tag.getList("Airports", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            String id = t.getString("TownId");
            if (id.isEmpty()) continue;
            data.airports.put(id, new Airport(id, t.getString("TownName"), loadLot(t.getCompound("Lot")),
                    t.contains("Route") ? Route.load(t.getCompound("Route")) : null));
        }
        return data;
    }

    static CompoundTag saveLot(TrainStationLayout.LotGeom g) {
        CompoundTag t = new CompoundTag();
        t.putInt("X", g.centerX());
        t.putInt("Y", g.floorY());
        t.putInt("Z", g.centerZ());
        t.putInt("W", g.width());
        t.putInt("D", g.depth());
        t.putInt("Facing", g.facing().get2DDataValue());
        return t;
    }

    static TrainStationLayout.LotGeom loadLot(CompoundTag t) {
        return new TrainStationLayout.LotGeom(t.getInt("X"), t.getInt("Y"), t.getInt("Z"), t.getInt("W"), t.getInt("D"),
                Direction.from2DDataValue(t.getInt("Facing")), false);
    }
}
