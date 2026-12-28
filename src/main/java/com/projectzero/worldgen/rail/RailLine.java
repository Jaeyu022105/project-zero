package com.projectzero.worldgen.rail;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.ArrayList;
import java.util.List;

/**
 * One overland line out of a town (DESIGN-DOCUMENT §16f): straight legs joined by wide quarter curves, from the
 * town's station into the line out of the town it leads to ({@link RailRoute} picks the way). The track height along
 * it, and
 * the bridges and tunnels it needs, are worked out once from the noise terrain ({@link RailPlan}: at most one block
 * up or down every {@value #GRADE} blocks, level through the curve) and cached, so every chunk the line crosses
 * builds the same works.
 */
public final class RailLine {
    public static final int CURVE_R = 40;
    public static final int GRADE = 12;
    /** Blocks at each end that run level into the portal hill. */
    public static final int PORTAL_LEN = 10;

    public final RailNetwork.Town from, to;
    /** Centre line, in order from the child town's portal to the parent's. */
    public final int[] cx, cz;
    /** Step direction at each centre cell, as (dx, dz) of the leg it belongs to. */
    final int[] dirX, dirZ;
    private final List<Arc> arcs;
    /** The straight legs' own points: where the line begins, every corner its curves round off, and where it ends. */
    final List<int[]> corners;
    final int minX, minZ, maxX, maxZ;
    private volatile RailPlan plan;
    /**
     * The parent town's own line out that this line runs into (null when it ends at buffers or at a portal): its
     * last cell lies on a straight of that line at {@link #joinIndex}, where it meets it on a curve, and trains carry
     * on along that line's track into the parent's station.
     */
    public final RailLine joins;
    public final int joinIndex;

    /** A quarter curve: its cells (inclusive), its centre cell, and the way from there to where it begins and ends. */
    private record Arc(int start, int end, int x, int z, int ax, int az, int bx, int bz) {}

    private RailLine(RailNetwork.Town from, RailNetwork.Town to, List<int[]> centre, List<Arc> arcs, List<int[]> corners,
                     RailLine joins, int joinIndex) {
        this.from = from;
        this.to = to;
        this.joins = joins;
        this.joinIndex = joinIndex;
        this.arcs = List.copyOf(arcs);
        this.corners = List.copyOf(corners);
        int n = centre.size();
        cx = new int[n];
        cz = new int[n];
        dirX = new int[n];
        dirZ = new int[n];
        int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (int i = 0; i < n; i++) {
            cx[i] = centre.get(i)[0];
            cz[i] = centre.get(i)[1];
            dirX[i] = centre.get(i)[2];
            dirZ[i] = centre.get(i)[3];
            x0 = Math.min(x0, cx[i]);
            z0 = Math.min(z0, cz[i]);
            x1 = Math.max(x1, cx[i]);
            z1 = Math.max(z1, cz[i]);
        }
        minX = x0;
        minZ = z0;
        maxX = x1;
        maxZ = z1;
    }

    public int length() {
        return cx.length;
    }

    /** Centre cell {@code i} of the line (from the child town's portal to the parent's). */
    public int centreX(int i) { return cx[i]; }

    public int centreZ(int i) { return cz[i]; }

    private Arc arcAt(int i) {
        for (Arc a : arcs) if (i >= a.start && i <= a.end) return a;
        return null;
    }

    /** Whether cell {@code i} lies on a curve, or within {@code m} cells of one. */
    boolean curved(int i, int m) {
        return !straight(i - m, i + m);
    }

    /** Whether the line has no curve anywhere from cell {@code a} to cell {@code b}. */
    boolean straight(int a, int b) {
        for (Arc c : arcs) if (b >= c.start && a <= c.end) return false;
        return true;
    }

    /** The straight stretches, as first and last cell. */
    List<int[]> stretches() {
        List<int[]> out = new ArrayList<>();
        int a = 0;
        for (Arc c : arcs) {
            if (c.start > a) out.add(new int[]{a, c.start - 1});
            a = c.end + 1;
        }
        if (a < cx.length) out.add(new int[]{a, cx.length - 1});
        return out;
    }

