package com.projectzero.worldgen.rail;

import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;
import java.util.TreeSet;

/**
 * Finds the way of a town's line out (DESIGN-DOCUMENT §16f): from a station at the town's edge, in straight legs along
 * the axes, into a straight of the line out of the town it leads to, round every other town and structure on the way
 * (owner 2026-12-25: "so the tracks dont overwrite buildings and structures"). A shortest path search over the few
 * coordinates that matter: the places the station can stand, the edges of what has to be passed, and the places the
 * other line can be met at.
 */
final class RailRoute {
    /** Something the line keeps out of: a circle of this radius, round a town or another structure. */
    record Obstacle(int x, int z, int radius, boolean town) {}

    private static final int R = RailLine.CURVE_R;
    /** Shortest leg between two corners, and from the first cell to the first corner (the station's straight run). */
    private static final int LEG = 2 * R + 24, FIRST = RailLine.STATION_RUN + 8 + R;
    /** How far a line keeps off the bed of the line it is going to run into, until it does. */
    private static final int BESIDE = 26;
    /** What a curve is worth in blocks of detour, and what a station all in water is. */
    private static final int TURN = 250, WET = 4000;
    /**
     * How much more the way still to go counts than the way behind: the search heads for the goal rather than weigh
     * every one of a thousand ways round that come to the same (a capital's line crosses 20,000 blocks of country).
     */
    private static final double HASTE = 1.5;
    /** The way a line needs to get well over or under another one, and what a crossing nearer its end than that is worth. */
    private static final int CLIMB = 220, CROWDED = 4000, CLIMB_OUT = 430;
    /** Station places whose ground is looked at before the driest of them is taken. */
    private static final int LOOKS = 8;

    /** A place for the town's station: where the line begins and which way it leaves. */
    private static final class Start {
        final int x, z, dx, dz;
        double cost;
        int in = -1;

        Start(int x, int z, int dx, int dz, double cost) {
            this.x = x;
            this.z = z;
            this.dx = dx;
            this.dz = dz;
            this.cost = cost;
        }
    }

    private record Way(Start start, List<int[]> corners, int joinIndex, double cost) {}

    private final ServerLevel level;
    private final RailNetwork.Town child, parent;
    private final RailLine up;
    private final List<Start> starts;
    /** The straights of {@link #up}, and the cells of each where this line may come in; null for none. */
    private final List<int[]> legs;
    private final int[][] range;

    /** Lines already laid that this one keeps off: it neither runs along them nor over them. */
    private List<RailLine> lines = List.of();
    /**
     * Whether it may run over or under them, straight across, where it cannot get round ({@link RailPlan} parts the
     * levels): 0 no, 1 well away from their curves and points, 2 anywhere.
     */
    private int across;

    /** The way of the line from {@code child} into {@code up}, the line out of {@code parent}. */
    RailRoute(ServerLevel level, RailNetwork.Town child, RailNetwork.Town parent, RailLine up) {
        this.level = level;
        this.child = child;
        this.parent = parent;
        this.up = up;
        starts = starts(child);
        legs = up.stretches();
        range = new int[legs.size()][];
        for (int i = 0; i < range.length; i++) {
            int[] leg = legs.get(i);
            int lo = i == 0 ? RailLine.STATION_RUN + 8 : leg[0] + 6, hi = leg[1] - RailLine.POINTS_LEN - 6;
            if (hi >= lo) range[i] = new int[]{lo, hi};
        }
    }

    /** The shortest way round {@code others} that keeps off {@code lines}, or only crosses them; null when there is none. */
    @Nullable RailLine find(List<Obstacle> others, List<RailLine> lines, int across) {
        this.lines = lines;
        this.across = across;
        List<Obstacle> avoid = new ArrayList<>(others);
        avoid.add(new Obstacle(parent.x(), parent.z(), parent.radius(), true));
        if (across == 1) for (RailLine l : lines) for (int[] c : l.corners) avoid.add(new Obstacle(c[0], c[1], 130, false));
        Way way = null;
        for (int look = 0; look <= LOOKS; look++) {
            way = search(avoid);
            if (way == null) return null;
            Start s = way.start;
            if (s.in >= 0) break;
            double[] in = RailLine.inland(level, child, s.x, s.z, s.dx, s.dz);
            s.in = (int) in[0];
            s.cost += in[0] * 0.5 + Math.max(0, in[1] - 0.06) * WET;
        }
        List<int[]> corners = new ArrayList<>(way.corners);
        Start s = way.start;
        int in = Math.max(0, s.in);
        corners.set(0, new int[]{s.x - s.dx * in, s.z - s.dz * in});
        return RailLine.through(child, parent, corners, up, way.joinIndex);
    }

