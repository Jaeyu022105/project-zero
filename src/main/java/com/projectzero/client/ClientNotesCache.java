package com.projectzero.client;

import com.projectzero.network.SyncNotesPacket;

import java.util.List;

/** Client-side cache for the player's unlocked Hunter's Notes entries (no client imports). */
public final class ClientNotesCache {
    private ClientNotesCache() {}

    private static List<SyncNotesPacket.Entry> entries = List.of();

    public static void update(List<SyncNotesPacket.Entry> next) {
        entries = List.copyOf(next);
    }

    public static List<SyncNotesPacket.Entry> entries() {
        return entries;
    }

    public static void clear() {
        entries = List.of();
    }
}
