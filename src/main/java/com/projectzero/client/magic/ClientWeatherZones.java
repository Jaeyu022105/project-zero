package com.projectzero.client.magic;

import com.projectzero.network.WeatherZonePacket;

import java.util.ArrayList;
import java.util.List;

/** Conjured weather zones in this client's dimension (§7b). No client-only imports: the packet handler touches it. */
public final class ClientWeatherZones {
    private ClientWeatherZones() {}

    public static final class Zone {
        public final WeatherZonePacket.View v;
        public int ticksLeft;

        Zone(WeatherZonePacket.View v) {
            this.v = v;
            this.ticksLeft = v.ticksLeft();
        }
    }

    private static final List<Zone> ZONES = new ArrayList<>();

    public static void set(List<WeatherZonePacket.View> views) {
        ZONES.clear();
        for (WeatherZonePacket.View v : views) ZONES.add(new Zone(v));
    }

    public static List<Zone> zones() {
        return ZONES;
    }

    /** The zone that rules this spot (highest caster level wins), or null. */
    public static Zone at(double x, double z) {
        Zone best = null;
        for (Zone zone : ZONES) {
            double dx = x - zone.v.x(), dz = z - zone.v.z();
            if (dx * dx + dz * dz > zone.v.radius() * zone.v.radius()) continue;
            if (best == null || zone.v.ownerLevel() > best.v.ownerLevel()) best = zone;
        }
        return best;
    }

    public static void tick() {
        ZONES.removeIf(z -> --z.ticksLeft <= 0);
    }

    public static void clear() {
        ZONES.clear();
    }
}