    /**
     * The line out of a town with nowhere further to go: straight out past the edge, so its station stands on a line
     * like any other and the smaller towns' lines have one to run into. It ends at buffers.
     */
    static RailLine terminus(ServerLevel level, RailNetwork.Town town, int length, List<Obstacle> others) {
        List<Start> places = starts(town);
        for (Start s : places) {
            s.cost += Math.floorMod(town.x() * 31 + town.z() * 17 + s.dx * 7 + s.dz * 13, 64);
            for (Obstacle o : others) {
                if (hits(s.x, s.z, s.x + s.dx * length, s.z + s.dz * length, o)) s.cost += 10000;
            }
        }
        places.sort(java.util.Comparator.comparingDouble(s -> s.cost));
        Start best = null;
        for (Start s : places.subList(0, 3)) {            // a look at the ground is slow: the best places only
            double[] in = RailLine.inland(level, town, s.x, s.z, s.dx, s.dz);
            s.in = (int) in[0];
            s.cost += in[0] * 0.5 + Math.max(0, in[1] - 0.06) * WET;
            if (best == null || s.cost < best.cost) best = s;
            if (in[1] <= 0.06) break;
        }
        List<int[]> ends = List.of(new int[]{best.x - best.dx * best.in, best.z - best.dz * best.in},
                new int[]{best.x + best.dx * length, best.z + best.dz * length});
        return RailLine.through(town, town, ends, null, -1);
    }

    private static List<Start> starts(RailNetwork.Town t) {
        List<Start> out = new ArrayList<>();
        int r = t.radius();
        for (double part : new double[]{0, 0.25, -0.25, 0.5, -0.5, 0.75, -0.75}) {
            int off = (int) (part * r), edge = RailLine.chord(r, off);
            double cost = Math.abs(off) * 0.6;
            out.add(new Start(t.x() + edge, t.z() + off, 1, 0, cost));
            out.add(new Start(t.x() - edge, t.z() + off, -1, 0, cost));
            out.add(new Start(t.x() + off, t.z() + edge, 0, 1, cost));
            out.add(new Start(t.x() + off, t.z() - edge, 0, -1, cost));
        }
        return out;
    }

    // ------------------------------------------------------------------ the search

    /** Whether the straight way between two points (along an axis) runs into {@code o}. */
    static boolean hits(int ax, int az, int bx, int bz, Obstacle o) {
        long nx = Math.max(Math.min(ax, bx), Math.min(Math.max(ax, bx), o.x)) - o.x;
        long nz = Math.max(Math.min(az, bz), Math.min(Math.max(az, bz), o.z)) - o.z;
        return nx * nx + nz * nz < (long) o.radius * o.radius;
    }

    /** What shuts every row and column of the search: for each, the stretches of it that lie in an obstacle. */
    private int[][] shut(int[] rows, List<Obstacle> avoid, boolean alongX) {
        int[][] out = new int[rows.length][];
        for (int i = 0; i < rows.length; i++) {
            int[] spans = new int[avoid.size() * 2 + lines.stream().mapToInt(l -> l.corners.size() * 2).sum()];
            int n = 0;
            for (RailLine l : lines) {
                for (int c = 0; c + 1 < l.corners.size(); c++) {
                    int[] p = l.corners.get(c), q = l.corners.get(c + 1);
                    int side = alongX ? 1 : 0, along = 1 - side;
                    if (across > 0 && p[side] != q[side]) continue;
                    if (rows[i] <= Math.min(p[side], q[side]) - BESIDE || rows[i] >= Math.max(p[side], q[side]) + BESIDE) continue;
                    spans[n++] = Math.min(p[along], q[along]) - BESIDE;
                    spans[n++] = Math.max(p[along], q[along]) + BESIDE;
                }
            }
            for (Obstacle o : avoid) {
                long off = rows[i] - (alongX ? o.z : o.x), half2 = (long) o.radius * o.radius - off * off;
                if (half2 <= 0) continue;
                int half = (int) Math.ceil(Math.sqrt(half2)), mid = alongX ? o.x : o.z;
                spans[n++] = mid - half;
                spans[n++] = mid + half;
            }
            out[i] = Arrays.copyOf(spans, n);
        }
        return out;
    }

    private static boolean clear(int[] spans, int a, int b) {
        int lo = Math.min(a, b), hi = Math.max(a, b);
        for (int i = 0; i < spans.length; i += 2) if (lo < spans[i + 1] && hi > spans[i]) return false;
        return true;
    }

