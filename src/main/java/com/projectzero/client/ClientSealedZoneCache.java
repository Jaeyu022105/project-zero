package com.projectzero.client;

import com.projectzero.network.SealedZoneSyncPacket;

import java.util.List;

/** Server-safe client cache of active Sealed Zones in the player's current dimension. */
public final class ClientSealedZoneCache {
    private ClientSealedZoneCache() {}

    private static volatile List<SealedZoneSyncPacket.ZoneView> zones = List.of();

    public static List<SealedZoneSyncPacket.ZoneView> zones() {
        return zones;
    }

    public static void set(List<SealedZoneSyncPacket.ZoneView> list) {
        zones = List.copyOf(list);
    }

    public static void clear() {
        zones = List.of();
    }
}
