package com.projectzero.client;

import com.projectzero.sect.SectRank;

/** Client-side cache for the local player's Hanging Mist Sect rank and standing (no client imports). */
public final class ClientSectCache {
    private ClientSectCache() {}

    private static SectRank rank = SectRank.OUTSIDER;
    private static int standing = 0;
    private static boolean coldShouldered = false;

    public static void update(int rankOrdinal, int newStanding, boolean cold) {
        rank = SectRank.byOrdinal(rankOrdinal);
        standing = Math.max(0, newStanding);
        coldShouldered = cold;
    }

    public static SectRank rank() {
        return rank;
    }

    public static int standing() {
        return standing;
    }

    public static boolean coldShouldered() {
        return coldShouldered;
    }

    public static void clear() {
        rank = SectRank.OUTSIDER;
        standing = 0;
        coldShouldered = false;
    }
}