    /** Whether the way between two points keeps off every leg of {@code up} but {@code but}. */
    private boolean beside(int ax, int az, int bx, int bz, int but) {
        List<int[]> c = up.corners;
        for (int i = 0; i + 1 < c.size(); i++) {
            if (i == but) continue;
            int[] p = c.get(i), q = c.get(i + 1);
            if (Math.max(ax, bx) + BESIDE > Math.min(p[0], q[0]) && Math.min(ax, bx) - BESIDE < Math.max(p[0], q[0])
                    && Math.max(az, bz) + BESIDE > Math.min(p[1], q[1]) && Math.min(az, bz) - BESIDE < Math.max(p[1], q[1])) return false;
        }
        return true;
    }

    /** Whether the way between two points keeps off all of {@link #lines}, those it could cross as well. */
    private boolean apart(int ax, int az, int bx, int bz) {
        for (RailLine l : lines) {
            for (int i = 0; i + 1 < l.corners.size(); i++) {
                int[] p = l.corners.get(i), q = l.corners.get(i + 1);
                if (Math.max(ax, bx) + BESIDE > Math.min(p[0], q[0]) && Math.min(ax, bx) - BESIDE < Math.max(p[0], q[0])
                        && Math.max(az, bz) + BESIDE > Math.min(p[1], q[1]) && Math.min(az, bz) - BESIDE < Math.max(p[1], q[1])) return false;
            }
        }
        return true;
    }

    /** Whether a line lies right in front of a station: its track starts at the platforms and takes a while to get over. */
    private boolean crowdedOut(int x, int z, boolean alongX, int step, int len) {
        int out = step * Math.min(len, CLIMB_OUT);
        return !apart(x, z, alongX ? x + out : x, alongX ? z : z + out);
    }

    /** The least it can still cost to come into the other line from here. */
    private double toGo(int x, int z) {
        double least = Double.MAX_VALUE;
        for (int i = 0; i < range.length; i++) {
            if (range[i] == null) continue;
            int a = range[i][0], b = range[i][1];
            int dx = Math.max(0, Math.max(Math.min(up.cx[a], up.cx[b]) - x, x - Math.max(up.cx[a], up.cx[b])));
            int dz = Math.max(0, Math.max(Math.min(up.cz[a], up.cz[b]) - z, z - Math.max(up.cz[a], up.cz[b])));
            least = Math.min(least, Math.max(0, dx + dz - R) + a * 0.5 + TURN);
        }
        return least;
    }

    /** One corner on the way there: its place, the way the line came to it, the cost so far and the least it can come to. */
    private record Node(int xi, int zi, boolean alongX, double cost, double least, @Nullable Node from, Start start) {}

