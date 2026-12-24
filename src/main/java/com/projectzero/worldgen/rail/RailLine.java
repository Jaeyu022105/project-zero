package com.projectzero.worldgen.rail;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.ArrayList;
import java.util.List;

/**
 * One overland line between two town-edge portals (DESIGN-DOCUMENT §16f): a straight leg, one wide quarter curve,
 * a second straight leg, so the rails are straight track almost everywhere. The track height along it is worked out
 * once from the noise terrain (smoothed, at most one block up or down every {@value #GRADE} blocks, level through
 * the curve) and cached, so every chunk the line crosses builds the same bed.
 */
public final class RailLine {
    public static final int CURVE_R = 40;
    public static final int GRADE = 12;
    /** Blocks at each end that run level into the portal hill. */
    public static final int PORTAL_LEN = 10;

    public final RailNetwork.Town from, to;
    /** Centre line, in order from the child town's portal to the parent's. */
    final int[] cx, cz;
    /** Step direction at each centre cell, as (dx, dz) of the leg it belongs to. */
    final int[] dirX, dirZ;
    final int arcStart, arcEnd;   // centre indices of the curve (arcStart > arcEnd when there is none)
    /** The two rails: cells with the centre index they belong to. */
    final List<int[]> railA = new ArrayList<>(), railB = new ArrayList<>();
    final int minX, minZ, maxX, maxZ;
    private volatile int[] heights;
    /**
     * The parent town's own line out that this line runs into (null when it ends at a portal on the parent's
     * edge): its last cell lies on that line's first straight at {@link #joinIndex}, where it meets it on a curve,
     * and trains carry on along that line's track into the parent's station.
     */
    public final RailLine joins;
    public final int joinIndex;

    private RailLine(RailNetwork.Town from, RailNetwork.Town to, List<int[]> centre, int arcStart, int arcEnd,
                     List<int[]> a, List<int[]> b) {
        this(from, to, centre, arcStart, arcEnd, a, b, null, -1);
    }

    private RailLine(RailNetwork.Town from, RailNetwork.Town to, List<int[]> centre, int arcStart, int arcEnd,
                     List<int[]> a, List<int[]> b, RailLine joins, int joinIndex) {
        this.from = from;
        this.to = to;
        this.joins = joins;
        this.joinIndex = joinIndex;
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
        this.arcStart = arcStart;
        this.arcEnd = arcEnd;
        railA.addAll(a);
        railB.addAll(b);
    }

    public int length() {
        return cx.length;
    }

    /** Centre cell {@code i} of the line (from the child town's portal to the parent's). */
    public int centreX(int i) { return cx[i]; }

    public int centreZ(int i) { return cz[i]; }

    /** Step direction of the leg cell {@code i} belongs to. */
    public int dirX(int i) { return dirX[i]; }

    public int dirZ(int i) { return dirZ[i]; }

    /**
     * Cells from the child town's end that stay straight and level for its station (owner pick 2026-12-22: the
     * station sits on the line). The town plan puts a "_line" station lot right behind cell 0, its tracks running
     * on into the line, and station trains are drawn out along these cells (StationTemplate LINE_RUN, 160).
     */
    public static final int STATION_RUN = 172;

    /** Cells before the curve (the whole line when it runs straight). */
    public int firstLegLength() {
        return arcStart <= arcEnd ? arcStart : cx.length;
    }

    /**
     * True when the child town's station stands on this line: the line leaves it straight for at least
     * {@link #STATION_RUN} cells, with no portal mound at that end (a Tier 4 capital has no line out).
     */
    public boolean stationStart() {
        return from.tier() <= 3 && firstLegLength() >= STATION_RUN + 8;
    }

    /** True when this line runs into the parent's own line out instead of ending at a portal (see {@link #joins}). */
    public boolean joinsLine() {
        return joins != null;
    }

    public boolean touches(int x0, int z0, int x1, int z1) {
        return cx.length > 0 && maxX >= x0 && minX <= x1 && maxZ >= z0 && minZ <= z1;
    }

