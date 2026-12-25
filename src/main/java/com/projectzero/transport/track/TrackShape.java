package com.projectzero.transport.track;

import java.util.ArrayList;
import java.util.List;

/**
 * What a railway track is made of, as small parts (DESIGN-DOCUMENT §16f): lengths of rail, sleepers, and the wedge of
 * ballast under a slope. Trains are five blocks wide with their wheels at the outside, so the rails lie 2.3 blocks
 * either side of the middle; they are drawn by the blocks one off the middle, which stay where they are when a
 * standing train takes the place of the blocks further out.
 *
 * <p>A part is eight ints: kind, x0, z0, x1, z1, y0, y1 (in {@value #ONE}ths of a block, from the lower corner of the
 * block that draws it) and a tag, for the moving rails of a set of points. {@link TrackBlock} works its parts out from
 * its state; {@link TrackBendBlockEntity} stores them.
 */
public final class TrackShape {
    private TrackShape() {}

    public static final int ONE = 256, INTS = 8;
    public static final int RAIL = 0, WOOD = 1, CONCRETE = 2, GRAVEL = 3, DIRT = 4;
    /** Rail to the middle of the track, and half a sleeper's length. */
    public static final double GAUGE = 2.31, SLEEPER = 2.48;
    /** Blocks a one-block climb is spread over. */
    public static final int RAMP = 12;

    /** Tag of a part that is only there while the points are set for route {@code r}, or only while they are not. */
    public static int when(int r, boolean set) {
        return (r + 1) << 1 | (set ? 1 : 0);
    }

    public static boolean shown(int tag, int route) {
        return tag == 0 || ((tag >> 1) - 1 == route) == ((tag & 1) == 1);
    }

    public static int fine(double v) {
        return (int) Math.round(v * ONE);
    }

    /** The parts of a straight track block: {@code part} 0 rail, 1 gravel, 2 dirt; (dx, dz) up the slope, step 12 level. */
    static List<int[]> straight(int part, int dx, int dz, boolean left, int step, boolean concrete) {
        List<int[]> out = new ArrayList<>(5);
        double h0 = step >= RAMP ? 0 : step / (double) RAMP, h1 = step >= RAMP ? 0 : (step + 1) / (double) RAMP;
        if (step < RAMP) out.add(part(part == 2 ? DIRT : GRAVEL, 0.5 - dx * 0.5, 0.5 - dz * 0.5, 0.5 + dx * 0.5, 0.5 + dz * 0.5, h0, h1, 0));
        if (part != 0) return out;
        // left of (dx, dz) is (dz, -dx)
        int sx = left ? dz : -dz, sz = left ? -dx : dx;
        double mx = 0.5 - sx, mz = 0.5 - sz;               // the track's middle, in this block's frame
        out.add(part(RAIL, mx + sx * GAUGE - dx * 0.5, mz + sz * GAUGE - dz * 0.5, mx + sx * GAUGE + dx * 0.5, mz + sz * GAUGE + dz * 0.5, h0, h1, 0));
        for (double q : new double[]{-0.25, 0.25}) {
            double h = h0 + (h1 - h0) * (0.5 + q);
            out.add(part(concrete ? CONCRETE : WOOD, mx + dx * q, mz + dz * q, mx + dx * q + sx * SLEEPER, mz + dz * q + sz * SLEEPER, h, h, 0));
        }
        return out;
    }

    static int[] part(int kind, double x0, double z0, double x1, double z1, double y0, double y1, int tag) {
        return new int[]{kind, fine(x0), fine(z0), fine(x1), fine(z1), fine(y0), fine(y1), tag};
    }

    /**
     * Height of the track at every cell's near edge and at the far edge of the last one ({@code n + 1} values), from
     * its whole-block levels: a step up is spread over the blocks below it, {@value #RAMP} of them where there is room.
     */
    public static double[] edges(int[] y) {
        int n = y.length;
        double[] e = new double[n + 1];
        for (int i = 0; i < n; i++) e[i] = y[i];
        if (n > 0) e[n] = y[n - 1];
        for (int a = 0; a < n; ) {
            int b = a;
            while (b + 1 < n && y[b + 1] == y[a]) b++;
            boolean up = b + 1 < n && y[b + 1] > y[a], from = a > 0 && y[a - 1] > y[a];
            int len = b - a + 1, room = Math.min(RAMP, up && from ? len / 2 : len);
            if (up && room > 0) for (int k = 0; k <= room; k++) e[b + 1 - k] = Math.max(e[b + 1 - k], y[a] + 1 - k / (double) room);
            if (from && room > 0) for (int k = 0; k <= room; k++) e[a + k] = Math.max(e[a + k], y[a] + 1 - k / (double) room);
            a = b + 1;
        }
        return e;
    }

    /** {@link #edges}, taken at the middle of each cell: what a train follows. */
    public static double[] middles(int[] y) {
        double[] e = edges(y), m = new double[y.length];
        for (int i = 0; i < m.length; i++) m[i] = (e[i] + e[i + 1]) / 2;
        return m;
    }

    /** The bend of a platform's track onto the line's, 0 to 1 over its length. */
    public static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }
}