    private @Nullable Way search(List<Obstacle> avoid) {
        // two towns' lines round the same thing keep apart
        int lane = 14 + 30 * Math.floorMod(child.x() * 31 + child.z() * 17 >> 4, 4);
        TreeSet<Integer> xSet = new TreeSet<>(), zSet = new TreeSet<>();
        for (Start s : starts) {
            xSet.add(s.x);
            zSet.add(s.z);
        }
        List<Obstacle> round = new ArrayList<>(avoid);
        round.add(new Obstacle(child.x(), child.z(), child.radius(), true));
        for (Obstacle o : round) {
            for (int s = -1; s <= 1; s += 2) {
                xSet.add(o.x + s * (o.radius + lane));
                zSet.add(o.z + s * (o.radius + lane));
            }
        }
        for (RailLine l : lines) {
            for (int[] c : l.corners) {
                // only by the ends that lie between the two towns: every more way through costs time
                if (c[0] < Math.min(child.x(), parent.x()) - 1200 || c[0] > Math.max(child.x(), parent.x()) + 1200
                        || c[1] < Math.min(child.z(), parent.z()) - 1200 || c[1] > Math.max(child.z(), parent.z()) + 1200) continue;
                for (int s = -1; s <= 1; s += 2) {
                    xSet.add(c[0] + s * (BESIDE + lane));
                    zSet.add(c[1] + s * (BESIDE + lane));
                }
            }
        }
        // where the line can be met: corners on its straights, the curve ending R nearer its station
        for (int i = 0; i < range.length; i++) {
            if (range[i] == null) continue;
            int lo = range[i][0], hi = range[i][1];
            boolean alongX = up.dirX[lo] != 0;
            for (int j : new int[]{lo, Math.min(hi, lo + lane), Math.min(hi, lo + 200 + lane), (lo + hi) / 2, hi}) {
                if (alongX) xSet.add(up.cx[j] + up.dirX[j] * R);
                else zSet.add(up.cz[j] + up.dirZ[j] * R);
            }
        }
        int[] xs = xSet.stream().mapToInt(v -> v).toArray(), zs = zSet.stream().mapToInt(v -> v).toArray();
        int[][] rows = shut(zs, avoid, true), columns = shut(xs, avoid, false);
        int[][] rowsOff = shut(zs, round, true), columnsOff = shut(xs, round, false);      // not back through the town itself
        double[][] best = new double[2][xs.length * zs.length];
        for (double[] b : best) Arrays.fill(b, Double.MAX_VALUE);
        PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.least, b.least));
        Way found = null;
        for (Start s : starts) {
            Node at = new Node(Arrays.binarySearch(xs, s.x), Arrays.binarySearch(zs, s.z), s.dx != 0, s.cost, s.cost, null, s);
            found = leave(at, s.dx + s.dz, FIRST, xs, zs, rows, columns, best, open, found);
        }
        while (!open.isEmpty()) {
            Node at = open.poll();
            if (found != null && found.cost <= at.least) break;
            if (at.cost > best[at.alongX ? 1 : 0][at.zi * xs.length + at.xi]) continue;
            Node turned = new Node(at.xi, at.zi, !at.alongX, at.cost, at.least, at, at.start);
            for (int s = -1; s <= 1; s += 2) found = leave(turned, s, LEG, xs, zs, rowsOff, columnsOff, best, open, found);
        }
        return found;
    }

    /** Runs out from a corner one way: every place it could turn next, and every place where it meets the line. */
    private @Nullable Way leave(Node at, int step, int least, int[] xs, int[] zs, int[][] rows, int[][] columns,
                                double[][] best, PriorityQueue<Node> open, @Nullable Way found) {
        boolean alongX = at.alongX;
        int x = xs[at.xi], z = zs[at.zi];
        int[] spans = alongX ? rows[at.zi] : columns[at.xi];
        // the legs of the other line it can end on: those across the way it runs
        for (int i = 0; i < range.length; i++) {
            if (range[i] == null) continue;
            int j0 = legs.get(i)[0], ux = up.dirX[j0], uz = up.dirZ[j0];
            if ((ux != 0) == alongX) continue;
            int len = (alongX ? up.cx[j0] - x : up.cz[j0] - z) * step;
            if (len < least) continue;
            int j = j0 + (x - up.cx[j0]) * ux + (z - up.cz[j0]) * uz - R;
            if (j < range[i][0] || j > range[i][1]) continue;
            int ex = alongX ? up.cx[j0] : x, ez = alongX ? z : up.cz[j0];
            double cost = at.cost + len + j * 0.5 + TURN;
            // no room left to climb over (or duck under) a line right before the points: only for want of anything else
            if (across > 0 && !apart(alongX ? ex - step * Math.min(len, CLIMB) : ex, alongX ? ez : ez - step * Math.min(len, CLIMB), ex, ez)) cost += CROWDED;
            if (across > 0 && at.from == null && crowdedOut(x, z, alongX, step, len)) cost += CROWDED;
            if (found != null && found.cost <= cost) continue;
            if (!clear(spans, alongX ? x : z, alongX ? ex : ez) || !beside(x, z, ex, ez, i)) continue;
            List<int[]> corners = new ArrayList<>(List.of(new int[]{ex, ez}));
            corners.add(new int[]{x, z});
            for (Node n = at.from; n != null; n = n.from) {
                int[] last = corners.get(corners.size() - 1);
                if (last[0] != xs[n.xi] || last[1] != zs[n.zi]) corners.add(new int[]{xs[n.xi], zs[n.zi]});
            }
            java.util.Collections.reverse(corners);
            found = new Way(at.start, corners, j, cost);
        }
        int count = alongX ? xs.length : zs.length;
        for (int k = (alongX ? at.xi : at.zi) + step; k >= 0 && k < count; k += step) {
            int nx = alongX ? xs[k] : x, nz = alongX ? z : zs[k];
            int len = Math.abs(nx - x) + Math.abs(nz - z);
            if (len < least) continue;
            double cost = at.cost + len + TURN;
            if (across > 0 && at.from == null && crowdedOut(x, z, alongX, step, len)) cost += CROWDED;
            if (found != null && found.cost <= cost) break;
            int xi = alongX ? k : at.xi, zi = alongX ? at.zi : k, slot = zi * xs.length + xi;
            if (best[alongX ? 1 : 0][slot] <= cost) continue;
            double all = cost + HASTE * toGo(nx, nz);
            if (found != null && found.cost <= all) continue;
            // the slowest question comes last; what shuts the way here shuts it for every place further on too
            if (!clear(spans, alongX ? x : z, alongX ? nx : nz) || !beside(x, z, nx, nz, -1)) break;
            best[alongX ? 1 : 0][slot] = cost;
            open.add(new Node(xi, zi, alongX, cost, all, at, at.start));
        }
        return found;
    }
}