    /** Whether cell {@code i} lies just past a curve, where the last of its bend still is. */
    boolean leavingCurve(int i) {
        for (Arc c : arcs) if (i > c.end && i <= c.end + 2) return true;
        return false;
    }

    /** The middle of the track at cell {@code i}, in block coordinates: on the curve itself, not the cells under it. */
    public double middleX(int i) {
        Arc a = arcAt(i);
        return a == null ? cx[i] + 0.5 : a.x + 0.5 + onArc(a, i) * (cx[i] - a.x);
    }

    public double middleZ(int i) {
        Arc a = arcAt(i);
        return a == null ? cz[i] + 0.5 : a.z + 0.5 + onArc(a, i) * (cz[i] - a.z);
    }

    private double onArc(Arc a, int i) {
        return CURVE_R / Math.max(1, Math.hypot(cx[i] - a.x, cz[i] - a.z));
    }

    /** Blocks of the parent's line that the points take up where this line runs into it. */
    static final int POINTS_LEN = 21;

    /** Whether this line comes in on the side (dx, dz) of the line it runs into. */
    boolean joinsFrom(int dx, int dz) {
        int n = cx.length - 1;
        Arc a = arcs.get(arcs.size() - 1);
        return (a.x - cx[n]) * dx + (a.z - cz[n]) * dz > 0;
    }

    /** How far the curve lies off the parent's line, {@code s} blocks past the tip of the points. */
    static double off(double s) {
        double q = Math.max(0, s - 0.5);
        return CURVE_R - Math.sqrt(CURVE_R * CURVE_R - q * q);
    }

    /**
     * The curves that begin before cell {@code cut}, each as closely spaced points {x, z, height}. The one that runs
     * into the parent's line stops short of the points it ends in.
     */
    List<List<double[]>> curves(double[] edges, int cut) {
        List<List<double[]>> all = new ArrayList<>();
        for (Arc c : arcs) {
            if (c.end >= cut) break;
            boolean last = joinsLine() && c == arcs.get(arcs.size() - 1);
            List<double[]> out = new ArrayList<>();
            double a0 = 0.5 / CURVE_R, a1 = Math.PI / 2;
            if (last) a1 -= Math.asin((POINTS_LEN - 0.5) / CURVE_R);
            int n = (int) Math.ceil((a1 - a0) * CURVE_R / 0.5);
            for (int k = 0; k <= n; k++) {
                double th = a0 + (a1 - a0) * k / n, at = c.start + (c.end + 1 - c.start) * th / (Math.PI / 2);
                int i = Math.min(c.end, (int) at);
                out.add(new double[]{c.x + 0.5 + CURVE_R * (c.ax * Math.cos(th) + c.bx * Math.sin(th)),
                        c.z + 0.5 + CURVE_R * (c.az * Math.cos(th) + c.bz * Math.sin(th)),
                        edges[i] + (edges[i + 1] - edges[i]) * (at - i)});
            }
            if (!last && c.end + 1 < cx.length) {            // the half block up to the next straight cell
                double[] e = out.get(out.size() - 1);
                out.add(new double[]{e[0] + dirX[c.end + 1] * 0.5, e[1] + dirZ[c.end + 1] * 0.5, e[2]});
            }
            all.add(out);
        }
        return all;
    }

    /** Step direction of the leg cell {@code i} belongs to. */
    public int dirX(int i) { return dirX[i]; }

    public int dirZ(int i) { return dirZ[i]; }

    /**
     * Cells from the child town's end that stay straight and level for its station (owner pick 2026-12-22: the
     * station sits on the line). The town plan puts a "_line" station lot right behind cell 0, its tracks running
     * on into the line, and station trains are drawn out along these cells (StationTemplate LINE_RUN, 160).
     */
    public static final int STATION_RUN = 172;

    /** Cells before the first curve (the whole line when it runs straight). */
    public int firstLegLength() {
        return arcs.isEmpty() ? cx.length : arcs.get(0).start;
    }

    /**
     * True when the child town's station stands on this line: the line leaves it straight for at least
     * {@link #STATION_RUN} cells, with no portal mound at that end.
     */
    public boolean stationStart() {
        return firstLegLength() >= STATION_RUN + 8;
    }

