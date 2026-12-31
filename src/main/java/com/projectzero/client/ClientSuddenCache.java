package com.projectzero.client;

import com.projectzero.network.SyncSuddenPacket;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;

/** The hunter's own Sudden Quest as last told by the server, and when its panel came, changed and ended. */
public final class ClientSuddenCache {
    private ClientSuddenCache() {}

    static final long STAYS = 3200;
    private static @Nullable SyncSuddenPacket now;
    static long since, counted, heard;

    public static void set(SyncSuddenPacket next) {
        long t = Util.getMillis();
        if (now == null || now.state() != SyncSuddenPacket.RUNNING || now.kind() != next.kind()) since = t;
        if (now != null && next.have() > now.have()) counted = t;
        heard = t;
        now = next;
    }

    /** Null once the panel has said its last word. */
    public static @Nullable SyncSuddenPacket get() {
        if (now != null && Util.getMillis() - heard > (now.state() == SyncSuddenPacket.RUNNING ? (now.left() + 5) * 1000L : STAYS)) now = null;
        return now;
    }

    public static void clear() { now = null; }
}
