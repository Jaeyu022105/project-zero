package com.projectzero.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The shape of a World Tree (DESIGN-DOCUMENT §15), as tapered capsules for wood plus tip spots for
 * leaf clouds or crystals. Pure geometry with no Minecraft classes, so the same seed always gives the
 * same tree and the shape can be previewed offline ({@code tools/worldgen/world_tree_preview.py}).
 *
 * <p>Two kinds share the code but not the look:
 * <ul>
 *   <li><b>Living</b> (Elderwood, the elves' tree): three thick strands twisted gently into a rope,
 *   a low split into broad, spreading limbs, and a wide umbrella canopy of leaf clouds.</li>
 *   <li><b>Dead</b> (Mana Wastes, a petrified tree): six or seven thin strands braided tightly, pinched
 *   at the waist, splaying into buttress roots, opening high into a tall, bare, finely forking crown.</li>
 * </ul>
 */
public final class WorldTreeShape {
    /** Farthest a block may be from the trunk axis. A structure only reaches 8 chunks from its start chunk. */
    public static final int REACH = 112;
    /** How far below the base roots may dig, and the highest block the tree may place. */
    public static final int DOWN = 30, MAX_TOP = 372;

    public enum Part { BARK, HEART, ROOT, LIMB, TWIG }

    /** A tapered capsule from a to b. */
    public record Seg(double ax, double ay, double az, double bx, double by, double bz, double r0, double r1, Part part) {}

    /** A leaf cloud (living) or a crystal spot (dead) at the end of a twig. */
    public record Ball(double x, double y, double z, double r) {}

    public record Tree(List<Seg> wood, List<Ball> tips) {}

    /** Per-kind proportions. */
    private record Style(int minHeight, int extraHeight, double split, int minStrands, int extraStrands, double turns,
                         double helixBase, double helixWaist, double helixTop, double strandBase, double strandTop,
                         double limbPitch, double limbPitchJitter, double limbLen, int depth, double childLen,
                         double leaderLen, double leaderPitch, int lone, double rootLen) {}

    private static final Style LIVING = new Style(215, 31, 0.40, 3, 0, 0.7,
            11, 8, 10, 9.5, 7, 0.55, 0.3, 40, 5, 0.74, 40, 1.25, 12, 36);
    private static final Style DEAD = new Style(240, 41, 0.42, 6, 2, 1.3,
            15, 9, 13, 6.6, 4.6, 0.5, 0.35, 48, 6, 0.72, 44, 1.32, 10, 30);

    private final List<Seg> out = new ArrayList<>();
    private final List<Ball> tips = new ArrayList<>();
    private final Random r;
    private final Style st;
    private final boolean dead;
    private final double cx, by, cz, top;
    private double crownTop, split;

    private WorldTreeShape(double cx, double by, double cz, long seed, boolean dead) {
        this.cx = cx;
        this.by = by;
        this.cz = cz;
        this.r = new Random(seed);
        this.dead = dead;
        this.st = dead ? DEAD : LIVING;
        this.top = MAX_TOP - (dead ? 4 : 12);   // living trees leave room for the canopy above the wood
    }

    /** Builds the whole tree standing on (x, y, z). */
    public static Tree build(double x, double y, double z, long seed, boolean dead) {
        WorldTreeShape s = new WorldTreeShape(x, y, z, seed, dead);
        s.grow();
        return new Tree(s.out, s.tips);
    }

    private void grow() {
        double height = Math.min(st.minHeight + r.nextInt(st.extraHeight), top - by);
        split = height * st.split;
        crownTop = by + height;
        int strands = st.minStrands + (st.extraStrands > 0 ? r.nextInt(st.extraStrands) : 0);
        double phase = r.nextDouble() * Math.PI * 2;
        double turn = Math.PI * 2 * (st.turns + r.nextDouble() * 0.3) / split;

        // Core: fills the middle of the braid so the grooves read as shadow, not holes.
        for (double y = -10; y < split; y += 4) {
            double y2 = Math.min(split, y + 4);
            add(axisX(y), by + y, axisZ(y), axisX(y2), by + y2, axisZ(y2), core(y), core(y2), Part.HEART);
        }

        // Strands twisting around the core.
        double[] endX = new double[strands], endY = new double[strands], endZ = new double[strands], endA = new double[strands];
        for (int i = 0; i < strands; i++) {
            double a0 = phase + i * Math.PI * 2 / strands;
            double px = 0, py = 0, pz = 0;
            for (double y = 4; y <= split + 0.01; y += 3) {
                double a = a0 + turn * y, rr = helix(y / split);
                double x = axisX(y) + Math.cos(a) * rr, z = axisZ(y) + Math.sin(a) * rr;
                if (y > 4) add(px, py, pz, x, by + y, z, strand((y - 3) / split), strand(y / split), Part.BARK);
                px = x; py = by + y; pz = z;
            }
            endX[i] = px; endY[i] = py; endZ[i] = pz; endA[i] = a0 + turn * split;

            // Each strand splays out at the bottom into a root that dives into the ground.
            double ra = a0 + turn * 4;
            root(axisX(4) + Math.cos(ra) * helix(4 / split), by + 4, axisZ(4) + Math.sin(ra) * helix(4 / split), ra,
                    st.rootLen + r.nextDouble() * 14, strand(0) * 0.9);
            // Smaller roots between the strands.
            int between = dead ? 1 : 2;
            for (int k = 1; k <= between; k++) {
                double ma = ra + Math.PI * 2 / strands * k / (between + 1);
                root(axisX(2) + Math.cos(ma) * helix(0) * 0.7, by + 2, axisZ(2) + Math.sin(ma) * helix(0) * 0.7, ma,
                        16 + r.nextDouble() * 12, dead ? 3.2 : 4.2);
            }
        }

        // Lone limbs breaking out of the upper trunk.
        for (int i = 0; i < st.lone; i++) {
            double y = split * (0.6 + 0.32 * r.nextDouble());
            double a = r.nextDouble() * Math.PI * 2, rr = helix(y / split);
            branch(axisX(y) + Math.cos(a) * rr, by + y, axisZ(y) + Math.sin(a) * rr,
                    a, dead ? 0.35 + r.nextDouble() * 0.35 : 0.15 + r.nextDouble() * 0.25,
                    28 + r.nextDouble() * 12, dead ? 2.6 : 3.4, dead ? 5 : 4);
        }

        // The trunk comes apart: every strand becomes a great limb. Living trees fork each one into
        // three at once so the canopy is broad all the way round; dead ones fork each into two.
        for (int i = 0; i < strands; i++) {
            int limbs = dead ? 2 : 3;
            for (int k = 0; k < limbs; k++) {
                double yaw = endA[i] + (k - (limbs - 1) / 2.0) * (dead ? 0.6 : 0.75) + (r.nextDouble() - 0.5) * 0.2;
                branch(endX[i], endY[i], endZ[i], yaw, st.limbPitch + r.nextDouble() * st.limbPitchJitter,
                        st.limbLen + r.nextDouble() * 14, strand(1) * (dead ? 0.9 : 0.85), st.depth);
            }
        }
        // And a central leader climbs above them.
        branch(axisX(split), by + split, axisZ(split), r.nextDouble() * Math.PI * 2, st.leaderPitch,
                st.leaderLen, strand(1) * 1.1, st.depth);

        if (dead) fillCrown(); else fillCanopy();
    }

    /**
     * The dead tree's version of {@link #fillCanopy()}: no leaves, but wherever the crown has an empty
     * patch of sky the nearest limb sends a small forking branch into it, so the bare crown is a dense
     * net of branches all the way round.
     */
    private void fillCrown() {
        double floor = by + split * 0.8, radius = REACH - 12, cell = 12, gap = 9;
        for (double gx = -radius; gx <= radius; gx += cell) {
            for (double gz = -radius; gz <= radius; gz += cell) {
                double tx = cx + gx + (r.nextDouble() - 0.5) * cell * 0.8, tz = cz + gz + (r.nextDouble() - 0.5) * cell * 0.8;
                double dx0 = tx - cx, dz0 = tz - cz;
                if (dx0 * dx0 + dz0 * dz0 > radius * radius) continue;
                Seg from = null;
                double best = Double.MAX_VALUE;
                for (Seg s : out) {
                    if ((s.part() != Part.LIMB && s.part() != Part.TWIG) || s.by() < floor) continue;
                    double dx = s.bx() - tx, dz = s.bz() - tz, d = dx * dx + dz * dz;
                    if (d < best) { best = d; from = s; }
                }
                if (from == null || best < gap * gap) continue;
                double reach = Math.sqrt(best);
                double yaw = Math.atan2(tz - from.bz(), tx - from.bx());
                branch(from.bx(), from.by(), from.bz(), yaw, 0.35 + r.nextDouble() * 0.3, reach * 0.75 + 6,
                        Math.min(2.4, Math.max(1.2, from.r1())), 2);
            }
        }
    }

    /**
     * Closes the gaps in a living canopy so that standing under it the leaves fill the sky. Walks a
     * jittered grid over the crown's disk; wherever no leaf cloud is near, the closest limb sends out a
     * leafy twig to it. Clouds added on the way count for the cells after them, so twigs never pile up.
     */
    private void fillCanopy() {
        List<double[]> wood = new ArrayList<>();
        double floor = by + split * 0.75;
        for (Seg s : out) {
            if ((s.part() == Part.LIMB || s.part() == Part.TWIG) && s.by() > floor) wood.add(new double[]{s.bx(), s.by(), s.bz()});
        }
        if (wood.isEmpty()) return;
        double radius = REACH - 16, cell = 9, gap = 7.5;
        for (double gx = -radius; gx <= radius; gx += cell) {
            for (double gz = -radius; gz <= radius; gz += cell) {
                double tx = cx + gx + (r.nextDouble() - 0.5) * cell * 0.8, tz = cz + gz + (r.nextDouble() - 0.5) * cell * 0.8;
                double dx0 = tx - cx, dz0 = tz - cz;
                if (dx0 * dx0 + dz0 * dz0 > radius * radius) continue;
                boolean covered = false;
                for (Ball b : tips) {
                    double dx = b.x() - tx, dz = b.z() - tz;
                    if (dx * dx + dz * dz < gap * gap) { covered = true; break; }
                }
                if (covered) continue;
                double[] from = null;
                double best = Double.MAX_VALUE;
                for (double[] w : wood) {
                    double dx = w[0] - tx, dz = w[2] - tz, d = dx * dx + dz * dz;
                    if (d < best) { best = d; from = w; }
                }
                double reach = Math.sqrt(best);
                double ty = Math.min(top - 4, from[1] + 1 + r.nextDouble() * 4 - reach * 0.08);
                if (reach > 1.5) {
                    // A twig that rises a little in the middle, so it reads as grown, not stuck on.
                    double mx = (from[0] + tx) * 0.5, mz = (from[2] + tz) * 0.5, my = Math.max(from[1], ty) + reach * 0.12;
                    double rad = Math.min(2.2, 1.0 + reach * 0.03);
                    add(from[0], from[1], from[2], mx, my, mz, rad, rad * 0.85, Part.TWIG);
                    add(mx, my, mz, tx, ty, tz, rad * 0.85, 0.9, Part.TWIG);
                    wood.add(new double[]{tx, ty, tz});
                }
                tips.add(new Ball(tx, ty + 1.5, tz, 6.5 + r.nextDouble() * 2.5));
            }
        }
    }

    /** A limb: three gently bending pieces, then two or three forks, until {@code depth} runs out. */
    private void branch(double x, double y, double z, double yaw, double pitch, double len, double rad, int depth) {
        // Limbs near the top of the crown grow shorter and flatter, so it ends in a dome.
        double room = crownTop - y;
        if (room < len) {
            len = Math.max(5, len * Math.max(0.25, room / len));
            pitch = Math.min(pitch, 0.25 + 0.6 * Math.max(0, room) / 60);
        }
        double step = len / 3, endRad = Math.max(0.9, rad * 0.86);
        for (int k = 1; k <= 3; k++) {
            yaw += r.nextGaussian() * 0.10;
            pitch += r.nextGaussian() * 0.08 - (dead ? 0.015 : 0.04);   // old limbs droop; living ones arch out
            double h = Math.cos(pitch) * step, nx = x + Math.cos(yaw) * h, nz = z + Math.sin(yaw) * h, ny = y + Math.sin(pitch) * step;
            double fit = fit(x, y, z, nx, ny, nz);
            double nr = rad + (endRad - rad) * k / 3.0;
            if (fit < 1) {
                nx = x + (nx - x) * fit; ny = y + (ny - y) * fit; nz = z + (nz - z) * fit;
            }
            add(x, y, z, nx, ny, nz, rad + (endRad - rad) * (k - 1) / 3.0, nr, nr < 1.6 ? Part.TWIG : Part.LIMB);
            // Living twigs are leafy all along their length, not only at the end.
            if (!dead && depth <= 2 && k < 3) tips.add(new Ball(nx, ny + 1, nz, 5 + r.nextDouble() * 2));
            x = nx; y = ny; z = nz;
            if (fit < 1) {
                tip(x, y, z, depth);
                return;   // reached the edge of the space the tree may use
            }
        }
        if (!dead && depth <= 3) tip(x, y, z, depth);
        if (depth <= 0) {
            if (dead) tip(x, y, z, depth);
            return;
        }
        int forks = r.nextDouble() < 0.35 ? 3 : 2;
        double spread = 0.45 + r.nextDouble() * 0.35;
        double rise = dead ? 0.6 : 0.3;   // the angle forks lean back toward
        for (int i = 0; i < forks; i++) {
            double off = (i - (forks - 1) / 2.0) * spread + (r.nextDouble() - 0.5) * 0.25;
            double p = pitch + (r.nextDouble() - 0.4) * 0.5;
            p = p * 0.85 + rise * 0.15;
            branch(x, y, z, yaw + off, p, len * (st.childLen + r.nextDouble() * 0.14),
                    endRad * (forks == 2 ? 0.86 : 0.78), depth - 1);
        }
    }

    /** Leaf cloud (living) or crystal spot (dead) at a twig end. */
    private void tip(double x, double y, double z, int depth) {
        if (dead) {
            if (r.nextDouble() < 0.18) tips.add(new Ball(x, y, z, 1));
        } else {
            tips.add(new Ball(x, y + 1.5, z, (depth >= 2 ? 8.5 : depth == 1 ? 7 : 5.5) + r.nextDouble() * 2.5));
        }
    }

    /** A root: arcs out from the trunk and dives into the ground. */
    private void root(double x, double y, double z, double angle, double len, double rad) {
        double sx = x, sy = y, sz = z, px = x, py = y, pz = z, pr = rad;
        for (int k = 1; k <= 7; k++) {
            double t = k / 7.0;
            angle += r.nextGaussian() * 0.05;
            double nx = sx + Math.cos(angle) * len * t, nz = sz + Math.sin(angle) * len * t;
            double ny = sy + Math.sin(t * Math.PI) * 4 - 22 * Math.pow(t, 1.6);
            double nr = Math.max(1.2, rad * (1 - 0.72 * t));
            add(px, py, pz, nx, ny, nz, pr, nr, Part.ROOT);
            px = nx; py = ny; pz = nz; pr = nr;
        }
    }

    /** How much of the step from a to b fits inside the tree's space (1 = all of it). */
    private double fit(double ax, double ay, double az, double bx, double by2, double bz) {
        double f = 1;
        double limit = REACH - (dead ? 4 : 10);
        double dx = bx - cx, dz = bz - cz;
        if (dx * dx + dz * dz > limit * limit) {
            double lo = 0, hi = 1;
            for (int i = 0; i < 10; i++) {   // binary search along the step for the edge
                double t = (lo + hi) * 0.5;
                double tx = ax + (bx - ax) * t - cx, tz = az + (bz - az) * t - cz;
                if (tx * tx + tz * tz > limit * limit) hi = t; else lo = t;
            }
            f = lo;
        }
        if (by2 > top) f = Math.min(f, Math.max(0, (top - ay) / Math.max(1e-6, by2 - ay)));
        return f;
    }

    private double axisX(double y) {
        return cx + Math.sin(y * 0.021) * 3;
    }

    private double axisZ(double y) {
        return cz + Math.cos(y * 0.017) * 3 - 3;
    }

    /** Distance of a strand from the axis: wide at the roots, pinched at the waist, opening at the split. */
    private double helix(double f) {
        return f < 0.55 ? st.helixWaist + (st.helixBase - st.helixWaist) * sq(1 - f / 0.55)
                : st.helixWaist + (st.helixTop - st.helixWaist) * sq((f - 0.55) / 0.45);
    }

    private double strand(double f) {
        return st.strandBase - (st.strandBase - st.strandTop) * Math.min(1, Math.max(0, f));
    }

    private double core(double y) {
        double f = Math.max(0, y) / split;
        return Math.max(3, helix(f) - strand(f) * 0.8) + (y < 6 ? (6 - y) * 0.15 : 0);
    }

    private static double sq(double v) {
        return v * v;
    }

    private void add(double ax, double ay, double az, double bx, double by2, double bz, double r0, double r1, Part part) {
        out.add(new Seg(ax, ay, az, bx, by2, bz, r0, r1, part));
    }

    /** Prints a tree as CSV for the offline preview: {@code seed baseY living|dead}. */
    public static void main(String[] args) {
        long seed = args.length > 0 ? Long.parseLong(args[0]) : 42L;
        double y = args.length > 1 ? Double.parseDouble(args[1]) : 80;
        boolean dead = args.length > 2 && args[2].equals("dead");
        Tree t = build(0, y, 0, seed, dead);
        for (Seg s : t.wood()) {
            System.out.printf(java.util.Locale.ROOT, "%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%s%n",
                    s.ax, s.ay, s.az, s.bx, s.by, s.bz, s.r0, s.r1, s.part);
        }
        for (Ball b : t.tips()) {
            System.out.printf(java.util.Locale.ROOT, "%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%s%n",
                    b.x, b.y, b.z, b.x, b.y, b.z, b.r, b.r, dead ? "CRYSTAL" : "LEAF");
        }
    }
}
