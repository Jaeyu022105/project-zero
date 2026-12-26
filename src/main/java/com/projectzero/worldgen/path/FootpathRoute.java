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

    /** Points closer than this (blocks) share ground: the path is over three wide. */
    private static final double SHARED = 4.5;
    /** The most a path climbs from one point to the next: two points on, across a corner, it may be one step higher and no more. */
    private static final double STEEP = 0.5;

    /** A point for every block of the way, at a height that never climbs faster than it can be walked in steps. */
    private static int[][] walk(SettlementPlanner.TerrainSampler land, List<double[]> line) {
        List<int[]> p = unlooped(blocks(line));
        int n = p.size();
        double[] g = new double[n];
        for (int i = 0; i < n; i++) g[i] = i % 2 == 0 || i == n - 1 ? land.surfaceY(p.get(i)[0], p.get(i)[1]) : g[i - 1];
        double[] over = new double[n];
        for (int i = 0; i < n; i++) {
            int r = Math.min(4, Math.min(i, n - 1 - i));
            for (int k = -r; k <= r; k++) over[i] += g[i + k] / (2 * r + 1);
        }
        double[] under = over.clone();
        ease(p, over, under);
        int[][] out = new int[3][n];
        int h = 0;
        for (int i = 0; i < n; i++) {
            double at = (over[i] + under[i]) / 2;
            if (i == 0) h = (int) Math.round(at);
            else if (at > h + 0.75) h++;             // well past a half, or a ripple in the land makes a hump one block long
            else if (at < h - 0.75) h--;
            out[0][i] = p.get(i)[0];
            out[1][i] = h;
            out[2][i] = p.get(i)[1];
        }
        return out;
    }

    /** The line block by block, {x, z}, no block twice in a row: a slanting line comes by one twice, and the climb between was lost. */
    private static List<int[]> blocks(List<double[]> line) {
        List<int[]> p = new ArrayList<>();
        double carry = 0;
        for (int i = 0; i + 1 < line.size(); i++) {
            double[] a = line.get(i), b = line.get(i + 1);
            double len = Math.hypot(b[0] - a[0], b[1] - a[1]), t = carry;
            for (; t < len; t++) {
                int x = (int) Math.round(a[0] + (b[0] - a[0]) * t / len), z = (int) Math.round(a[1] + (b[1] - a[1]) * t / len);
                if (p.isEmpty() || p.get(p.size() - 1)[0] != x || p.get(p.size() - 1)[1] != z) p.add(new int[]{x, z});
            }
            carry = t - len;
        }
        return p;
    }

    private static double apart(int[] a, int[] b) { return Math.hypot(a[0] - b[0], a[1] - b[1]); }

    /** Without the small loops where the way comes back onto itself: one leg would lie on top of the other. */
    private static List<int[]> unlooped(List<int[]> p) {
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < p.size(); ) {
            out.add(p.get(i));
            int next = i + 1;
            for (int j = Math.min(p.size() - 1, i + 60); j > i + 5; j--) {
                if (apart(p.get(i), p.get(j)) < 2.5) {
                    next = j;
                    break;
                }
            }
            i = next;
        }
        return out;
    }

    /**
     * Raises {@code over} and lowers {@code under} until neither is steeper than {@link #STEEP}, along the path and
     * straight across between two legs of a hairpin that share ground.
     */
    private static void ease(List<int[]> p, double[] over, double[] under) {
        int n = p.size();
        List<double[]> pairs = new ArrayList<>();                 // {point, later point, the most between them}
        java.util.Map<Long, List<Integer>> grid = new java.util.HashMap<>();
        for (int i = 0; i < n; i++) {
            int gx = Math.floorDiv(p.get(i)[0], 5), gz = Math.floorDiv(p.get(i)[1], 5);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                for (int j : grid.getOrDefault(net.minecraft.world.level.ChunkPos.asLong(gx + dx, gz + dz), List.of())) {
                    double d = apart(p.get(i), p.get(j));
                    if (i - j == 1) pairs.add(new double[]{j, i, STEEP});
                    else if (d < SHARED) pairs.add(new double[]{j, i, STEEP * d});
                }
            }
            grid.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(gx, gz), k -> new ArrayList<>()).add(i);
        }
        boolean more = true;
        for (int round = 0; more && round < 400; round++) {
            more = false;
            for (int k = 0; k < pairs.size(); k++) {
                double[] c = pairs.get(round % 2 == 0 ? k : pairs.size() - 1 - k);
                int a = (int) c[0], b = (int) c[1];
                double o = Math.max(over[a], over[b]) - c[2], u = Math.min(under[a], under[b]) + c[2];
                more |= Math.min(over[a], over[b]) < o - 1e-6 || Math.max(under[a], under[b]) > u + 1e-6;
                over[a] = Math.max(over[a], o);
                over[b] = Math.max(over[b], o);
                under[a] = Math.min(under[a], u);
                under[b] = Math.min(under[b], u);
            }
        }
    }
}
