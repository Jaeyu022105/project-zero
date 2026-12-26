package com.projectzero.transport;

import com.projectzero.worldgen.terrain.IsleLandFunction;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Finding harbours and the way between them on the fourth continent (DESIGN-DOCUMENT §36m), from the land's own formula:
 * nothing has to be loaded, and the same two harbours always get the same course. Pure functions; slow ones run on the
 * rail planner's threads.
 */
public final class SeaLanes {
    private SeaLanes() {}

    /** The land's height at a column, give or take a few blocks. */
    public interface Ground {
        double at(int x, int z);
    }

    /** The lot's floor in every harbour: a quay two blocks over still water. */
    public static final int QUAY_Y = 64;
    /** Ferries draw four blocks; the land under a course is lower than this. */
    private static final double DEEP = 56;
    private static final int STEP = 40, MAX_NODES = 60000;

    public static Ground ground(RandomState random) {
        DensityFunction depth = random.router().depth();
        return (x, z) -> depth.compute(new DensityFunction.SinglePointContext(x, 0, z)) * IsleLandFunction.BLOCKS_PER_DEPTH;
    }

    static Ground ground(ServerLevel level) {
        return ground(level.getChunkSource().randomState());
    }

    // ------------------------------------------------------------------ harbours

    /** The middle of a harbour lot and the way its front looks (inland). */
    public record Harbour(int x, int z, Direction facing) {}

    /**
     * The best place for a harbour lot between {@code near} and {@code far} blocks from (cx, cz): low land in front, deep
     * water behind, a clear way out to sea. Null when the shore there is all cliffs, or there is none.
     */
    public static @Nullable Harbour harbour(Ground ground, int cx, int cz, int near, int far, java.util.function.Predicate<Harbour> free) {
        Harbour best = null;
        double least = Double.MAX_VALUE;
        for (int dx = -far; dx <= far; dx += 12) for (int dz = -far; dz <= far; dz += 12) {
            double off = Math.hypot(dx, dz);
            if (off < near || off > far) continue;
            int x = cx + dx, z = cz + dz;
            double here = ground.at(x, z);
            if (here > 74 || here < 34) continue;           // the lot's middle row is the shore line, more or less
            for (Direction inland : Direction.Plane.HORIZONTAL) {
                // the front looks toward the town, or along the shore at worst
                if (inland.getStepX() * -dx + inland.getStepZ() * -dz < off * 0.2) continue;
                double cost = off * 0.25 + fit(ground, x, z, inland);
                if (cost >= least) continue;
                Harbour h = new Harbour(x, z, inland);
                if (!free.test(h)) continue;
                least = cost;
                best = h;
            }
        }
        return best;
    }

    /** How much work a harbour is here; infinite where it cannot be. */
    private static double fit(Ground ground, int x, int z, Direction inland) {
        TrainStationLayout.LotGeom lot = new TrainStationLayout.LotGeom(x, QUAY_Y, z, AirshipDock.WIDTH, AirshipDock.DEPTH, inland, false);
        double cost = 0;
        for (int lz = AirshipDock.DEPTH + 40; lz >= AirshipDock.PIER_END; lz -= 9) for (int lx = 8; lx <= 64; lx += 14) {
            double h = at(ground, lot, lx, lz);
            if (h > (lz < AirshipDock.DEPTH ? 61 : DEEP)) return Double.POSITIVE_INFINITY;      // the berth itself can be dug out a little
            cost += Math.max(0, h - 50) * 0.6;
        }
        for (int lz = -14; lz <= 9; lz += 6) for (int lx = 18; lx <= 54; lx += 12) {
            double h = at(ground, lot, lx, lz);
            if (h < (lz < 0 ? 61 : 54) || h > 80) return Double.POSITIVE_INFINITY;
            cost += Math.abs(h - QUAY_Y - 1) * 1.2;
        }
        return cost;
    }

    private static double at(Ground ground, TrainStationLayout.LotGeom lot, int lx, int lz) {
        net.minecraft.core.BlockPos p = lot.toWorld(lx, 0, lz);
        return ground.at(p.getX(), p.getZ());
    }

    // ------------------------------------------------------------------ courses

