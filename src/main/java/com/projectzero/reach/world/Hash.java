package com.projectzero.reach.world;

/** Smooth noise that is the same in every world: the hidden realms are one place, not a new one for each seed. */
public final class Hash {
    private Hash() {}

    static long mix(long h) {
        h = (h ^ (h >>> 33)) * 0xff51afd7ed558ccdL;
        h = (h ^ (h >>> 33)) * 0xc4ceb9fe1a85ec53L;
        return h ^ (h >>> 33);
    }

    /** 0 to 1 for a place. */
    public static double of(int x, int y, int z, int salt) {
        return (mix(x * 341873128712L + y * 911382323L + z * 132897987541L + salt * 0x9E3779B97F4A7C15L) >>> 11) * 0x1.0p-53;
    }

    private static double ease(double t) { return t * t * (3 - 2 * t); }
    private static double lerp(double t, double a, double b) { return a + (b - a) * t; }

    /** -1 to 1. */
    public static double flat(double x, double z, int salt) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double u = ease(x - ix), w = ease(z - iz);
        return 2 * lerp(w, lerp(u, of(ix, 0, iz, salt), of(ix + 1, 0, iz, salt)), lerp(u, of(ix, 0, iz + 1, salt), of(ix + 1, 0, iz + 1, salt))) - 1;
    }

    /** -1 to 1. */
    public static double solid(double x, double y, double z, int salt) {
        int iy = (int) Math.floor(y);
        double v = ease(y - iy);
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double u = ease(x - ix), w = ease(z - iz), r = 0;
        for (int k = 0; k < 2; k++) {
            double layer = lerp(w, lerp(u, of(ix, iy + k, iz, salt), of(ix + 1, iy + k, iz, salt)), lerp(u, of(ix, iy + k, iz + 1, salt), of(ix + 1, iy + k, iz + 1, salt)));
            r += layer * (k == 0 ? 1 - v : v);
        }
        return 2 * r - 1;
    }

    /** Three octaves, about -1 to 1. */
    public static double hills(double x, double z, int salt) {
        return (flat(x, z, salt) + 0.5 * flat(x * 2.1, z * 2.1, salt + 1) + 0.25 * flat(x * 4.3, z * 4.3, salt + 2)) / 1.4;
    }
}