    // ------------------------------------------------------------------ the route

    static RailLine between(RailNetwork.Town child, RailNetwork.Town parent) {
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
        int sx = Integer.signum(qx - px), sz = Integer.signum(qz - pz);
        if (sx == 0) sx = 1;
        if (sz == 0) sz = 1;

        List<int[]> centre = new ArrayList<>();
        List<int[]> ra = new ArrayList<>(), rb = new ArrayList<>();
        int arcStart = 1, arcEnd = 0;
        boolean arc = xFirst ? qz != pz : qx != px;
        if (xFirst) {
            int endX = arc ? qx - sx * R : qx;
            for (int x = px; x != endX + sx; x += sx) addLeg(centre, ra, rb, x, pz, sx, 0, 0, -sz, 0, sz);
            if (arc) {
                int ccx = qx - sx * R, ccz = pz + sz * R;
                arcStart = centre.size();
                addArc(centre, ra, rb, ccx, ccz, R, 0, -sz, sx, 0);
                arcEnd = centre.size() - 1;
                for (int z = pz + sz * R + sz; z != qz + sz; z += sz) addLeg(centre, ra, rb, qx, z, 0, sz, sx, 0, -sx, 0);
            }
        } else {
            int endZ = arc ? qz - sz * R : qz;
            for (int z = pz; z != endZ + sz; z += sz) addLeg(centre, ra, rb, px, z, 0, sz, -sx, 0, sx, 0);
            if (arc) {
                int ccx = px + sx * R, ccz = qz - sz * R;
                arcStart = centre.size();
                addArc(centre, ra, rb, ccx, ccz, R, -sx, 0, 0, sz);
                arcEnd = centre.size() - 1;
                for (int x = px + sx * R + sx; x != qx + sx; x += sx) addLeg(centre, ra, rb, x, qz, sx, 0, 0, sz, 0, -sz);
            }
        }
        return new RailLine(child, parent, centre, arcStart, arcEnd, ra, rb);
    }

    /**
     * The line from a smaller town into its parent's line out (owner pick 2026-12-22: one station per town, on the
     * line): a straight leg from the child's edge across toward the parent line, then one quarter curve that meets
     * it head-on toward the parent, past the parent station's run out. Null when the child does not lie far enough
     * out along that line, or far enough to one side of it, for that shape.
     */
    static RailLine joining(RailNetwork.Town child, RailNetwork.Town parent, RailLine up) {
        if (!up.stationStart()) return null;
        int sx0 = up.cx[0], sz0 = up.cz[0];
        int dx = up.dirX[0], dz = up.dirZ[0];      // out of the parent along its line
        int ex = -dz, ez = dx;                       // across it
        int R = CURVE_R;
        long along = (long) (child.x() - sx0) * dx + (long) (child.z() - sz0) * dz;
        long side = (long) (child.x() - sx0) * ex + (long) (child.z() - sz0) * ez;
        int s = side >= 0 ? 1 : -1;
        long legLen = Math.abs(side) - child.radius() - R;
        long j = along - R;                          // where on the parent line the curve meets it
        if (legLen < 8 || j < STATION_RUN + 8 || j > up.firstLegLength() - 4) return null;
        int vx = -s * ex, vz = -s * ez;              // the leg runs back across toward the parent line
        int px = child.x() + vx * child.radius(), pz = child.z() + vz * child.radius();
        int jx = sx0 + dx * (int) j, jz = sz0 + dz * (int) j;
        int ccx = jx + s * ex * R, ccz = jz + s * ez * R;   // the curve's centre, beside the parent line
        List<int[]> centre = new ArrayList<>();
        List<int[]> ra = new ArrayList<>(), rb = new ArrayList<>();
        // the leg ends on the curve's start, R out along the parent line from the meeting point
        int lx = ccx + dx * R, lz = ccz + dz * R;
        int steps = Math.abs(lx - px) + Math.abs(lz - pz);
        for (int k = 0; k <= steps; k++) {
            addLeg(centre, ra, rb, px + vx * k, pz + vz * k, vx, vz, dx, dz, -dx, -dz);
        }
        int arcStart = centre.size();
        addArc(centre, ra, rb, ccx, ccz, R, dx, dz, -s * ex, -s * ez);
        int arcEnd = centre.size() - 1;
        if (centre.get(centre.size() - 1)[0] != jx || centre.get(centre.size() - 1)[1] != jz) return null;
        return new RailLine(child, parent, centre, arcStart, arcEnd, ra, rb, up, (int) j);
    }

