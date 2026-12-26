package com.projectzero.transport;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The airship docks and harbours of a level's towns and where their ships go (DESIGN-DOCUMENT §36f, §36m). */
public final class AirshipSavedData extends SavedData {
    private static final String DATA_NAME = "projectzero_airships";

    /** A city's dock, known from its plan before the city itself is built. */
    public record Stop(String townId, String townName, int tier, TrainStationLayout.LotGeom lot, int[] way) {
        Stop(String townId, String townName, int tier, TrainStationLayout.LotGeom lot) {
            this(townId, townName, tier, lot, new int[0]);
        }

        /** The same town at the end of a course (§36m); airships fly straight and have none. */
        Stop by(int[] way) {
            return new Stop(townId, townName, tier, lot, way);
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("TownId", townId);
            t.putString("TownName", townName);
            t.putInt("Tier", tier);
            t.put("Lot", AirportSavedData.saveLot(lot));
            if (way.length > 0) t.putIntArray("Way", way);
            return t;
        }

        static Stop load(CompoundTag t) {
            return new Stop(t.getString("TownId"), t.getString("TownName"), t.getInt("Tier"), AirportSavedData.loadLot(t.getCompound("Lot")),
                    t.getIntArray("Way"));
        }

        boolean sameDock(TrainStationLayout.LotGeom g) {
            return lot.centerX() == g.centerX() && lot.centerZ() == g.centerZ();
        }
    }

    /** A dock somebody has come near; {@code routes} is null until its flights are worked out. */
    public record Dock(Stop stop, @Nullable List<Stop> routes) {}

    private final Map<String, Dock> docks = new LinkedHashMap<>();

    public static AirshipSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(AirshipSavedData::new, AirshipSavedData::load, null), DATA_NAME);
    }

    public Collection<Dock> all() {
        return List.copyOf(docks.values());
    }

    public @Nullable Dock at(TrainStationLayout.LotGeom lot) {
        for (Dock d : docks.values()) if (d.stop().sameDock(lot)) return d;
        return null;
    }

    /** Stores a dock. One known from an arrival under another id gives way and hands on its flights. */
    public void put(Dock dock) {
        Dock old = at(dock.stop().lot());
        if (old != null) {
            docks.remove(old.stop().townId());
            if (dock.routes() == null) dock = new Dock(dock.stop(), old.routes());
        }
        docks.put(dock.stop().townId(), dock);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Dock d : docks.values()) {
            CompoundTag t = d.stop().save();
            if (d.routes() != null) {
                ListTag routes = new ListTag();
                for (Stop r : d.routes()) routes.add(r.save());
                t.put("Routes", routes);
            }
            list.add(t);
        }
        tag.put("Docks", list);
        return tag;
    }

    public static AirshipSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        AirshipSavedData data = new AirshipSavedData();
        ListTag list = tag.getList("Docks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            Stop stop = Stop.load(t);
            if (stop.townId().isEmpty()) continue;
            List<Stop> routes = null;
            if (t.contains("Routes")) {
                routes = new ArrayList<>();
                ListTag r = t.getList("Routes", Tag.TAG_COMPOUND);
                for (int k = 0; k < r.size(); k++) routes.add(Stop.load(r.getCompound(k)));
            }
            data.docks.put(stop.townId(), new Dock(stop, routes));
        }
        return data;
    }
}
