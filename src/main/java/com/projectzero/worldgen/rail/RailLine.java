package com.projectzero.worldgen.rail;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.ArrayList;
import java.util.List;

/**
 * One overland line between two town-edge portals (DESIGN-DOCUMENT §16f): a straight leg, one wide quarter curve,
 * a second straight leg, so the rails are straight track almost everywhere. The track height along it, and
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
    final int[] cx, cz;
    /** Step direction at each centre cell, as (dx, dz) of the leg it belongs to. */
    final int[] dirX, dirZ;
    final int arcStart, arcEnd;   // centre indices of the curve (arcStart > arcEnd when there is none)
    final int minX, minZ, maxX, maxZ;
    private volatile RailPlan plan;
    /**
     * The parent town's own line out that this line runs into (null when it ends at a portal on the parent's
     * edge): its last cell lies on that line's first straight at {@link #joinIndex}, where it meets it on a curve,
     * and trains carry on along that line's track into the parent's station.
     */
    public final RailLine joins;
    public final int joinIndex;

    private RailLine(RailNetwork.Town from, RailNetwork.Town to, List<int[]> centre, int arcStart, int arcEnd) {
        this(from, to, centre, arcStart, arcEnd, null, -1);
    }

    private RailLine(RailNetwork.Town from, RailNetwork.Town to, List<int[]> centre, int arcStart, int arcEnd,
                     RailLine joins, int joinIndex) {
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
    }

    public int length() {
        return cx.length;
    }

    /** Centre cell {@code i} of the line (from the child town's portal to the parent's). */
    public int centreX(int i) { return cx[i]; }

    public int centreZ(int i) { return cz[i]; }

    /** The curve's own centre (block coordinates), and the way from it to where the curve begins and ends. */
    private double arcX, arcZ;
    private int[] arcFrom = {0, 0}, arcTo = {0, 0};

    private RailLine arc(int ccx, int ccz, int ax, int az, int bx, int bz) {
        arcX = ccx + 0.5;
        arcZ = ccz + 0.5;
        arcFrom = new int[]{ax, az};
        arcTo = new int[]{bx, bz};
        return this;
    }

    /** The middle of the track at cell {@code i}, in block coordinates: on the curve itself, not the cells under it. */
    public double middleX(int i) {
        return arcX == 0 && arcZ == 0 || i < arcStart || i > arcEnd ? cx[i] + 0.5 : arcX + onArc(i) * (cx[i] + 0.5 - arcX);
    }

    public double middleZ(int i) {
        return arcX == 0 && arcZ == 0 || i < arcStart || i > arcEnd ? cz[i] + 0.5 : arcZ + onArc(i) * (cz[i] + 0.5 - arcZ);
    }

    private double onArc(int i) {
        return CURVE_R / Math.max(1, Math.hypot(cx[i] + 0.5 - arcX, cz[i] + 0.5 - arcZ));
    }

    /** Blocks of the parent's line that the points take up where this line runs into it. */
    static final int POINTS_LEN = 21;

    /** Whether this line comes in on the side (dx, dz) of the line it runs into. */
    boolean joinsFrom(int dx, int dz) {
        int n = cx.length - 1;
        return (arcX - 0.5 - cx[n]) * dx + (arcZ - 0.5 - cz[n]) * dz > 0;
    }

    /** How far the curve lies off the parent's line, {@code s} blocks past the tip of the points. */
    static double off(double s) {
        double q = Math.max(0, s - 0.5);
        return CURVE_R - Math.sqrt(CURVE_R * CURVE_R - q * q);
    }

    /** The curve as closely spaced points {x, z, height}, short of the points it ends in; empty when there is none. */
    List<double[]> curve(double[] edges) {
        List<double[]> out = new ArrayList<>();
        if (arcStart > arcEnd) return out;
        double a0 = 0.5 / CURVE_R, a1 = Math.PI / 2;
        if (joinsLine()) a1 -= Math.asin((POINTS_LEN - 0.5) / CURVE_R);
        int n = (int) Math.ceil((a1 - a0) * CURVE_R / 0.5);
        for (int k = 0; k <= n; k++) {
            double th = a0 + (a1 - a0) * k / n, at = arcStart + (arcEnd + 1 - arcStart) * th / (Math.PI / 2);
            int i = Math.min(arcEnd, (int) at);
            out.add(new double[]{arcX + CURVE_R * (arcFrom[0] * Math.cos(th) + arcTo[0] * Math.sin(th)),
                    arcZ + CURVE_R * (arcFrom[1] * Math.cos(th) + arcTo[1] * Math.sin(th)),
                    edges[i] + (edges[i + 1] - edges[i]) * (at - i)});
        }
        if (!joinsLine() && arcEnd + 1 < cx.length) {       // the half block up to the next straight cell
            double[] e = out.get(out.size() - 1);
            out.add(new double[]{e[0] + dirX[arcEnd + 1] * 0.5, e[1] + dirZ[arcEnd + 1] * 0.5, e[2]});
        }
        return out;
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

    /** True when the centre line comes within {@code m} blocks of the chunk with this corner. */
    boolean near(int x0, int z0, int m) {
        if (!touches(x0 - m, z0 - m, x0 + 15 + m, z0 + 15 + m)) return false;
        for (int i = 0; i < cx.length; i++) {
            if (cx[i] >= x0 - m && cx[i] <= x0 + 15 + m && cz[i] >= z0 - m && cz[i] <= z0 + 15 + m) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ the route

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
        int sx = Integer.signum(qx - px), sz = Integer.signum(qz - pz);
        if (sx == 0) sx = 1;
        if (sz == 0) sz = 1;

        List<int[]> centre = new ArrayList<>();
        int arcStart = 1, arcEnd = 0;
        boolean arc = xFirst ? qz != pz : qx != px;
        if (child.tier() <= 3 && (xFirst ? Math.abs(qx - px) : Math.abs(qz - pz)) >= STATION_RUN + 8 + (arc ? R : 0)) {
            int in = inland(level, child, px, pz, xFirst ? sx : 0, xFirst ? 0 : sz);
            if (xFirst) px -= sx * in;
            else pz -= sz * in;
        }
        int[] round = null;
        if (xFirst) {
            int endX = arc ? qx - sx * R : qx;
            for (int x = px; x != endX + sx; x += sx) addLeg(centre, x, pz, sx, 0);
            if (arc) {
                int ccx = qx - sx * R, ccz = pz + sz * R;
                arcStart = centre.size();
                addArc(centre, ccx, ccz, R, 0, -sz, sx, 0);
                round = new int[]{ccx, ccz, 0, -sz, sx, 0};
                arcEnd = centre.size() - 1;
                for (int z = pz + sz * R + sz; z != qz + sz; z += sz) addLeg(centre, qx, z, 0, sz);
            }
        } else {
            int endZ = arc ? qz - sz * R : qz;
            for (int z = pz; z != endZ + sz; z += sz) addLeg(centre, px, z, 0, sz);
            if (arc) {
                int ccx = px + sx * R, ccz = qz - sz * R;
                arcStart = centre.size();
                addArc(centre, ccx, ccz, R, -sx, 0, 0, sz);
                round = new int[]{ccx, ccz, -sx, 0, 0, sz};
                arcEnd = centre.size() - 1;
                for (int x = px + sx * R + sx; x != qx + sx; x += sx) addLeg(centre, x, qz, sx, 0);
            }
        }
        RailLine line = new RailLine(child, parent, centre, arcStart, arcEnd);
        return round == null ? line : line.arc(round[0], round[1], round[2], round[3], round[4], round[5]);
    }

    /**
     * The line from a smaller town into its parent's line out (owner pick 2026-12-22: one station per town, on the
     * line): a straight leg from the child's edge across toward the parent line, then one quarter curve that meets
     * it head-on toward the parent, past the parent station's run out. Null when the child does not lie far enough
     * out along that line, or far enough to one side of it, for that shape.
     */
    static RailLine joining(ServerLevel level, RailNetwork.Town child, RailNetwork.Town parent, RailLine up) {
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
        if (legLen >= STATION_RUN + 8) {
            int in = inland(level, child, px, pz, vx, vz);
            px -= vx * in;
            pz -= vz * in;
        }
        int jx = sx0 + dx * (int) j, jz = sz0 + dz * (int) j;
        int ccx = jx + s * ex * R, ccz = jz + s * ez * R;   // the curve's centre, beside the parent line
        List<int[]> centre = new ArrayList<>();
        // the leg ends on the curve's start, R out along the parent line from the meeting point
        int lx = ccx + dx * R, lz = ccz + dz * R;
        int steps = Math.abs(lx - px) + Math.abs(lz - pz);
        for (int k = 0; k <= steps; k++) {
            addLeg(centre, px + vx * k, pz + vz * k, vx, vz);
        }
        int arcStart = centre.size();
        addArc(centre, ccx, ccz, R, dx, dz, -s * ex, -s * ez);
        int arcEnd = centre.size() - 1;
        if (centre.get(centre.size() - 1)[0] != jx || centre.get(centre.size() - 1)[1] != jz) return null;
        return new RailLine(child, parent, centre, arcStart, arcEnd, up, (int) j).arc(ccx, ccz, dx, dz, -s * ex, -s * ez);
    }

    /**
     * How far back toward the town a line that would leave it at (px, pz) begins, so that the station behind its
     * first cell stands on land: a town on a coast or a lake often looks out over the water the line crosses, and its
     * station was put somewhere else, off the line (owner playtest 2026-12-24). 0 where it is dry already, and never
     * so far that the station would stand on the market square.
     */
    private static int inland(ServerLevel level, RailNetwork.Town town, int px, int pz, int dx, int dz) {
        com.projectzero.transport.StationTemplate tpl = com.projectzero.transport.StationTemplate.get(
                com.projectzero.transport.StationTemplate.idFor(com.projectzero.worldgen.continent.Continent.orFirst(level), town.tier(), town.tier() > 1)
                        + com.projectzero.transport.StationTemplate.LINE_SUFFIX);
        if (tpl == null || tpl.lineEnd == null) return 0;
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        int middle = tpl.lineEnd[1] + 2, square = 22 + 4 * town.tier(), best = 0;
        double driest = 2;
        for (int in = 0; in <= town.radius(); in += 8) {
            int samples = 0, wet = 0;
            boolean onSquare = false;
            for (int a = 1; a <= tpl.width; a += 8) {
                for (int k = 2; k < tpl.depth; k += 7) {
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
            if (share <= 0.06) return in;
            if (share < driest - 0.04) {
                driest = share;
                best = in;
            }
        }
        return best;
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

    /** The line's levels, bridges and tunnels, worked out once. */
    RailPlan plan(ServerLevel level) {
        RailPlan p = plan;
        if (p != null) return p;
        synchronized (this) {
            if (plan == null) plan = new RailPlan(this, level);
            return plan;
        }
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