    /** True for the line out of a town that has nowhere further to go: it ends at buffers, and other lines run into it. */
    public boolean terminus() {
        return from.key().equals(to.key());
    }

    /** True when this line runs into the parent's own line out instead of ending at a portal (see {@link #joins}). */
    public boolean joinsLine() {
        return joins != null;
    }

    public boolean touches(int x0, int z0, int x1, int z1) {
        return cx.length > 0 && maxX >= x0 && minX <= x1 && maxZ >= z0 && minZ <= z1;
    }

    /** True when the centre line comes within {@code m} blocks of the chunk with this corner. */
    boolean near(int x0, int z0, int m) {
        if (!touches(x0 - m, z0 - m, x0 + 15 + m, z0 + 15 + m)) return false;
        for (int i = 0; i < cx.length; i++) {
            if (cx[i] >= x0 - m && cx[i] <= x0 + 15 + m && cz[i] >= z0 - m && cz[i] <= z0 + 15 + m) return true;
        }
        return false;
    }

    /** The stretches (first and last cell) that have to run underground, below something that stands on the ground. */
    final List<int[]> under = new ArrayList<>();

    /** Every way that was tried before this one was settled on: a new town on any of them may change the line. */
    final List<List<int[]>> tried = new ArrayList<>();

    /** The other towns' lines this one was kept off. */
    final List<RailLine> kept = new ArrayList<>();
    /** The towns this line goes by without calling at their own stations. */
    final List<RailNetwork.Town> passes = new ArrayList<>();

    /** Marks where the line runs beneath these; before anything asks for its heights. */
    void passUnder(List<RailRoute.Obstacle> others) {
        for (RailRoute.Obstacle o : others) {
            int a = -1, b = -1;
            for (int i = 0; i < cx.length; i++) {
                if (Math.hypot(cx[i] - o.x(), cz[i] - o.z()) > o.radius()) continue;
                if (a < 0) a = i;
                b = i;
            }
            if (a >= 0) under.add(new int[]{a, b});
        }
    }

    /** Rails this far apart in height leave room for a tunnel or a bridge between two lines. */
    static final int PASS = 13;

    /** Where this line comes within {@code m} blocks of another, as pairs of cells: its own and the other's nearest. */
    List<int[]> meeting(RailLine other, int m) {
        List<int[]> out = new ArrayList<>();
        if (!touches(other.minX - m, other.minZ - m, other.maxX + m, other.maxZ + m)) return out;
        for (int i = 0; i < cx.length; i++) {
            if (cx[i] < other.minX - m || cx[i] > other.maxX + m || cz[i] < other.minZ - m || cz[i] > other.maxZ + m) continue;
            int best = -1, bestD = m + 1;
            for (int k = 0; k < other.cx.length; k++) {
                int d = Math.max(Math.abs(cx[i] - other.cx[k]), Math.abs(cz[i] - other.cz[k]));
                if (d < bestD) {
                    bestD = d;
                    best = k;
                } else k += Math.max(0, (d - m) / 2 - 1);      // no nearer than that for so many cells
            }
            if (best >= 0) out.add(new int[]{i, best});
        }
        return out;
    }

    /** Where this line's track runs into that of another, neither well over nor well under it, or null. */
    int[] crosses(ServerLevel level, RailLine other) {
        for (int[] at : meeting(other, 5)) {
            if (Math.abs(heights(level)[at[0]] - other.heights(level)[at[1]]) < PASS - 3) return new int[]{cx[at[0]], cz[at[0]]};
        }
        return null;
    }

    // ------------------------------------------------------------------ the route

