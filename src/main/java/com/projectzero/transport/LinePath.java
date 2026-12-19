package com.projectzero.transport;

import net.minecraft.world.phys.Vec3;

/**
 * The centre line of an overland rail line as a smooth path a train can run along (DESIGN-DOCUMENT §16f, the ride
 * through real land). Cell {@code i} is the rail centre cell of the line; positions are cell centres, heights the
 * rail level smoothed over the 1-in-12 grade steps so the train glides instead of stepping. Distances are measured
 * along the path, so the diagonal cells of a curve count for what they are.
 */
public final class LinePath {
    final double[] x, z, y, cum;
    /** The cells as given, for sending the path to clients (who build the same smooth path from them). */
    final int[] cellX, cellZ, cellY;

    public LinePath(int[] cx, int[] cz, int[] railY) {
        int n = cx.length;
        cellX = cx;
        cellZ = cz;
        cellY = railY;
        x = new double[n];
        z = new double[n];
        y = new double[n];
        cum = new double[n];
        for (int i = 0; i < n; i++) {
            x[i] = cx[i] + 0.5;
            z[i] = cz[i] + 0.5;
        }
        // a short moving average turns the one-block grade steps into a slope
        int w = 6;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - w), b = Math.min(n - 1, i + w);
            double s = 0;
            for (int k = a; k <= b; k++) s += railY[k];
            y[i] = s / (b - a + 1);
        }
        for (int i = 1; i < n; i++) cum[i] = cum[i - 1] + Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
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

    /** Unit forward direction (x, z) at distance s, taken over a few blocks so the curve's stair cells read smooth. */
    public double[] tangent(double s) {
        Vec3 a = at(s - 2.0), b = at(s + 2.0);
        double dx = b.x - a.x, dz = b.z - a.z;
        double l = Math.hypot(dx, dz);
        if (l < 1e-6) return new double[]{1, 0};
        return new double[]{dx / l, dz / l};
    }

    /** Same path the other way round. */
    public static LinePath of(int[] cx, int[] cz, int[] railY, boolean reversed) {
        if (!reversed) return new LinePath(cx, cz, railY);
        int n = cx.length;
        int[] rx = new int[n], rz = new int[n], ry = new int[n];
        for (int i = 0; i < n; i++) {
            rx[i] = cx[n - 1 - i];
            rz[i] = cz[n - 1 - i];
            ry[i] = railY[n - 1 - i];
        }
        return new LinePath(rx, rz, ry);
    }
}
