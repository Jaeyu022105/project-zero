package com.projectzero.client;

import com.projectzero.network.SyncStandingPacket;
import com.projectzero.standing.StandingBand;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Client-side cache of the player's faction standings (no client-only imports so packets stay safe). */
public final class ClientStandingCache {
    private ClientStandingCache() {}

    private static volatile List<SyncStandingPacket.Entry> ALL = List.of();
    private static volatile Map<String, SyncStandingPacket.Entry> BY_ID = Map.of();

    public static void set(List<SyncStandingPacket.Entry> entries) {
        List<SyncStandingPacket.Entry> copy = List.copyOf(entries);
        Map<String, SyncStandingPacket.Entry> map = new LinkedHashMap<>();
        for (SyncStandingPacket.Entry e : copy) {
            map.put(e.factionId(), e);
        }
        ALL = copy;
        BY_ID = Map.copyOf(map);
    }

    public static void clear() {
        ALL = List.of();
        BY_ID = Map.of();
    }

    public static List<SyncStandingPacket.Entry> all() {
        return ALL;
    }

    /** Returns only factions the player has met (displayed on the Status window's STANDING page). */
    public static List<SyncStandingPacket.Entry> metFactions() {
        List<SyncStandingPacket.Entry> out = new ArrayList<>();
        for (SyncStandingPacket.Entry e : ALL) {
            if (e.met()) out.add(e);
        }
        return out;
    }

    public static int standing(String factionId) {
        SyncStandingPacket.Entry e = BY_ID.get(factionId);
        return e == null ? 0 : e.standing();
    }

    public static StandingBand band(String factionId) {
        return StandingBand.forValue(standing(factionId));
    }
}
