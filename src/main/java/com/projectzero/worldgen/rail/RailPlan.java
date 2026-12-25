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
 * from the train, and out of reach of mobs).
 */
final class RailPlan {
    static final byte FILL = 1, CUT = 2, TUNNEL = 3, BRIDGE = 4, PORTAL = 5;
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
    private static final int RAISED_EVERY = 900, RAISED_LEN = 340;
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
    /** Ground level (first free block) at each cell, as sampled: for tests and the survey command. */
    final double[] ground;

    Section section(int i) {
        return at[i];
    }

    // ------------------------------------------------------------------ working it out

    private final RailLine line;
    private final int n;
    private final ChunkGenerator gen;
    private final RandomState rs;
    private final ServerLevel level;
    private final boolean[] water;

    RailPlan(RailLine line, ServerLevel level) {
        this.line = line;
        this.level = level;
        this.n = line.length();
        this.gen = level.getChunkSource().getGenerator();
        this.rs = level.getChunkSource().randomState();
        this.ground = new double[n];
        this.water = new boolean[n];
        this.y = new int[n];
        this.at = new Section[n];
        for (int i = 0; i < n; i += 8) sample(i);
        if (n > 1) sample(n - 1);
        for (int a = 0; a < n - 1; a = Math.min(n - 1, a + 8)) between(a, Math.min(n - 1, a + 8));
        levels();
        edges = com.projectzero.transport.track.TrackShape.edges(y);
        sections();
    }

    private void sample(int i) {
        int[] g = RailNetwork.noiseGround(gen, level, rs, line.cx[i], line.cz[i]);
        ground[i] = g[0];
        water[i] = g[0] > g[1] + 1;
    }

    private void between(int a, int b) {
        for (int i = a + 1; i < b; i++) {
            ground[i] = ground[a] + (ground[b] - ground[a]) * (i - a) / (double) (b - a);
            water[i] = i - a < b - i ? water[a] : water[b];
        }
    }

    /** Cells whose level may not change: curves (a rail cannot climb round a bend), stations and town portals. */
    private boolean flat(int i) {
        return (i >= line.arcStart && i <= line.arcEnd + 2) || i >= n - RailLine.PORTAL_LEN || i <= RailLine.PORTAL_LEN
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
            int sx0 = line.joins.cx[0], sz0 = line.joins.cz[0], ldx = line.joins.dirX[0], ldz = line.joins.dirZ[0];
            for (int i = n - 1; i > from; i--) {
                int ox = line.cx[i] - sx0, oz = line.cz[i] - sz0;
                if (i < n - 1 && Math.abs(ox * -ldz + oz * ldx) > 6) break;
                joined[i] = up[Math.max(0, Math.min(up.length - 1, ox * ldx + oz * ldz))];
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
        for (int i = 0; i < n; i++) if (water[i]) least[i] = ground[i] + OVER_WATER;
        raised(land, least);
        least = envelope(least, step, true);
        for (int i = 0; i < n; i++) v[i] = Math.max(v[i], least[i]);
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
            for (int i = a; i < a + RAISED_LEN; i++) least[i] = Math.max(least[i], land[i] + RAISED);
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
        if ((i < RailLine.PORTAL_LEN && !line.stationStart()) || (i >= n - RailLine.PORTAL_LEN && !line.joinsLine())) return PORTAL;
        double over = y[i] - ground[i];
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
        for (int s = 0; s < sections.size(); s++) {
            Section e = sections.get(s);
            e.landStart = e.start > 0 && (s == 0 || sections.get(s - 1).kind != BRIDGE);
            e.landEnd = e.end < n - 1 && (s == sections.size() - 1 || sections.get(s + 1).kind != BRIDGE);
        }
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
            if (kinds[a] == kind && b - a + 1 < shortest) {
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
        return line.arcStart > line.arcEnd || b < line.arcStart || a > line.arcEnd;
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