    /**
     * A course by deep water from (ax, az) to (bx, bz) as x, z pairs, both ends included, keeping off the shores where it
     * can; null when no water joins them.
     */
    public static int @Nullable [] course(Ground ground, int ax, int az, int bx, int bz) {
        int gx = Math.round((bx - ax) / (float) STEP), gz = Math.round((bz - az) / (float) STEP);
        Long2FloatOpenHashMap way = new Long2FloatOpenHashMap(), shore = new Long2FloatOpenHashMap();
        way.defaultReturnValue(Float.MAX_VALUE);
        shore.defaultReturnValue(-1);
        Long2LongOpenHashMap from = new Long2LongOpenHashMap();
        record Node(long at, float cost, float whole) {}
        PriorityQueue<Node> open = new PriorityQueue<>((p, q) -> Float.compare(p.whole, q.whole));
        long start = key(0, 0), goal = key(gx, gz);
        way.put(start, 0);
        open.add(new Node(start, 0, 0));
        int seen = 0;
        while (!open.isEmpty()) {
            Node n = open.poll();
            if (n.cost > way.get(n.at)) continue;
            if (n.at == goal) return smooth(ground, trace(from, start, goal, ax, az, bx, bz));
            if (++seen > MAX_NODES) return null;
            int x = (int) (n.at >> 32), z = (int) n.at;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                if (i == 0 && j == 0) continue;
                long k = key(x + i, z + j);
                float risk = k == goal ? 0 : shore.get(k);
                if (risk < 0) shore.put(k, risk = risk(ground, ax + (x + i) * STEP, az + (z + j) * STEP));
                if (risk == Float.MAX_VALUE) continue;
                float cost = n.cost + (i != 0 && j != 0 ? 1.4142F : 1) * (1 + risk);
                if (cost >= way.get(k)) continue;
                way.put(k, cost);
                from.put(k, n.at);
                open.add(new Node(k, cost, cost + (float) Math.hypot(x + i - gx, z + j - gz)));
            }
        }
        return null;
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    /** 0 on the open sea, more near land, MAX_VALUE where a ferry would touch. */
    private static float risk(Ground ground, int x, int z) {
        if (ground.at(x, z) > DEEP) return Float.MAX_VALUE;
        float r = 0;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int dx = (int) (Math.cos(a) * 24), dz = (int) (Math.sin(a) * 24);
            if (ground.at(x + dx, z + dz) > DEEP) return Float.MAX_VALUE;
            if (ground.at(x + dx * 3, z + dz * 3) > DEEP) r += 0.25F;
        }
        return r;
    }

    private static List<int[]> trace(Long2LongOpenHashMap from, long start, long goal, int ax, int az, int bx, int bz) {
        List<int[]> out = new ArrayList<>();
        out.add(new int[]{bx, bz});
        for (long k = goal; k != start; ) {
            k = from.get(k);
            out.add(new int[]{ax + (int) (k >> 32) * STEP, az + (int) k * STEP});
        }
        java.util.Collections.reverse(out);
        return out;
    }

    /** Drops every corner a straight run over deep water makes needless. */
    private static int[] smooth(Ground ground, List<int[]> way) {
        List<int[]> out = new ArrayList<>();
        out.add(way.get(0));
        for (int i = 0; i < way.size() - 1; ) {
            int j = Math.min(way.size() - 1, i + 24);
            while (j > i + 1 && !clear(ground, way.get(i), way.get(j))) j--;
            out.add(way.get(j));
            i = j;
        }
        int[] flat = new int[out.size() * 2];
        for (int i = 0; i < out.size(); i++) {
            flat[2 * i] = out.get(i)[0];
            flat[2 * i + 1] = out.get(i)[1];
        }
        return flat;
    }

    private static boolean clear(Ground ground, int[] a, int[] b) {
        double dx = b[0] - a[0], dz = b[1] - a[1], far = Math.hypot(dx, dz);
        dx /= far;
        dz /= far;
        for (double d = 0; d < far; d += 20) for (int side = -48; side <= 48; side += 24) {
            if (ground.at((int) (a[0] + dx * d - dz * side), (int) (a[1] + dz * d + dx * side)) > DEEP) return false;
        }
        return true;
    }
}
