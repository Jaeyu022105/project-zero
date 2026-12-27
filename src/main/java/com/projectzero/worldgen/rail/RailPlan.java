package com.projectzero.worldgen.rail;

import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * How one overland line crosses the country (DESIGN-DOCUMENT §16f): its rail level at every cell, and the works it
 * needs there, as whole sections with a start and an end (embankment, cutting, tunnel, bridge). Everything comes
 * from the line's own ground samples, once per line, so a chunk only looks its cells up and neighbouring chunks
 * always build the same bridge.
 *
 * <p>The level is worked out as an engineer would: it never climbs steeper than one block in {@link RailLine#GRADE},
 * so it passes under mountains instead of over them, bridges a narrow gorge at the height of its rims, stays well
 * clear of water, and in open country runs for long stretches on a viaduct ten blocks up (owner 2026-12-24: a view
 * from the train, and out of reach of mobs). Wide and deep water it goes under rather than over (owner 2026-12-26:
 * "underwater railways"): down a walled ramp on the shore, through the sea bed and on through the open water in a
 * tube of glass.
 */
final class RailPlan {
    static final byte FILL = 1, CUT = 2, TUNNEL = 3, BRIDGE = 4, PORTAL = 5, TUBE = 6;
    /** What a bridge section is built as. */
    static final byte ARCH = 1, TRUSS = 2, TRESTLE = 3, SUSPENSION = 4, CONCRETE = 5;

    /** Rail level above the water a bridge crosses: boats pass under. */
    private static final int OVER_WATER = 5;
    /** Rail level above the land on a raised stretch. */
    private static final int RAISED = 10;
    /** Highest the line runs above the floor of a wide valley (a narrow gorge is crossed at its rims instead). */
    private static final int VALLEY_MAX = 24;
    /** Valleys narrower than twice this are bridged from rim to rim. */
    private static final int GORGE = 56;
    /** Raised stretches: one every so many cells, this long at full height. */
    private static final int RAISED_EVERY = 1800, RAISED_LEN = 340;
    /** Rails under the grass where the line runs underground; cells it takes to get there; the shortest such stretch. */
    private static final int COVER = 12, RAMP = 160, SHORTEST_BURIED = 140;
    /** The longest way under open country without daylight, and how long the line stays up for a look round. */
    private static final int LONGEST_BURIED = 1200, LOOKOUT = 160;
    /** Stopovers: one about every so many cells, no nearer to a station or to where two lines meet than this. */
    private static final int HALT_EVERY = 2600, HALT_FROM_STATION = 1300, HALT_FROM_POINTS = 450;
    /**
     * Rails under the water's surface where the line dives, at most and at least: boats and the swell pass over the
     * roof, and in deep water it keeps lower, near the bed. And the least that hides a tube, roof and all.
     */
    private static final int DIVE = 14, DIVE_DEEP = 26, SUNK = 10;
    /** The narrowest water worth going under, the widest without coming up in between, and how deep half of it must be for a view. */
    private static final int DIVE_FROM = 110, DIVE_TO = 2200, DIVE_VIEW = 10, DIVE_CLEAR = 260;
    /** Cells it takes to come up out of deep water onto a bridge, by way of an island made for it. */
    private static final int SURFACING = 400;
    /** Ground this far above the rails is bored through, not dug open. */
    static final int BORE = 11;
    /** Rails this far above the ground stand on a bridge, not a bank. */
    static final int BANK = 6;

    /** A stretch of line built in one way, cells {@code start} to {@code end} inclusive. */
    static final class Section {
        final int start, end;
        final byte kind;
        byte type;
        /** Deepest drop under the rails, and whether any of it is water. */
        int drop;
        boolean water;
        /** Land (not another bridge section) at either end: where animals and monsters could walk on. */
        boolean landStart, landEnd;
        /** Open water at either end of a tunnel: it goes on there as a tube. */
        boolean tubeStart, tubeEnd;
        RailStyle style;

        Section(int start, int end, byte kind) {
            this.start = start;
            this.end = end;
            this.kind = kind;
        }

        int length() {
            return end - start + 1;
        }
    }

    final int[] y;
    /** Height of the track at the near edge of every cell, slopes and all (TrackShape). */
    final double[] edges;
    private final Section[] at;
    final List<Section> sections = new ArrayList<>();
    /** The stopovers on this line, in order. */
    List<RailHalt> halts = new ArrayList<>();
    /** Ground level (first free block) at each cell, as sampled: for tests and the survey command. */
    final double[] ground;

    Section section(int i) {
        return at[i];
    }

    /** Cells with water below them. */
    int overWater() {
        int out = 0;
        for (boolean w : water) if (w) out++;
        return out;
    }

    /** Cells where the line meets water neither well over it nor well under it: there should be none by a dive. */
    int awash() {
        int out = 0;
        for (int i = 0; i < n; i++) if (water[i] && ground[i] - y[i] > -2 && ground[i] - y[i] < SUNK && !isle(i) && !ramp[i]) out++;
        return out;
    }

    /** The first of those cells, for the survey: where it is, the line's level and the water's. */
    String awashAt() {
        for (int i = 0; i < n; i++) {
            if (water[i] && ground[i] - y[i] > -2 && ground[i] - y[i] < SUNK && !isle(i) && !ramp[i])
                return line.cx[i] + " " + y[i] + " " + line.cz[i] + " (cell " + i + " of " + n + ", water " + (int) ground[i] + ")";
        }
        return "";
    }

    // ------------------------------------------------------------------ working it out

    private final RailLine line;
    private final int n;
    private final ChunkGenerator gen;
    private final RandomState rs;
    private final ServerLevel level;
    private final boolean[] water;
    /** First free block over the bed of the water at each cell, or the ground where it is dry. */
    private final double[] bed;
    /** A stretch under water, first and last cell. Settled first, everything else keeps clear of it. */
    private static final class Dive {
        int a, b, tries;
        /** Whether that end lies out in the water, where the line comes up through an island of its own. */
        boolean isleA, isleB;

        Dive(int a, int b, boolean isleA, boolean isleB) {
            this.a = a;
            this.b = b;
            this.isleA = isleA;
            this.isleB = isleB;
        }
    }

    private final List<Dive> dives = new ArrayList<>();
    /** Cells of the ramps down to a dive that lie open to the sky, below the level of the water beside them. */
    private final boolean[] ramp;

    /** From this cell on the line shares the island (or shore ramp) that the line it joins comes up through. */
    private int joinIsle = Integer.MAX_VALUE;

    /** Whether the line runs down to a dive (or up from one) between walls here. */
    boolean ramp(int i) {
        return ramp[i];
    }

    /** Whether the line may meet the water's surface here: on an island made for it. */
    boolean isle(int i) {
        if (i >= joinIsle) return true;
        for (Dive d : dives) if (d.isleA && i < d.a && i >= d.a - SURFACING || d.isleB && i > d.b && i <= d.b + SURFACING) return true;
        return false;
    }

    RailPlan(RailLine line, ServerLevel level) {
        this.line = line;
        this.level = level;
        this.n = line.length();
        this.gen = level.getChunkSource().getGenerator();
        this.rs = level.getChunkSource().randomState();
        this.ground = new double[n];
        this.water = new boolean[n];
        this.bed = new double[n];
        this.ramp = new boolean[n];
        this.y = new int[n];
        this.at = new Section[n];
        for (int i = 0; i < n; i += 8) sample(i);
        if (n > 1) sample(n - 1);
        for (int a = 0; a < n - 1; a = Math.min(n - 1, a + 8)) between(a, Math.min(n - 1, a + 8));
        findDives();
        joinBelow();
        haltPlaces();
        levels();
        for (int k = 0; k < 60 && !dives.isEmpty() && amended(); k++) levels();
        shareIsle();
        edges = com.projectzero.transport.track.TrackShape.edges(y);
        sections();
        List<RailHalt> built = new ArrayList<>();
        for (RailHalt h : halts) {                        // only where the line did come out level and on the ground
            int lo = h.cell() - h.half() - 6, hi = h.cell() + h.half() + 6, level0 = y[h.cell()];
            boolean ok = true;
            for (int i = lo; i <= hi && ok; i++) ok = y[i] == level0 && at[i].kind == FILL && Math.abs(y[i] - ground[i]) <= 4;
            if (ok) built.add(new RailHalt(line, h.cell(), h.half(), h.side(), level0, h.name()));
        }
        halts = List.copyOf(built);
    }

    /** Picks the water to go under: wide, deep enough for a view, clear of other lines, and most of it but not all. */
    private void findDives() {
        for (int a = 0; a < n; a++) {
            if (!water[a]) continue;
            int b = a, wet = 0, deep = 0;
            for (int i = a, dry = 0; i < n && dry <= 40; i++) {     // spits and small islands are gone under as well
                if (water[i]) {
                    b = i;
                    dry = 0;
                    wet++;
                    if (ground[i] - bed[i] >= DIVE_VIEW) deep++;
                } else dry++;
            }
            int len = b - a + 1;
            // the widest water is worth seeing from the other side too
            int pick = (int) Math.floorMod((line.cx[a] * 341873128712L ^ line.cz[a] * 132897987541L) >> 5, 100L);
            boolean ok = len >= DIVE_FROM && deep * 2 >= wet && pick < 78;
            for (RailLine o : line.kept) {
                if (!ok) break;
                for (int[] m : line.meeting(o, 9)) {
                    // under another line's bridge is well enough, over its tunnel there is no room
                    ok &= m[0] < a - DIVE_CLEAR || m[0] > b + DIVE_CLEAR || o.heights(level)[m[1]] >= ground[a] - DIVE + RailLine.PASS;
                }
            }
            // the widest water is crossed by turns: below, up on an island, on over a bridge and down again
            int from = a;
            boolean isle = false;
            while (ok) {
                if (b - from <= DIVE_TO) {
                    if (b - from >= DIVE_FROM) dives.add(new Dive(from, b, isle, false));
                    break;
                }
                int to = from + 1100 + pick * 7;
                dives.add(new Dive(from, to, isle, true));
                from = to + 2 * SURFACING + 260 + pick * 3;
                isle = true;
            }
            a = b;
        }
    }

    /** Where the line this one runs into is under water already, this one has to be as well by then. */
    private void joinBelow() {
        if (line.joins == null) return;
        int w = n - 1;
        while (w > n - 80 && w > 0 && !water[w]) w--;
        if (!water[w] || line.joins.heights(level)[line.joinIndex] > ground[w] - SUNK) return;
        for (Dive d : dives) {
            if (d.b < w - 2 * SURFACING) continue;
            d.b = n - 1;
            d.isleB = false;
            return;
        }
        int a = w;
        while (a > 0 && water[a - 1] && w - a < 900) a--;
        dives.add(new Dive(a, n - 1, water[Math.max(0, a - 1)], false));
    }

    /** Joins a line just where that one goes down into the water or comes up: the last stretch lies in the same works. */
    private void shareIsle() {
        if (line.joins == null || !water[n - 1] || y[n - 1] >= ground[n - 1] + 2 || y[n - 1] <= ground[n - 1] - SUNK) return;
        int i = n - 1;
        while (i > 0 && i > n - SURFACING && water[i - 1] && y[i - 1] < ground[i - 1] + OVER_WATER) i--;
        joinIsle = i;
    }

    /** Whether any of the cells between comes within {@code m} of a dive. */
    private boolean diving(int a, int b, int m) {
        for (Dive d : dives) if (a <= d.b + m && b >= d.a - m) return true;
        return false;
    }

    /**
     * After the levels are worked out: where the line met water at its surface on the way down to a dive, that water is
     * gone under as well; where it could not get down in time (a station or another line too near) it goes down farther
     * out, through an island. A dive that leaves too little of is given up. True when the levels have to be worked out
     * again.
     */
    private boolean amended() {
        for (int i = 0; i < n; i++) {
            double under = ground[i] - y[i];
            if (!water[i] || under <= -2 || under >= SUNK || isle(i)) continue;
            for (Dive d : dives) {
                if (i < d.a - SURFACING - 20 || i > d.b + SURFACING + 20) continue;
                boolean before = i - d.a < d.b - i;
                int edge = before ? d.a : d.b, step = before ? -1 : 1, w = edge + step;
                while (w >= 0 && w < n && !water[w] && Math.abs(w - edge) < SURFACING) w += step;
                boolean more = !(before ? d.isleA : d.isleB) && w >= 0 && w < n && water[w] && Math.abs(ground[w] - ground[edge]) <= 3;
                if (more && d.tries < 5) {
                    while (w + step >= 0 && w + step < n && water[w + step]) w += step;
                    edge = w;
                } else {
                    edge = before ? Math.max(i, d.a) + 60 : Math.min(i, d.b) - 60;
                    while (edge > 0 && edge < n - 1 && !water[edge]) edge -= step;
                    if (before) d.isleA = true;
                    else d.isleB = true;
                }
                if (before) d.a = edge;
                else d.b = edge;
                if (++d.tries > 14 || d.b - d.a < 260 && (d.isleA || d.isleB)) dives.remove(d);
                return true;
            }
        }
        return false;
    }

    /** The most the rails may lie at on a dive. */
    private void sink(double[] roof) {
        if (dives.isEmpty()) return;
        double[] low = window(bed, 24, false), top = window(ground, 40, false);
        for (Dive d : dives) {
            for (int i = d.a; i <= d.b; i++) {
                double s = water[i] ? ground[i] : top[i];
                roof[i] = Math.min(roof[i], Math.max(s - DIVE_DEEP, Math.min(s - DIVE, low[i] + 4)));
            }
        }
    }

    /**
     * Picks where people can get off between two towns: in the open, on a level straight, clear of water and of other
     * lines, and by a town the line passes if there is one.
     */
    private void haltPlaces() {
        int half = line.from.tier() == 1 ? 17 : line.from.tier() == 2 ? 24 : 33, need = half + 10;
        int first = HALT_FROM_STATION, last = n - (line.joinsLine() ? HALT_FROM_POINTS : HALT_FROM_STATION);
        if (last - first < 40 || line.terminus()) return;
        boolean[] shut = new boolean[n];
        for (RailLine o : line.kept) for (int[] m : line.meeting(o, 24)) {
            for (int i = Math.max(0, m[0] - 280); i <= Math.min(n - 1, m[0] + 280); i++) shut[i] = true;
        }
        for (int[] u : line.under) for (int i = Math.max(0, u[0] - RAMP); i <= Math.min(n - 1, u[1] + RAMP); i++) shut[i] = true;
        for (Dive d : dives) for (int i = Math.max(0, d.a - SURFACING); i <= Math.min(n - 1, d.b + SURFACING); i++) shut[i] = true;
        // about where the line will run anyway: never up a mountain it would bore through
        double[] step = new double[n];
        java.util.Arrays.fill(step, 1.0 / RailLine.GRADE);
        double[] land = window(window(ground, GORGE, true), GORGE, false), low = envelope(land, step, false), high = envelope(land, step, true);
        int slots = Math.max(1, (last - first + HALT_EVERY / 2) / HALT_EVERY), room = (last - first) / slots;
        boolean temples = com.projectzero.worldgen.continent.Continent.orFirst(level).number() == 3;
        for (int s = 0; s < slots; s++) {
            int mid = first + s * room + room / 2, best = -1;
            double least = Double.MAX_VALUE;
            RailNetwork.Town by = null;
            for (int c = mid - room * 2 / 5; c <= mid + room * 2 / 5; c += 8) {
                if (c - need < first - 100 || c + need >= last + 60 || !line.straight(c - need, c + need)) continue;
                double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
                boolean ok = true;
                for (int i = c - need; i <= c + need && ok; i++) {
                    lo = Math.min(lo, ground[i]);
                    hi = Math.max(hi, ground[i]);
                    ok = !water[i] && !shut[i] && hi - lo <= 5;
                }
                if (!ok || Math.abs(hi - Math.min((low[c] + high[c]) / 2, low[c] + VALLEY_MAX)) > 20) continue;
                double cost = (hi - lo) * 60 + Math.abs(c - mid) * 0.2;
                RailNetwork.Town near = null;
                for (RailNetwork.Town t : line.passes) {
                    double d = Math.hypot(t.x() - line.cx[c], t.z() - line.cz[c]) - t.radius();
                    if (d < RailNetwork.PASSES && cost - 1500 + d < cost) {
                        near = t;
                        cost -= 1500 - d;
                    }
                }
                if (cost >= least) continue;
                least = cost;
                best = c;
                by = near;
            }
            if (best < 0) continue;
            int side = haltSide(best, half, by);
            if (side == 0) continue;
            double hi = -Double.MAX_VALUE;
            for (int i = best - half; i <= best + half; i++) hi = Math.max(hi, ground[i]);
            String name = by != null ? RailNetwork.nameOf(level, by) + " Road"
                    : RailHalt.nameAt(temples, line.cx[best], line.cz[best]);
            for (int other = 1; other < 9 && named(name); other++) {
                name = RailHalt.nameAt(temples, line.cx[best] + other, line.cz[best]);
            }
            halts.add(new RailHalt(line, best, half, side, (int) Math.round(hi), name));
        }
    }

    private boolean named(String name) {
        return halts.stream().anyMatch(h -> h.name().equals(name));
    }

    /** The side of the track with the more even ground, the one toward the town if there is one; 0 when neither will do. */
    private int haltSide(int c, int half, RailNetwork.@org.jetbrains.annotations.Nullable Town by) {
        int out = 0;
        double least = 6.5;
        for (int side = -1; side <= 1; side += 2) {
            double worst = 0;
            for (int u = -half; u <= half; u += half) {
                int[] g = RailNetwork.noiseGround(gen, level, rs, line.cx[c] - line.dirZ[c] * side * 8 + line.dirX[c] * u,
                        line.cz[c] + line.dirX[c] * side * 8 + line.dirZ[c] * u);
                worst = Math.max(worst, g[0] > g[1] + 1 ? 100 : Math.abs(g[0] - ground[c]));
            }
            if (by != null && (by.x() - line.cx[c]) * -line.dirZ[c] * side + (by.z() - line.cz[c]) * line.dirX[c] * side > 0) worst -= 1.5;
            if (worst < least) {
                least = worst;
                out = side;
            }
        }
        return out;
    }

    private boolean atHalt(int i, int m) {
        for (RailHalt h : halts) if (Math.abs(i - h.cell()) <= h.half() + 8 + m) return true;
        return false;
    }

    private void sample(int i) {
        int[] g = RailNetwork.noiseGround(gen, level, rs, line.cx[i], line.cz[i]);
        ground[i] = g[0];
        bed[i] = g[1];
        water[i] = g[0] > g[1] + 1;
    }

    private void between(int a, int b) {
        for (int i = a + 1; i < b; i++) {
            ground[i] = ground[a] + (ground[b] - ground[a]) * (i - a) / (double) (b - a);
            water[i] = i - a < b - i ? water[a] : water[b];
            bed[i] = bed[a] + (bed[b] - bed[a]) * (i - a) / (double) (b - a);
        }
    }

    /** Cells whose level may not change: curves (a rail cannot climb round a bend), stations and town portals. */
    private boolean flat(int i) {
        return atHalt(i, 0) || line.curved(i, 0) || line.leavingCurve(i) || i >= n - RailLine.PORTAL_LEN || i <= RailLine.PORTAL_LEN
                || (line.stationStart() && i <= RailLine.STATION_RUN);
    }

    private void levels() {
        double[] step = new double[n];                     // how much the level may change into cell i
        for (int i = 1; i < n; i++) step[i] = flat(i) ? 0 : 1.0 / RailLine.GRADE;
        // the two ends that are given: the station's level, and the parent line's where this one runs into it
        int from = 0, to = n - 1;
        Integer lot = null, meet = null;
        if (line.stationStart()) {
            lot = line.lotLevel(level);
            from = Math.min(n - 1, RailLine.STATION_RUN);
        }
        int[] joined = null;
        if (line.joins != null) {
            // where the curve runs on (or beside) the parent line's bed it takes that line's level cell by cell
            int[] up = line.joins.heights(level);
            joined = new int[n];
            int j = line.joinIndex, sx0 = line.joins.cx[j], sz0 = line.joins.cz[j], ldx = line.joins.dirX[j], ldz = line.joins.dirZ[j];
            for (int i = n - 1; i > from; i--) {
                int ox = line.cx[i] - sx0, oz = line.cz[i] - sz0;
                if (i < n - 1 && Math.abs(ox * -ldz + oz * ldx) > 6) break;
                joined[i] = up[Math.max(0, Math.min(up.length - 1, j + ox * ldx + oz * ldz))];
                to = i;
            }
            meet = joined[to];
        }
        if (lot != null && meet != null) {
            // a short line between two fixed levels climbs as steeply as it has to
            double room = 0;
            for (int i = from + 1; i <= to; i++) room += step[i];
            double need = Math.abs(lot - meet);
            if (room > 0 && need > room * 0.9) for (int i = 1; i < n; i++) step[i] *= need / (room * 0.9);
        }

        double[] land = window(window(ground, GORGE, true), GORGE, false);
        double[] low = envelope(land, step, false), high = envelope(land, step, true);
        double[] v = new double[n];
        for (int i = 0; i < n; i++) v[i] = Math.min((low[i] + high[i]) / 2, low[i] + VALLEY_MAX);
        double[] least = new double[n];
        java.util.Arrays.fill(least, -1000);
        for (int i = 0; i < n; i++) if (water[i] && !diving(i, i, 0) && !isle(i)) least[i] = ground[i] + OVER_WATER;
        for (RailHalt h : halts) for (int i = h.cell() - h.half() - 8; i <= h.cell() + h.half() + 8; i++) least[i] = h.y();
        raised(land, least);
        lookouts(land, v, least, from, to);
        double[] roof = buried(least, from, to);
        for (RailHalt h : halts) for (int i = h.cell() - h.half() - 8; i <= h.cell() + h.half() + 8; i++) roof[i] = Math.min(roof[i], h.y());
        sink(roof);
        double[] most = envelope(roof, step, false);
        for (int i = 0; i < n; i++) v[i] = Math.min(v[i], most[i]);
        least = envelope(least, step, true);
        for (int i = 0; i < n; i++) v[i] = Math.max(v[i], least[i]);
        for (RailLine o : line.kept) part(v, step, from, to, o);
        if (meet != null) toward(v, step, to, meet);
        if (lot != null) toward(v, step, from, lot);

        // whole blocks, one at a time, never two steps close together
        y[0] = lot != null ? lot : (int) Math.round(v[0]);
        double since = 1;
        for (int i = 1; i < n; i++) {
            y[i] = y[i - 1];
            since += step[i];
            if (step[i] > 0 && since >= 0.95 && Math.abs(v[i] - y[i]) > 0.7) {
                y[i] += (int) Math.signum(v[i] - y[i]);
                since = 0;
            }
        }
        if (joined != null) {
            for (int i = to; i < n; i++) y[i] = joined[i];
            // whatever is still missing is made up on the last open stretch
            int want = joined[to];
            for (int i = to - 1; i > from && y[i] != want; i--) {
                y[i] = want;
                if (step[i] > 0 && since(i) >= 6) want += Integer.signum(y[i - 1] - want);
            }
        }
    }

    /** Cells from {@code i} to the next change of level after it. */
    private int since(int i) {
        int k = 1;
        while (i + k < n && y[i + k] == y[i] && k < 12) k++;
        return k;
    }

    /** Raised stretches in open country, set by where the line runs, the first one soon after the station. */
    private void raised(double[] land, double[] least) {
        long h = (line.cx[0] * 341873128712L) ^ (line.cz[0] * 132897987541L);
        int first = (line.stationStart() ? RailLine.STATION_RUN + 130 : 160) + (int) Math.floorMod(h >> 7, 60L);
        for (int a = first; a + RAISED_LEN < n - 160; a += RAISED_EVERY) {
            double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
            for (int i = a; i < a + RAISED_LEN; i++) {
                lo = Math.min(lo, land[i]);
                hi = Math.max(hi, land[i]);
            }
            if (hi - lo > 26) continue;                    // hill country has its own bridges and tunnels
            boolean shut = diving(a, a + RAISED_LEN, 2 * RAMP);   // nor over a village the line passes below
            for (int[] u : line.under) shut |= u[0] < a + RAISED_LEN + RAMP && u[1] > a - RAMP;
            for (int i = a - RAMP; i < a + RAISED_LEN + RAMP; i += 20) shut |= atHalt(i, 0);
            if (shut) continue;
            for (int i = a; i < a + RAISED_LEN; i++) least[i] = Math.max(least[i], land[i] + RAISED);
        }
    }

    /**
     * Where a long way underground comes up on the way, in the lowest and flattest place near its middle: nearly two
     * minutes in the dark was dull (a test ride, 2026-12-25).
     */
    private void lookouts(double[] land, double[] v, double[] least, int from, int to) {
        for (int a = from; a <= to; a++) {
            if (least[a] >= -999) continue;
            int b = a;
            while (b < to && least[b + 1] < -999) b++;
            int run = b - a - 2 * RAMP, stops = Math.max(0, (run - 1) / LONGEST_BURIED), every = (b - a) / (stops + 1);
            for (int s = 1; s <= stops; s++) {
                int spot = -1;
                double best = Double.MAX_VALUE;
                for (int c = a + s * every - every / 4; c <= a + s * every + every / 4; c += 10) {
                    double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
                    for (int i = c; i < c + LOOKOUT; i++) {
                        lo = Math.min(lo, land[i]);
                        hi = Math.max(hi, land[i]);
                    }
                    boolean shut = hi - v[c + LOOKOUT / 2] > 24 || diving(c, c + LOOKOUT, 2 * RAMP);       // up a mountain
                    for (int[] u : line.under) shut |= u[0] < c + LOOKOUT + RAMP && u[1] > c - RAMP;
                    if (!shut && hi + (hi - lo) < best) {
                        best = hi + (hi - lo);
                        spot = c;
                    }
                }
                if (spot >= 0) for (int i = spot; i < spot + LOOKOUT; i++) least[i] = land[i] + 1;
            }
            a = b;
        }
    }

    /**
     * The most the line may lie at where it runs underground: everywhere but by its ends, over water and on the raised
     * stretches, wherever that leaves a tunnel worth having (owner 2026-12-25: "there should be more wild than tracks
     * can cover"). Just under the grass, so well above a subway's platforms, and never under a town (RailRoute).
     */
    private double[] buried(double[] least, int from, int to) {
        double[] most = new double[n], floor = window(ground, 6, false);
        java.util.Arrays.fill(most, 10000);
        int a = from + RAMP;
        for (int i = from; i <= to; i++) {
            if (i < to && least[i] < -999) continue;
            int b = i - RAMP;                              // open from here on: room to climb out before it
            if (b - a >= SHORTEST_BURIED) for (int k = a; k <= b; k++) most[k] = floor[k] - COVER;
            while (i < to && least[i] >= -999) i++;
            a = i + RAMP;
        }
        for (int[] u : line.under) for (int k = Math.max(from, u[0]); k <= Math.min(to, u[1]); k++) most[k] = floor[k] - COVER;
        return most;
    }

    /** Takes the line well under, or well over, each place where it has to cross one that was there before it. */
    private void part(double[] v, double[] step, int from, int to, RailLine other) {
        if (other == line.joins) return;
        List<int[]> cells = line.meeting(other, 9);
        for (int a = 0; a < cells.size(); ) {
            int b = a, lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
            while (b < cells.size() && cells.get(b)[0] - cells.get(a)[0] == b - a) {
                int y = other.heights(level)[cells.get(b++)[1]];
                lo = Math.min(lo, y);
                hi = Math.max(hi, y);
            }
            int first = cells.get(a)[0], last = cells.get(b - 1)[0];
            a = b;
            if (last <= from || first >= to) continue;
            double now = v[(first + last) / 2], under = lo - RailLine.PASS, over = hi + RailLine.PASS;
            boolean wet = false;
            for (int i = first; i <= last; i++) wet |= water[i];
            boolean dive = diving(first, last, DIVE_CLEAR);
            double at = !dive && (wet || over - now < now - under) ? over : under;
            if (at == over ? now >= over : now <= under) continue;
            toward(v, step, first, at);
            for (int i = first; i <= last; i++) v[i] = at;
            toward(v, step, last, at);
        }
    }

    /** Bends {@code v} so it meets {@code level} at cell {@code at} without climbing steeper than {@code step}. */
    private static void toward(double[] v, double[] step, int at, double level) {
        double room = 0;
        v[at] = level;
        for (int i = at + 1; i < v.length; i++) {
            room += step[i];
            v[i] = Math.max(level - room, Math.min(level + room, v[i]));
        }
        room = 0;
        for (int i = at - 1; i >= 0; i--) {
            room += step[i + 1];
            v[i] = Math.max(level - room, Math.min(level + room, v[i]));
        }
    }

    /** The lowest line over (or highest under) {@code s} that never changes faster than {@code step}. */
    private static double[] envelope(double[] s, double[] step, boolean over) {
        double[] e = s.clone();
        int n = e.length;
        for (int i = 1; i < n; i++) e[i] = over ? Math.max(e[i], e[i - 1] - step[i]) : Math.min(e[i], e[i - 1] + step[i]);
        for (int i = n - 2; i >= 0; i--) e[i] = over ? Math.max(e[i], e[i + 1] - step[i + 1]) : Math.min(e[i], e[i + 1] + step[i + 1]);
        return e;
    }

    /** Largest (or smallest) value within {@code r} cells of each cell. */
    private static double[] window(double[] s, int r, boolean largest) {
        int n = s.length;
        double[] out = new double[n];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        int next = 0;
        for (int i = 0; i < n; i++) {
            for (; next < n && next <= i + r; next++) {
                while (!q.isEmpty() && (largest ? s[q.peekLast()] <= s[next] : s[q.peekLast()] >= s[next])) q.pollLast();
                q.addLast(next);
            }
            while (q.peekFirst() < i - r) q.pollFirst();
            out[i] = s[q.peekFirst()];
        }
        return out;
    }

    // ------------------------------------------------------------------ the works

    private byte kind(int i) {
        if ((i < RailLine.PORTAL_LEN && !line.stationStart()) || (i >= n - RailLine.PORTAL_LEN && !line.joinsLine() && !line.terminus())) return PORTAL;
        double over = y[i] - ground[i];
        if (water[i] && -over >= SUNK) return TUBE;
        if (water[i] && over >= 2) return BRIDGE;
        if (over >= BANK) return BRIDGE;
        if (-over >= BORE) return TUNNEL;
        return over >= 0 ? FILL : CUT;
    }

    private void sections() {
        byte[] kinds = new byte[n];
        for (int i = 0; i < n; i++) kinds[i] = kind(i);
        // the ground is sampled every 8 cells: look closer where one kind of work turns into another
        boolean[] near = new boolean[n];
        for (int i = 1; i < n; i++) {
            if (kinds[i] == kinds[i - 1] || kinds[i] + kinds[i - 1] == FILL + CUT) continue;
            for (int k = Math.max(0, i - 8); k <= Math.min(n - 1, i + 8); k++) near[k] = true;
        }
        for (int i = 0; i < n; i += 2) if (near[i] && i % 8 != 0) sample(i);
        for (int i = 1; i < n - 1; i += 2) if (near[i] && near[i - 1] && near[i + 1]) between(i - 1, i + 1);
        for (int i = 0; i < n; i++) if (near[i]) kinds[i] = kind(i);

        // bank and cutting meet and part freely; bridges and tunnels are made whole
        close(kinds, TUNNEL, 14);
        // between the open water and the shore's own ramp it stays roofed as long as there is anything to roof it with
        for (int i = 1; i < n; i++) if (kinds[i] == CUT && roofed(kinds[i - 1]) && ground[i] - y[i] >= SUNK - 1 && nearTube(kinds, i)) kinds[i] = TUNNEL;
        for (int i = n - 2; i >= 0; i--) if (kinds[i] == CUT && roofed(kinds[i + 1]) && ground[i] - y[i] >= SUNK - 1 && nearTube(kinds, i)) kinds[i] = TUNNEL;
        // a tube never opens to the air by itself: its last cells are a tunnel with a portal
        byte[] was = kinds.clone();
        for (int i = 0; i < n; i++) {
            if (was[i] != TUBE) continue;
            for (int k = Math.max(0, i - 10); k <= Math.min(n - 1, i + 10); k++) if (!roofed(was[k])) kinds[i] = TUNNEL;
        }
        drop(kinds, TUNNEL, 18, CUT);
        close(kinds, BRIDGE, 18);
        drop(kinds, BRIDGE, 7, FILL);

        for (int a = 0; a < n; ) {
            int b = a;
            while (b + 1 < n && same(kinds[a], kinds[b + 1])) b++;
            if (kinds[a] == BRIDGE) bridge(a, b);
            else add(new Section(a, b, kinds[a] == CUT ? FILL : kinds[a]));
            a = b + 1;
        }
        for (Dive d : dives) {                             // the ramps, out to where the rails are clear of the water's level
            double s = ground[d.a];
            for (int i = d.a; i >= 0 && y[i] <= s + 1; i--) ramp[i] = kinds[i] == CUT || kinds[i] == FILL && water[i];
            for (int i = d.b; i < n && y[i] <= s + 1; i++) ramp[i] = kinds[i] == CUT || kinds[i] == FILL && water[i];
        }
        for (int i = Math.max(0, joinIsle); i < n; i++) if (y[i] <= ground[i] + 1) ramp[i] = kinds[i] == CUT || kinds[i] == FILL && water[i];
        for (int s = 0; s < sections.size(); s++) {
            Section e = sections.get(s);
            // a tunnel that comes out in open water has no portal there
            e.tubeStart = s > 0 && sections.get(s - 1).kind == TUBE;
            e.tubeEnd = s < sections.size() - 1 && sections.get(s + 1).kind == TUBE;
            e.landStart = e.start > 0 && (s == 0 || sections.get(s - 1).kind != BRIDGE);
            e.landEnd = e.end < n - 1 && (s == sections.size() - 1 || sections.get(s + 1).kind != BRIDGE);
        }
    }

    private static boolean roofed(byte kind) {
        return kind == TUNNEL || kind == TUBE;
    }

    private static boolean nearTube(byte[] kinds, int i) {
        for (int k = Math.max(0, i - 60); k <= Math.min(kinds.length - 1, i + 60); k++) if (kinds[k] == TUBE) return true;
        return false;
    }

    private static boolean same(byte a, byte b) {
        return a == b || a + b == FILL + CUT;
    }

    /** Joins two stretches of {@code kind} with less than {@code gap} open cells between them. */
    private void close(byte[] kinds, byte kind, int gap) {
        int last = -1;
        for (int i = 0; i < n; i++) {
            if (kinds[i] != kind) continue;
            if (last >= 0 && i - last > 1 && i - last <= gap) {
                boolean ok = true;
                for (int k = last + 1; k < i && ok; k++) {
                    double over = y[k] - ground[k];
                    ok = kinds[k] != PORTAL && (kind == TUNNEL ? over <= -4 : over >= 1);
                }
                if (ok) for (int k = last + 1; k < i; k++) kinds[k] = kind;
            }
            last = i;
        }
    }

    private void drop(byte[] kinds, byte kind, int shortest, byte into) {
        for (int a = 0; a < n; ) {
            int b = a;
            while (b + 1 < n && kinds[b + 1] == kinds[a]) b++;
            boolean leads = a > 0 && kinds[a - 1] == TUBE || b < n - 1 && kinds[b + 1] == TUBE;   // in and out of the water
            if (kinds[a] == kind && b - a + 1 < shortest && !leads) {
                boolean wet = false;
                for (int i = a; i <= b; i++) wet |= water[i];
                if (!wet) for (int i = a; i <= b; i++) kinds[i] = into;
            }
            a = b + 1;
        }
    }

    private void add(Section s) {
        for (int i = s.start; i <= s.end; i++) {
            at[i] = s;
            s.drop = Math.max(s.drop, (int) Math.ceil(y[i] - ground[i]));
            s.water |= water[i];
        }
        int m = (s.start + s.end) / 2;
        String biome = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(line.cx[m]), QuartPos.fromBlock((int) ground[m]),
                QuartPos.fromBlock(line.cz[m]), rs.sampler()).unwrapKey().map(k -> k.location().getPath()).orElse("");
        s.style = RailStyle.of(level, line.from.tier(), biome);
        sections.add(s);
    }

    private boolean straight(int a, int b) {
        return line.straight(a, b);
    }

    /** One crossing: usually one bridge, but a very long one is arches either side of one great span. */
    private void bridge(int a, int b) {
        int len = b - a + 1, wetA = -1, wetB = -1, bestA = -1, bestLen = 0;
        for (int i = a; i <= b + 1; i++) {                 // the widest water it crosses
            boolean wet = i <= b && water[i];
            if (wet && wetA < 0) wetA = i;
            if (!wet && wetA >= 0) {
                if (i - wetA > bestLen) {
                    bestLen = i - wetA;
                    bestA = wetA;
                }
                wetA = -1;
            }
        }
        if (len > 260 && bestLen >= 24) {
            int span = Math.max(56, Math.min(200, bestLen + 24)), mid = bestA + bestLen / 2;
            int sa = Math.max(a, mid - span / 2), sb = Math.min(b, sa + span - 1);
            if (straight(sa, sb) && sa - a >= 24 && b - sb >= 24) {
                one(a, sa - 1);
                one(sa, sb);
                one(sb + 1, b);
                return;
            }
        }
        one(a, b);
    }

    private void one(int a, int b) {
        Section s = new Section(a, b, BRIDGE);
        add(s);
        int len = s.length();
        int wet = 0;
        for (int i = a; i <= b; i++) if (water[i]) wet++;
        int pick = (int) Math.floorMod((line.cx[a] * 73428767L) ^ (line.cz[a] * 912931L) >> 3, 100L);
        boolean modern = s.style.modern(), country = line.from.tier() == 1;
        if (!straight(a, b)) s.type = modern ? CONCRETE : ARCH;
        else if (len >= 110 && len <= 420 && (wet > len / 3 ? !country || pick < 35 : s.drop >= 40 && pick < (country ? 15 : 35))) s.type = SUSPENSION;
        else if (!modern && len >= 22 && wet > len / 3 && len <= 420) s.type = pick < 65 ? TRUSS : ARCH;
        else if (modern) s.type = CONCRETE;
        else if (country && wet == 0 && s.drop >= 9 && s.drop <= 26 && len <= 180 && s.style.timber() && pick < 55) s.type = TRESTLE;
        else s.type = ARCH;
    }
}