    /**
     * Lays a line from its first cell through {@code corners}, in straight legs with a quarter curve at each corner.
     * With {@code joins} the last corner lies on that line, and the curve there ends on it at {@code joinIndex};
     * otherwise the last point is where the line ends.
     */
    static RailLine through(RailNetwork.Town child, RailNetwork.Town parent, List<int[]> corners, RailLine joins, int joinIndex) {
        int R = CURVE_R, m = corners.size();
        List<int[]> centre = new ArrayList<>();
        List<Arc> arcs = new ArrayList<>();
        int[] at = corners.get(0);
        int ux = Integer.signum(corners.get(1)[0] - at[0]), uz = Integer.signum(corners.get(1)[1] - at[1]);
        int x = at[0], z = at[1];
        for (int c = 1; c < m; c++) {
            int[] p = corners.get(c);
            boolean bend = c < m - 1 || joins != null;
            int len = (p[0] - x) * ux + (p[1] - z) * uz - (bend ? R : 0);
            for (int k = 0; k <= len; k++) centre.add(new int[]{x + ux * k, z + uz * k, ux, uz});
            if (!bend) break;
            int vx, vz;
            if (c < m - 1) {
                vx = Integer.signum(corners.get(c + 1)[0] - p[0]);
                vz = Integer.signum(corners.get(c + 1)[1] - p[1]);
            } else {                                        // back along the parent's line, toward its station
                vx = -joins.dirX[joinIndex];
                vz = -joins.dirZ[joinIndex];
            }
            int ox = p[0] - ux * R + vx * R, oz = p[1] - uz * R + vz * R, from = centre.size();
            addArc(centre, ox, oz, R, -vx, -vz, ux, uz);
            arcs.add(new Arc(from, centre.size() - 1, ox, oz, -vx, -vz, ux, uz));
            x = p[0] + vx * (R + 1);
            z = p[1] + vz * (R + 1);
            ux = vx;
            uz = vz;
        }
        return new RailLine(child, parent, centre, arcs, corners, joins, joinIndex);
    }

    /** The plain way from edge to edge, ending in a hill at both: only for when {@link RailRoute} finds none. */
    static RailLine between(ServerLevel level, RailNetwork.Town child, RailNetwork.Town parent) {
        double dx = parent.x() - child.x(), dz = parent.z() - child.z();
        double d = Math.max(1.0, Math.hypot(dx, dz));
        int px = (int) Math.round(child.x() + dx / d * child.radius());
        int pz = (int) Math.round(child.z() + dz / d * child.radius());
        int qx = (int) Math.round(parent.x() - dx / d * parent.radius());
        int qz = (int) Math.round(parent.z() - dz / d * parent.radius());
        boolean xFirst = Math.abs(qx - px) >= Math.abs(qz - pz);
        int R = CURVE_R;
        // too little sideways offset for a curve: run straight, the parent's portal slides along its edge
        if (xFirst && Math.abs(qz - pz) < 2 * R + 4) qz = pz;
        if (!xFirst && Math.abs(qx - px) < 2 * R + 4) qx = px;
        List<int[]> corners = new ArrayList<>(List.of(new int[]{px, pz}));
        if (qx != px && qz != pz) corners.add(xFirst ? new int[]{qx, pz} : new int[]{px, qz});
        corners.add(new int[]{qx, qz});
        return through(child, parent, corners, null, -1);
    }

    /** How far from the middle of a round town its edge lies, {@code off} blocks to one side. */
    static int chord(int radius, int off) {
        return (int) Math.sqrt(Math.max(0, (double) radius * radius - (double) off * off));
    }

