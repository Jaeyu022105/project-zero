package com.projectzero.client;

import com.projectzero.network.AfterimagePacket;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server-safe client cache for active afterimages (zero client-only imports so packet registration
 * is safe on dedicated servers). Rendered by {@code client.fx.AfterimageRenderer}.
 */
public final class ClientAfterimageCache {
    private ClientAfterimageCache() {}

    public static final int MAX_ACTIVE = 16;

    public static final class Entry {
        public final int playerId;
        public final double x, y, z;
        public final float bodyYaw, headYaw, pitch;
        public final boolean crouching;
        public final int animId;
        public final float animProgress;
        public final int durationTicks;
        public final int tintRgb;
        public int age;

        Entry(AfterimagePacket p) {
            this.playerId = p.playerId();
            this.x = p.x();
            this.y = p.y();
            this.z = p.z();
            this.bodyYaw = p.bodyYaw();
            this.headYaw = p.headYaw();
            this.pitch = p.pitch();
            this.crouching = p.crouching();
            this.animId = p.animId();
            this.animProgress = p.animProgress();
            this.durationTicks = Math.max(1, p.durationTicks());
            this.tintRgb = p.tintRgb();
        }
    }

    private static final CopyOnWriteArrayList<Entry> ACTIVE = new CopyOnWriteArrayList<>();
    private static int totalReceived;

    public static void add(AfterimagePacket packet) {
        while (ACTIVE.size() >= MAX_ACTIVE) {
            ACTIVE.remove(0);
        }
        ACTIVE.add(new Entry(packet));
        totalReceived++;
    }

    public static List<Entry> entries() {
        return ACTIVE;
    }

    public static int totalReceived() {
        return totalReceived;
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static void resetCounters() {
        totalReceived = 0;
    }
}
