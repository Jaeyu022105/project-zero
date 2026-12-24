package com.projectzero.client;

import com.projectzero.network.SyncRitePacket;
import net.minecraft.Util;

/** The player's own Daily Rite as last told by the server, and since when the panel should be up. */
public final class ClientRiteCache {
    private ClientRiteCache() {}

    private static final long SHOWN_MS = 8000;
    private static SyncRitePacket now = SyncRitePacket.NONE;
    private static long showUntil;

    public static SyncRitePacket get() { return now; }

    public static void set(SyncRitePacket next) {
        SyncRitePacket was = now;
        now = next;
        // walking counts every second, so it only brings the panel up at every tenth of the way
        if (next.active() && (!was.active() || was.fights() != next.fights() || was.fought() != next.fought() || was.gathered() != next.gathered()
                || was.done() != next.done() || was.reckoning() != next.reckoning()
                || was.walked() * 10 / Math.max(1, was.steps()) != next.walked() * 10 / Math.max(1, next.steps()))) showUntil = Util.getMillis() + SHOWN_MS;
    }

    /** Milliseconds the panel still stays up; negative once it is gone. */
    public static long remaining() { return showUntil - Util.getMillis(); }

    public static void clear() {
        now = SyncRitePacket.NONE;
        showUntil = 0;
    }
}
