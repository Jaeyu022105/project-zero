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
        /** Whether the plane comes down at the small strip by a hamlet. */
        public boolean strip() {
            return Airstrip.isStrip(townId);
        }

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

    /** An airport and the flights it knows: at most one to the capital and one to the airstrip of each neighbouring continent. */
    public record Airport(String townId, String townName, TrainStationLayout.LotGeom lot, List<Route> routes) {
        /** A small strip by a hamlet, whose plane only flies home. */
        public boolean strip() {
            return Airstrip.isStrip(townId);
        }

        /** The flight to this continent's capital or its airstrip, or null while it has not been worked out. */
        public @Nullable Route to(int continent, boolean strip) {
            for (Route r : routes) if (r.continent() == continent && r.strip() == strip) return r;
            return null;
        }

        /** With this flight added; one that is known already stays as it is. */
        public Airport with(@Nullable Route r) {
            if (r == null || to(r.continent(), r.strip()) != null) return this;
            List<Route> l = new java.util.ArrayList<>(routes);
            l.add(r);
            return new Airport(townId, townName, lot, List.copyOf(l));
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

    /** Stores an airport. A record of the same field under another id (made by an arrival) gives way and hands on its flights. */
    public void put(Airport airport) {
        Airport old = at(airport.lot());
        if (old != null) {
            airports.remove(old.townId());
            for (Route r : old.routes()) airport = airport.with(r);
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
            ListTag routes = new ListTag();
            for (Route r : a.routes()) routes.add(r.save());
            t.put("Routes", routes);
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
            Airport a = new Airport(id, t.getString("TownName"), loadLot(t.getCompound("Lot")), List.of());
            if (t.contains("Route")) a = a.with(Route.load(t.getCompound("Route"))); // worlds from before the third continent
            ListTag routes = t.getList("Routes", Tag.TAG_COMPOUND);
            for (int k = 0; k < routes.size(); k++) a = a.with(Route.load(routes.getCompound(k)));
            data.airports.put(id, a);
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
