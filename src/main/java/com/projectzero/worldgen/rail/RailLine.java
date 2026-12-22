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

    private RailLine(RailNetwork.Town from, RailNetwork.Town to, List<int[]> centre, int arcStart, int arcEnd,
                     List<int[]> a, List<int[]> b) {
        this.from = from;
        this.to = to;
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

    private int[] computeHeights(ServerLevel level) {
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
        }
        if (prevI < n - 1) {
            double v = sample(gen, level, rs, sea, cx[n - 1], cz[n - 1]);
            for (int k = prevI + 1; k < n; k++) target[k] = prevV + (v - prevV) * (k - prevI) / (double) (n - 1 - prevI);
        }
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
        int last = -GRADE;
        boolean station = stationStart();
        if (station) {
            // the station's level: the ground along its run out, so the lot and the line both sit on the land
            double s = 0;
            for (int i = 0; i < STATION_RUN; i += 4) s += target[i];
            y[0] = (int) Math.round(s / ((STATION_RUN + 3) / 4));
        }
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
        return y;
    }

    private static double sample(ChunkGenerator gen, ServerLevel level, RandomState rs, int sea, int x, int z) {
        int[] g = RailNetwork.noiseGround(gen, level, rs, x, z);
        int surface = g[0], floor = g[1];
        if (surface > floor + 1) return Math.max(surface + 3, sea + 3);   // water: bridge clear above it
        return surface;
    }
}