    /**
     * How far back toward the town a line that would leave it at (px, pz) begins, so that the station behind its
     * first cell stands on land: a town on a coast or a lake often looks out over the water the line crosses, and its
     * station was put somewhere else, off the line (owner playtest 2026-12-24). 0 where it is dry already, and never
     * so far that the station would stand on the market square. Second, the share of the station's ground in water.
     */
    static double[] inland(ServerLevel level, RailNetwork.Town town, int px, int pz, int dx, int dz) {
        com.projectzero.transport.StationTemplate tpl = com.projectzero.transport.StationTemplate.get(
                com.projectzero.transport.StationTemplate.idFor(com.projectzero.worldgen.continent.Continent.orFirst(level), town.tier(), town.tier() > 1)
                        + com.projectzero.transport.StationTemplate.LINE_SUFFIX);
        if (tpl == null || tpl.lineEnd == null) return new double[2];
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        int middle = tpl.lineEnd[1] + 2, square = 22 + 4 * town.tier(), best = 0;
        double driest = 2;
        // big stations on fewer spots, in longer steps: every spot costs a look at the noise
        int step = town.tier() >= 3 ? 24 : 8, acrossX = Math.max(8, tpl.width / 9), acrossZ = Math.max(7, tpl.depth / 7);
        for (int in = 0; in <= town.radius(); in += step) {
            int samples = 0, wet = 0;
            boolean onSquare = false;
            for (int a = 1; a <= tpl.width; a += acrossX) {
                for (int k = 2; k < tpl.depth; k += acrossZ) {
                    // local +x runs back against the line, local +z to the right of that
                    int x = px - dx * (in + a) + dz * (k - middle), z = pz - dz * (in + a) - dx * (k - middle);
                    onSquare |= Math.abs(x - town.x()) < square && Math.abs(z - town.z()) < square;
                    int[] g = RailNetwork.noiseGround(gen, level, rs, x, z);
                    samples++;
                    if (g[0] > g[1] + 1) wet++;
                }
            }
            if (onSquare && in > 0) break;
            double share = wet / (double) samples;
            if (share <= 0.06) return new double[]{in, share};
            if (share < driest - 0.04) {
                driest = share;
                best = in;
            }
        }
        return new double[]{best, driest};
    }

    private static void addLeg(List<int[]> centre, int x, int z, int dx, int dz) {
        centre.add(new int[]{x, z, dx, dz});
    }

    /** Quarter circle around (ccx, ccz) from the point at (a) to the point at (b) (unit axis vectors), 4-connected. */
    private static void addArc(List<int[]> centre, int ccx, int ccz, int r, int ax, int az, int bx, int bz) {
        List<int[]> c = arcCells(ccx, ccz, r, ax, az, bx, bz);
        for (int k = 1; k < c.size(); k++) {          // the first cell is the leg's last
            int[] p = c.get(k), q = c.get(k - 1);
            centre.add(new int[]{p[0], p[1], Integer.signum(p[0] - q[0]), Integer.signum(p[1] - q[1])});
        }
    }

    static List<int[]> arcCells(int ccx, int ccz, int r, int ax, int az, int bx, int bz) {
        List<int[]> out = new ArrayList<>();
        int steps = Math.max(8, r * 8);
        for (int s = 0; s <= steps; s++) {
            double th = (Math.PI / 2.0) * s / steps;
            double fx = ccx + r * (ax * Math.cos(th) + bx * Math.sin(th));
            double fz = ccz + r * (az * Math.cos(th) + bz * Math.sin(th));
            int x = (int) Math.round(fx), z = (int) Math.round(fz);
            if (!out.isEmpty()) {
                int[] last = out.get(out.size() - 1);
                if (last[0] == x && last[1] == z) continue;
                if (last[0] != x && last[1] != z) {
                    // keep it 4-connected: take whichever corner lies closer to the circle
                    double e1 = Math.abs(Math.hypot(last[0] - ccx, z - ccz) - r);
                    double e2 = Math.abs(Math.hypot(x - ccx, last[1] - ccz) - r);
                    out.add(e1 <= e2 ? new int[]{last[0], z} : new int[]{x, last[1]});
                }
            }
            out.add(new int[]{x, z});
        }
        return out;
    }

    // ------------------------------------------------------------------ the track height

    /** Rail level (y of the rail block) at each centre cell. */
    public int[] heights(ServerLevel level) {
        return plan(level).y;
    }

    private final java.util.concurrent.atomic.AtomicBoolean asked = new java.util.concurrent.atomic.AtomicBoolean();

    /**
     * Whether the levels and stopovers are worked out; if not, a background thread starts on them. For the server
     * thread: a long line takes seconds, and the game stood still for them when a train came near a branch.
     */
    public boolean readyOrAsk(ServerLevel level) {
        if (plan != null) return true;
        if (asked.compareAndSet(false, true)) {
            java.util.concurrent.CompletableFuture.runAsync(() -> plan(level), RailNetwork.planner()).exceptionally(ex -> {
                com.projectzero.ProjectZero.LOGGER.warn("The line from {}, {} could not be worked out", from.x(), from.z(), ex);
                return null;
            });
        }
        return false;
    }

    /** The stopovers on this line, in order from its own town. */
    public List<RailHalt> halts(ServerLevel level) {
        return plan(level).halts;
    }

