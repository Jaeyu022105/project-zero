package com.projectzero.worldgen.path;

import com.projectzero.worldgen.civ.SettlementPlanner;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Finds a footpath's way over the land: as short as it can be without climbing steeply, winding up a mountainside where
 * it must. From the terrain formula alone, so off the server thread and before any of that land exists.
 */
final class FootpathRoute {
    private FootpathRoute() {}

    /** Land the path keeps off: a town's houses, another build. */
    interface Closed {
        boolean at(int x, int z);
    }

    private static final int FINE = 8, COARSE = 12, FAR = 600, MOST_CELLS = 260_000;
    /** Mountain country costs about this much for every block, so looking no further than that finds a good way much sooner. */
    private static final double HASTE = 1.9;
    private static final int[][] WAYS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {-1, -1}, {1, -1},
            {2, 1}, {1, 2}, {-1, 2}, {-2, 1}, {-2, -1}, {-1, -2}, {1, -2}, {2, -1}};

    /** The middle of the path from a to b as {x, y, z} arrays, or null where there is no going. */
    static int @Nullable [][] find(SettlementPlanner.TerrainSampler land, int ax, int az, int bx, int bz, Closed closed) {
        double far = Math.hypot(bx - ax, bz - az);
        int g = far > FAR ? COARSE : FINE, room = (int) Math.min(900, 160 + far * 0.35);
        int x0 = Math.min(ax, bx) - room, z0 = Math.min(az, bz) - room;
        int w = (Math.abs(bx - ax) + 2 * room) / g + 1, d = (Math.abs(bz - az) + 2 * room) / g + 1;
        if ((long) w * d > MOST_CELLS) return null;
        int start = (az - z0) / g * w + (ax - x0) / g, goal = (bz - z0) / g * w + (bx - x0) / g;
        int[] h = new int[w * d], from = new int[w * d];
        double[] cost = new double[w * d];
        boolean[] done = new boolean[w * d];
        Arrays.fill(h, Integer.MIN_VALUE);
        Arrays.fill(cost, Double.MAX_VALUE);
        from[start] = -1;
        cost[start] = 0;
        PriorityQueue<double[]> open = new PriorityQueue<>((p, q) -> Double.compare(p[0], q[0]));
        open.add(new double[]{0, start});
        int gx = goal % w, gz = goal / w;
        while (!open.isEmpty()) {
            int c = (int) open.poll()[1];
            if (done[c]) continue;
            done[c] = true;
            if (c == goal) break;
            int cx = c % w, cz = c / w, ch = height(land, h, c, x0 + cx * g, z0 + cz * g);
            int px = from[c] < 0 ? 0 : cx - from[c] % w, pz = from[c] < 0 ? 0 : cz - from[c] / w;
            for (int[] way : WAYS) {
                int nx = cx + way[0], nz = cz + way[1];
                if (nx < 0 || nz < 0 || nx >= w || nz >= d) continue;
                int n = nz * w + nx;
                if (done[n]) continue;
                int wx = x0 + nx * g, wz = z0 + nz * g, nh = height(land, h, n, wx, wz);
                double len = Math.hypot(way[0], way[1]) * g, s = Math.abs(nh - ch) / len;
                double step = len * (1 + s * 1.5 + (s > 0.4 ? (s - 0.4) * 18 : 0) + (s > 0.9 ? (s - 0.9) * 40 : 0));
                if (land.isWater(wx, wz)) step += len * 5;
                if (px != 0 || pz != 0) {        // a hairpin needs room, or its two legs lie on top of each other
                    double turn = (px * way[0] + pz * way[1]) / (Math.hypot(px, pz) * Math.hypot(way[0], way[1]));
                    step += turn < -0.1 ? 90 : turn < 0.6 ? 14 : 0;
                }
                if (n != goal && closed.at(wx, wz)) step += len * 60;
                if (cost[c] + step >= cost[n]) continue;
                cost[n] = cost[c] + step;
                from[n] = c;
                open.add(new double[]{cost[n] + Math.hypot(nx - gx, nz - gz) * g * HASTE, n});
            }
        }
        if (!done[goal]) return null;
        List<double[]> line = new ArrayList<>();
        line.add(new double[]{bx, bz});
        for (int c = from[goal]; c >= 0 && c != start; c = from[c]) line.add(new double[]{x0 + c % w * g, z0 + c / w * g});
        line.add(new double[]{ax, az});
        Collections.reverse(line);
        return walk(land, rounded(rounded(line)));
    }

    private static int height(SettlementPlanner.TerrainSampler land, int[] h, int cell, int x, int z) {
        if (h[cell] == Integer.MIN_VALUE) h[cell] = land.surfaceY(x, z);
        return h[cell];
    }

    /** Its corners cut, both ends kept. */
    private static List<double[]> rounded(List<double[]> l) {
        if (l.size() < 3) return l;
        List<double[]> out = new ArrayList<>();
        out.add(l.get(0));
        for (int i = 0; i + 1 < l.size(); i++) {
            double[] a = l.get(i), b = l.get(i + 1);
            if (i > 0) out.add(new double[]{a[0] * 0.75 + b[0] * 0.25, a[1] * 0.75 + b[1] * 0.25});
            if (i + 2 < l.size()) out.add(new double[]{a[0] * 0.25 + b[0] * 0.75, a[1] * 0.25 + b[1] * 0.75});
        }
        out.add(l.get(l.size() - 1));
        return out;
    }

    /** A point for every block of the way, at a height that never climbs faster than it can be walked in steps. */
    private static int[][] walk(SettlementPlanner.TerrainSampler land, List<double[]> line) {
        List<double[]> p = new ArrayList<>();
        double carry = 0;
        for (int i = 0; i + 1 < line.size(); i++) {
            double[] a = line.get(i), b = line.get(i + 1);
            double len = Math.hypot(b[0] - a[0], b[1] - a[1]);
            double t = carry;
            for (; t < len; t++) p.add(new double[]{a[0] + (b[0] - a[0]) * t / len, a[1] + (b[1] - a[1]) * t / len});
            carry = t - len;
        }
        int n = p.size();
        double[] g = new double[n];
        for (int i = 0; i < n; i++) {
            int e = i - i % 2;
            g[i] = i == e || i == n - 1 ? land.surfaceY((int) Math.round(p.get(i)[0]), (int) Math.round(p.get(i)[1])) : g[e];
        }
        double[] s = new double[n];
        for (int i = 0; i < n; i++) {
            int r = Math.min(4, Math.min(i, n - 1 - i));
            for (int k = -r; k <= r; k++) s[i] += g[i + k] / (2 * r + 1);
        }
        double[] over = s.clone(), under = s.clone();
        double steep = 0.5;          // two points on, across a corner, it may be one step higher and no more
        for (int i = 1; i < n; i++) {
            over[i] = Math.max(over[i], over[i - 1] - steep);
            under[i] = Math.min(under[i], under[i - 1] + steep);
        }
        for (int i = n - 2; i >= 0; i--) {
            over[i] = Math.max(over[i], over[i + 1] - steep);
            under[i] = Math.min(under[i], under[i + 1] + steep);
        }
        int[][] out = new int[3][n];
        for (int i = 0; i < n; i++) {
            out[0][i] = (int) Math.round(p.get(i)[0]);
            out[1][i] = (int) Math.round((over[i] + under[i]) / 2);
            out[2][i] = (int) Math.round(p.get(i)[1]);
        }
        return out;
    }
}
