package com.projectzero.transport;

import net.minecraft.world.phys.Vec3;

/**
 * The centre line of an overland rail line as a smooth path a train can run along (DESIGN-DOCUMENT §16f, the ride
 * through real land). Cell {@code i} is the rail centre cell of the line; positions are cell centres, heights the
 * rail level on the slopes the track climbs by. Distances are measured
 * along the path, so the diagonal cells of a curve count for what they are.
 */
public final class LinePath {
    final double[] x, z, y, cum;
    /**
     * The cells as given, for sending the path to clients (who build the same smooth path from them): x and z of the
     * centre in {@link #FINE}ths of a block (a track that bends over to a platform lies between whole blocks), and
     * the rail's height.
     */
    final int[] fineX, fineZ, railY;

    /** Steps to a block in {@link #fineX} and {@link #fineZ}. */
    public static final int FINE = 16;

    public LinePath(int[] fineX, int[] fineZ, int[] railY) {
        int n = fineX.length;
        this.fineX = fineX;
        this.fineZ = fineZ;
        this.railY = railY;
        x = new double[n];
        z = new double[n];
        y = new double[n];
        cum = new double[n];
        for (int i = 0; i < n; i++) {
            x[i] = fineX[i] / (double) FINE;
            z[i] = fineZ[i] / (double) FINE;
        }
        // the same slopes the track is laid with, their corners rounded a little
        double[] e = com.projectzero.transport.track.TrackShape.edges(railY);
        for (int i = 0; i < n; i++) y[i] = (e[Math.max(0, i - 1)] + e[i] + e[i + 1] + e[Math.min(n, i + 2)]) / 4;
        for (int i = 1; i < n; i++) cum[i] = cum[i - 1] + Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
    }

    /** The centre of a whole block, in {@link #FINE}ths. */
    public static int fine(int block) {
        return block * FINE + FINE / 2;
    }

    /** Distance along the path of cell {@code i}. */
    public double distOf(int i) {
        return cum[Math.max(0, Math.min(cum.length - 1, i))];
    }

    /** This path's first {@code keep} cells, going on along others. */
    public LinePath withTail(int keep, int[] tailX, int[] tailZ, int[] tailY) {
        int n = keep + tailX.length;
        int[] nx = java.util.Arrays.copyOf(fineX, n), nz = java.util.Arrays.copyOf(fineZ, n), ny = java.util.Arrays.copyOf(railY, n);
        System.arraycopy(tailX, 0, nx, keep, tailX.length);
        System.arraycopy(tailZ, 0, nz, keep, tailZ.length);
        System.arraycopy(tailY, 0, ny, keep, tailY.length);
        return new LinePath(nx, nz, ny);
    }

    public int size() {
        return x.length;
    }

    public double length() {
        return cum.length == 0 ? 0 : cum[cum.length - 1];
    }

    /** Index i with cum[i] <= s < cum[i + 1] (clamped). */
    private int seg(double s) {
        int lo = 0, hi = cum.length - 2;
        if (hi < 0) return 0;
        if (s <= 0) return 0;
        if (s >= cum[hi + 1]) return hi;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (cum[mid] <= s) lo = mid;
            else hi = mid - 1;
        }
        return lo;
    }

    /** The rail centre at distance s: x, rail y (the rail block's level), z. */
    public Vec3 at(double s) {
        int i = seg(s);
        if (cum.length < 2) return new Vec3(x[0], y[0], z[0]);
        double len = cum[i + 1] - cum[i];
        double t = len <= 0 ? 0 : Math.max(0, Math.min(1, (s - cum[i]) / len));
        return new Vec3(x[i] + (x[i + 1] - x[i]) * t, y[i] + (y[i + 1] - y[i]) * t, z[i] + (z[i + 1] - z[i]) * t);
    }

    /** The rail centre round distance s, over a few blocks: rides evenly over the corners between the cells. */
    public Vec3 smooth(double s) {
        double x = 0, y = 0, z = 0;
        for (int i = -4; i <= 4; i++) {
            Vec3 p = at(s + i * 0.5);
            double w = (5 - Math.abs(i)) / 25.0;
            x += p.x * w;
            y += p.y * w;
            z += p.z * w;
        }
        return new Vec3(x, y, z);
    }

    /** Unit forward direction (x, z) at distance s, taken over a few blocks so the curve's stair cells read smooth. */
    public double[] tangent(double s) {
        Vec3 a = at(s - 2.0), b = at(s + 2.0);
        double dx = b.x - a.x, dz = b.z - a.z;
        double l = Math.hypot(dx, dz);
        if (l < 1e-6) return new double[]{1, 0};
        return new double[]{dx / l, dz / l};
    }
}