    /** One straight-leg centre cell and its two rail cells (offset by (ax, az) and (bx, bz)). */
    private static void addLeg(List<int[]> centre, List<int[]> ra, List<int[]> rb, int x, int z, int dx, int dz,
                               int ax, int az, int bx, int bz) {
        int i = centre.size();
        centre.add(new int[]{x, z, dx, dz});
        ra.add(new int[]{x + ax, z + az, i});
        rb.add(new int[]{x + bx, z + bz, i});
    }

    /**
     * Quarter circle around (ccx, ccz) from the point at (a) to the point at (b) (unit axis vectors): the centre line
     * at radius r, the outer rail at r + 1 (rail A) and the inner one at r - 1 (rail B), all 4-connected.
     */
    private static void addArc(List<int[]> centre, List<int[]> ra, List<int[]> rb, int ccx, int ccz, int r,
                               int ax, int az, int bx, int bz) {
        List<int[]> c = arcCells(ccx, ccz, r, ax, az, bx, bz);
        int base = centre.size();
        for (int k = 1; k < c.size(); k++) {          // the first cell is the leg's last
            int[] p = c.get(k), q = c.get(k - 1);
            centre.add(new int[]{p[0], p[1], Integer.signum(p[0] - q[0]), Integer.signum(p[1] - q[1])});
        }
        int n = centre.size() - base;
        List<int[]> outer = arcCells(ccx, ccz, r + 1, ax, az, bx, bz);
        List<int[]> inner = arcCells(ccx, ccz, r - 1, ax, az, bx, bz);
        for (int k = 1; k < outer.size(); k++) {
            int idx = base + Math.min(n - 1, (int) Math.round((k / (double) (outer.size() - 1)) * (n - 1)));
            ra.add(new int[]{outer.get(k)[0], outer.get(k)[1], idx});
        }
        for (int k = 1; k < inner.size(); k++) {
            int idx = base + Math.min(n - 1, (int) Math.round((k / (double) (inner.size() - 1)) * (n - 1)));
            rb.add(new int[]{inner.get(k)[0], inner.get(k)[1], idx});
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
        int[] h = heights;
        if (h != null) return h;
        synchronized (this) {
            if (heights != null) return heights;
            heights = computeHeights(level);
            return heights;
        }
    }

    /**
     * Rail level at cell 0 (the child town's station end). For a station line this needs only the ground along
     * the station run, a couple of dozen noise samples, so the town planner can ask for it on the server thread:
     * working out the whole profile there (hundreds of samples, plus the parent line's when this one joins it)
     * held a fresh dedicated server's first tick past the 60 s watchdog (2026-12-22). Always equal to
     * {@code heights(level)[0]}.
     */
    public int startHeight(ServerLevel level) {
        int[] h = heights;
        if (h != null) return h[0];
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
    private int lotLevel(ServerLevel level) {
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
    /**
     * Ground target per centre cell, sampled every 8 cells and interpolated between. With {@code limit} >= 0 it
     * stops once every cell up to {@code limit} is known (those cells come out exactly as in the full run).
     */
    private double[] targets(ServerLevel level, int limit) {
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        int sea = gen.getSeaLevel();
        int n = cx.length;
        double[] target = new double[n];
        int step = 8;
        int prevI = -1;
        double prevV = 0;
        for (int i = 0; i < n; i += step) {
            double v = sample(gen, level, rs, sea, cx[i], cz[i]);
            target[i] = v;
            if (prevI >= 0) {
                for (int k = prevI + 1; k < i; k++) target[k] = prevV + (v - prevV) * (k - prevI) / (double) (i - prevI);
            }
            prevI = i;
            prevV = v;
            if (limit >= 0 && i >= limit) return target;
        }
        if (prevI < n - 1) {
            double v = sample(gen, level, rs, sea, cx[n - 1], cz[n - 1]);
            for (int k = prevI + 1; k < n; k++) target[k] = prevV + (v - prevV) * (k - prevI) / (double) (n - 1 - prevI);
        }
        return target;
    }

    private int[] computeHeights(ServerLevel level) {
        int n = cx.length;
        double[] target = targets(level, -1);
        // smooth: a wide moving average so the bed flows over the country instead of hugging every bump
        double[] sum = new double[n + 1];
        for (int i = 0; i < n; i++) sum[i + 1] = sum[i] + target[i];
        int w = 48;
        double[] smooth = new double[n];
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - w), b = Math.min(n - 1, i + w);
            smooth[i] = (sum[b + 1] - sum[a]) / (b - a + 1);
            smooth[i] = Math.max(smooth[i], target[i] - 6);    // never bury the line deep in a valley floor
        }
        int[] y = new int[n];
        y[0] = (int) Math.round(smooth[0]);
        boolean station = stationStart();
        int last = -GRADE;
        if (station) y[0] = lotLevel(level);
        for (int i = 1; i < n; i++) {
            int want = (int) Math.round(smooth[i]);
            boolean flat = (i >= arcStart && i <= arcEnd + 2) || i >= n - PORTAL_LEN || i <= PORTAL_LEN
                    || (station && i <= STATION_RUN);
            if (!flat && want != y[i - 1] && i - last >= GRADE) {
                y[i] = y[i - 1] + Integer.signum(want - y[i - 1]);
                last = i;
            } else {
                y[i] = y[i - 1];
            }
        }
        if (joins != null) {
            // the meeting point is at the parent line's height there: from that end back, climb or drop at the same
            // grade until the profile worked out from this end is met
            // where the curve runs on (or beside) the parent line's bed it takes that line's height cell by cell
            int[] up = joins.heights(level);
            int sx0 = joins.cx[0], sz0 = joins.cz[0], ldx = joins.dirX[0], ldz = joins.dirZ[0];
            int i0 = n;
            int keep = station ? STATION_RUN : -1;     // the station run keeps its level
            for (int i = n - 1; i > keep; i--) {
                int ox = cx[i] - sx0, oz = cz[i] - sz0;
                if (Math.abs(ox * -ldz + oz * ldx) > 6) break;
                y[i] = up[Math.max(0, Math.min(up.length - 1, ox * ldx + oz * ldz))];
                i0 = i;
            }
            if (i0 == n) y[n - 1] = up[Math.min(joinIndex, up.length - 1)];
            if (i0 == n) i0 = n - 1;
            int b = y[i0];
            int lastB = i0;
            for (int i = i0 - 1; i > keep; i--) {
                if (y[i] == b) break;
                boolean flat = (i >= arcStart && i <= arcEnd + 2) || i >= n - PORTAL_LEN;
                y[i] = b;
                if (!flat && lastB - i >= GRADE) {
                    b += Integer.signum((i > 0 ? y[i - 1] : b) - b);
                    lastB = i;
                }
            }
        }
        return y;
    }

    private static double sample(ChunkGenerator gen, ServerLevel level, RandomState rs, int sea, int x, int z) {
        int[] g = RailNetwork.noiseGround(gen, level, rs, x, z);
        int surface = g[0], floor = g[1];
        if (surface > floor + 1) return Math.max(surface + 3, sea + 3);   // water: bridge clear above it
        return surface;
    }
}