    /** The same as far as they are worked out: none before that, which takes seconds on a long line. */
    List<RailHalt> haltsIfReady() {
        RailPlan p = plan;
        return p == null ? List.of() : p.halts;
    }

    /** The line's levels, bridges and tunnels, worked out once. */
    RailPlan plan(ServerLevel level) {
        RailPlan p = plan;
        if (p != null) return p;
        synchronized (this) {
            if (plan == null) plan = new RailPlan(this, level);
            return plan;
        }
    }

    /** The bridges as {first cell, last cell, deepest drop under the rails}, for the far view. Works the line out if need be. */
    public List<int[]> bridges(ServerLevel level) {
        return bridges(plan(level));
    }

    /** The same as far as they are worked out: none before that. */
    public List<int[]> bridgesIfReady() {
        RailPlan p = plan;
        return p == null ? List.of() : bridges(p);
    }

    private static List<int[]> bridges(RailPlan p) {
        List<int[]> out = new ArrayList<>();
        for (RailPlan.Section s : p.sections) if (s.kind == RailPlan.BRIDGE) out.add(new int[]{s.start, s.end, s.drop});
        return out;
    }

    /** One bridge, tunnel or stretch of open line, for the survey command. */
    public record Works(String kind, int x, int y, int z, int endX, int endZ, int length, int drop) {}

    /** The bridges and tunnels of the line, in order from the child town, with the middle of each. */
    public List<Works> works(ServerLevel level) {
        List<Works> out = new ArrayList<>();
        RailPlan p = plan(level);
        for (RailPlan.Section s : p.sections) {
            String kind = switch (s.kind) {
                case RailPlan.TUNNEL -> "tunnel";
                case RailPlan.BRIDGE -> new String[]{"", "stone arches", "steel truss", "timber trestle", "suspension bridge", "concrete viaduct"}[s.type]
                        + (s.water ? " over water" : "");
                case RailPlan.TUBE -> "undersea tube";
                case RailPlan.PORTAL -> "town portal";
                default -> "open line";
            };
            int m = (s.start + s.end) / 2;
            out.add(new Works(kind, cx[m], p.y[m], cz[m], cx[s.end], cz[s.end], s.length(), s.drop));
        }
        return out;
    }

    /**
     * Rail level at cell 0 (the child town's station end). For a station line this needs only the ground along
     * the station run, a couple of dozen noise samples, so the town planner can ask for it on the server thread:
     * working out the whole profile there (hundreds of samples, plus the parent line's when this one joins it)
     * held a fresh dedicated server's first tick past the 60 s watchdog (2026-12-22). Always equal to
     * {@code heights(level)[0]}.
     */
    public int startHeight(ServerLevel level) {
        RailPlan p = plan;
        if (p != null) return p.y[0];
        if (!stationStart()) return heights(level)[0];
        return lotLevel(level);
    }

    private volatile Integer lotLevel;

    /**
     * The station's level: the ground where its lot stands, behind cell 0 toward the town (the town plan sets the
     * "_line" lot there), so the station sits on the land by the town. Taken over the whole run out it put a
     * mountain town's halt 80 blocks above it; at cell 0 alone, the top of the ridge the line leaves over
     * (2026-12-24). The level run out then cuts, tunnels or bridges on as the country needs.
     */
    int lotLevel(ServerLevel level) {
        Integer v = lotLevel;
        if (v != null) return v;
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        int sea = gen.getSeaLevel();
        double s = 0;
        int k = 0;
        for (int b = 2; b <= 58; b += 8, k++) s += sample(gen, level, rs, sea, cx[0] - dirX[0] * b, cz[0] - dirZ[0] * b);
        int y = (int) Math.round(s / k);
        lotLevel = y;
        return y;
    }

    private static double sample(ChunkGenerator gen, ServerLevel level, RandomState rs, int sea, int x, int z) {
        int[] g = RailNetwork.noiseGround(gen, level, rs, x, z);
        int surface = g[0], floor = g[1];
        if (surface > floor + 1) return Math.max(surface + 3, sea + 3);   // water: bridge clear above it
        return surface;
    }
}
