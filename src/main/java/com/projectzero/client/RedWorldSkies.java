package com.projectzero.client;

import com.projectzero.gates.red.RedWorldRegistry;

import java.util.HashMap;
import java.util.Map;

/**
 * The sky over each red gate world (§9), by world id; {@link RedGateSkyEffects} draws it. Colours are 0xRRGGBB for
 * midday and midnight and are blended by the gate's own clock.
 *
 * @param topDay      the sky overhead
 * @param edgeDay     the sky at the horizon
 * @param fogDay      what far things fade into
 * @param bodies      whether there are a sun, a moon and stars
 * @param clouds      whether the usual clouds drift past
 * @param fogNear     where the fog starts, or 0 to leave the view distance alone
 * @param fogFar      where the fog closes, or 0 to leave the view distance alone
 * @param floorLight  the least light the open air gives, 0 to 1, for worlds with a roof over them
 * @param nightDark   how much of the light is left at midnight
 */
public record RedWorldSkies(int topDay, int topNight, int edgeDay, int edgeNight, int fogDay, int fogNight, boolean bodies, boolean clouds,
                            float fogNear, float fogFar, float floorLight, float nightDark) {
    private static final Map<String, RedWorldSkies> BY_WORLD = new HashMap<>();
    /** The Drowned Colonnade: turquoise lagoon days, navy nights. */
    private static final RedWorldSkies COLONNADE = new RedWorldSkies(0x5BAAD7, 0x050A17, 0x8FD9E6, 0x0A1221, 0x75C7DB, 0x0A1221,
            true, true, 0F, 0F, 0F, 0.15F);

    static {
        BY_WORLD.put(RedWorldRegistry.DROWNED_COLONNADE, COLONNADE);
        // The Underside: no sun, only the grey between two cities.
        BY_WORLD.put("underside", new RedWorldSkies(0x5C6066, 0x3C4046, 0x868A8E, 0x54585E, 0x7E8286, 0x4C5056, false, false, 14F, 138F, 0.44F, 0.72F));
        // The Quiet After: a sky that has been left in the sun too long.
        BY_WORLD.put("quiet_after", new RedWorldSkies(0xA8C4DC, 0x2A3048, 0xF0DEDA, 0x4A4860, 0xE8DEDC, 0x3C3E56, true, true, 40F, 230F, 0F, 0.3F));
    }

    public static RedWorldSkies current() {
        return BY_WORLD.getOrDefault(ClientRedGateCache.worldId(), COLONNADE);
    }

    static float r(int c) { return (c >> 16 & 255) / 255F; }
    static float g(int c) { return (c >> 8 & 255) / 255F; }
    static float b(int c) { return (c & 255) / 255F; }

    /** Night to day. */
    static int mix(float day, int nightColour, int dayColour) {
        int out = 0;
        for (int s = 16; s >= 0; s -= 8) {
            int n = nightColour >> s & 255, d = dayColour >> s & 255;
            out |= Math.max(0, Math.min(255, Math.round(n + (d - n) * day))) << s;
        }
        return out;
    }
}
