package com.projectzero.client;

import com.projectzero.network.SensedMobsPacket;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The creatures the player's Sense reaches, for the minimap and the world map. Keeps the last two places of each, so
 * they glide between updates. No client classes in here, the packet loads on a server too.
 */
public final class ClientSense {
    private ClientSense() {}

    /** Time between two lists from the server. */
    private static final long STEP_MILLIS = 500L;

    private static List<SensedMobsPacket.Sensed> mobs = List.of();
    private static Map<Integer, SensedMobsPacket.Sensed> before = Map.of();
    private static long at;

    public static void set(List<SensedMobsPacket.Sensed> list) {
        Map<Integer, SensedMobsPacket.Sensed> last = new HashMap<>();
        for (SensedMobsPacket.Sensed s : mobs) last.put(s.id(), s);
        before = last;
        mobs = List.copyOf(list);
        at = System.currentTimeMillis();
    }

    public static void clear() {
        mobs = List.of();
        before = Map.of();
    }

    public static List<SensedMobsPacket.Sensed> mobs() {
        return mobs;
    }

    /** Where to draw {@code s} now: {x, y, z}. */
    public static double[] place(SensedMobsPacket.Sensed s) {
        SensedMobsPacket.Sensed was = before.get(s.id());
        if (was == null) return new double[]{s.x(), s.y(), s.z()};
        double t = Math.min(1.0, (System.currentTimeMillis() - at) / (double) STEP_MILLIS);
        return new double[]{was.x() + (s.x() - was.x()) * t, was.y() + (s.y() - was.y()) * t, was.z() + (s.z() - was.z()) * t};
    }
}
