package com.projectzero.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The shape of the dead World Tree (DESIGN-DOCUMENT §15), as tapered capsules. Pure geometry with no
 * Minecraft classes, so the same seed always gives the same tree and the shape can be previewed
 * offline ({@code tools/worldgen/world_tree_preview.py}).
 *
 * <p>The tree is long dead and bleached pale. Six or seven trunk strands twist around a core like a
 * braided rope, pinching in at the waist and splaying out at the bottom into buttress roots. Around
 * two fifths of the way up the braid comes apart: each strand becomes a great limb that forks again
 * and again into a vast bare crown, with a central leader climbing above them.
 */
public final class WorldTreeShape {
    /** Farthest a block may be from the trunk axis. A structure only reaches 8 chunks from its start chunk. */
    public static final int REACH = 112;
    /** How far below the base roots may dig, and the highest block the tree may place. */
    public static final int DOWN = 30, MAX_TOP = 372;

    public enum Part { BARK, HEART, ROOT, LIMB, TWIG }

    /** A tapered capsule from a to b. */
    public record Seg(double ax, double ay, double az, double bx, double by, double bz, double r0, double r1, Part part) {}

    private final List<Seg> out = new ArrayList<>();
    private final Random r;
    private final double cx, by, cz, top;
    private double crownTop;

    private WorldTreeShape(double cx, double by, double cz, long seed) {
        this.cx = cx;
        this.by = by;
        this.cz = cz;
        this.r = new Random(seed);
        this.top = MAX_TOP - 4;
    }

    /** Builds the whole tree standing on (x, y, z). */
    public static List<Seg> build(double x, double y, double z, long seed) {
        WorldTreeShape s = new WorldTreeShape(x, y, z, seed);
        s.grow();
        return s.out;
    }

    private void grow() {
        double height = Math.min(240 + r.nextInt(41), top - by);
        double split = height * 0.42;
        crownTop = by + height;
        int strands = 6 + r.nextInt(2);
        double phase = r.nextDouble() * Math.PI * 2;
        double turn = Math.PI * 2 * (1.15 + r.nextDouble() * 0.3) / split;   // a bit over one full twist up the braid

        // Core: fills the middle of the braid so the grooves read as shadow, not holes.
        for (double y = -10; y < split; y += 4) {
            double y2 = Math.min(split, y + 4);
            add(axisX(y), by + y, axisZ(y), axisX(y2), by + y2, axisZ(y2), core(y, split), core(y2, split), Part.HEART);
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

            // Each strand splays out at the bottom into a buttress root that dives into the ground.
            double ra = a0 + turn * 4;
            root(axisX(4) + Math.cos(ra) * helix(4 / split), by + 4, axisZ(4) + Math.sin(ra) * helix(4 / split), ra,
                    30 + r.nextDouble() * 14, strand(0) * 0.95);
            // A smaller root between each pair of strands.
            double ma = ra + Math.PI / strands;
            root(axisX(2) + Math.cos(ma) * 8, by + 2, axisZ(2) + Math.sin(ma) * 8, ma, 16 + r.nextDouble() * 10, 3.2);
        }

        // A few lone limbs breaking out of the upper braid.
        int lone = 3 + r.nextInt(3);
        for (int i = 0; i < lone; i++) {
            double y = split * (0.62 + 0.3 * r.nextDouble());
            double a = r.nextDouble() * Math.PI * 2, rr = helix(y / split);
            branch(axisX(y) + Math.cos(a) * rr, by + y, axisZ(y) + Math.sin(a) * rr,
                    a, 0.35 + r.nextDouble() * 0.35, 28 + r.nextDouble() * 12, 2.6, 5);
        }

        // The braid comes apart: every strand becomes a great limb.
        for (int i = 0; i < strands; i++) {
            branch(endX[i], endY[i], endZ[i], endA[i] + (r.nextDouble() - 0.5) * 0.4,
                    0.5 + r.nextDouble() * 0.35, 48 + r.nextDouble() * 14, strand(1), 6);
        }
        // And a central leader climbs above them.
        branch(axisX(split), by + split, axisZ(split), r.nextDouble() * Math.PI * 2, 1.32, 44, strand(1) * 1.1, 6);
    }

    /** A limb: three gently bending pieces, then two or three forks, until {@code depth} runs out. */
    private void branch(double x, double y, double z, double yaw, double pitch, double len, double rad, int depth) {
        // Limbs near the top of the crown grow shorter and flatter, so it ends in a rounded dome.
        double room = crownTop - y;
        if (room < len) {
            len = Math.max(5, len * Math.max(0.25, room / len));
            pitch = Math.min(pitch, 0.25 + 0.6 * Math.max(0, room) / 60);
        }
        double step = len / 3, endRad = Math.max(0.9, rad * 0.86);
        for (int k = 1; k <= 3; k++) {
            yaw += r.nextGaussian() * 0.10;
            pitch += r.nextGaussian() * 0.08 - 0.015;   // a slight droop, as old limbs have
            double h = Math.cos(pitch) * step, nx = x + Math.cos(yaw) * h, nz = z + Math.sin(yaw) * h, ny = y + Math.sin(pitch) * step;
            double fit = fit(x, y, z, nx, ny, nz);
            double nr = rad + (endRad - rad) * k / 3.0;
            if (fit < 1) {
                nx = x + (nx - x) * fit; ny = y + (ny - y) * fit; nz = z + (nz - z) * fit;
            }
            add(x, y, z, nx, ny, nz, rad + (endRad - rad) * (k - 1) / 3.0, nr, nr < 1.6 ? Part.TWIG : Part.LIMB);
            x = nx; y = ny; z = nz;
            if (fit < 1) return;   // reached the edge of the space the tree may use
        }
        if (depth <= 0) return;
        int forks = r.nextDouble() < 0.35 ? 3 : 2;
        double spread = 0.45 + r.nextDouble() * 0.35;
        for (int i = 0; i < forks; i++) {
            double off = (i - (forks - 1) / 2.0) * spread + (r.nextDouble() - 0.5) * 0.25;
            double p = pitch + (r.nextDouble() - 0.4) * 0.5;
            p = p * 0.85 + 0.6 * 0.15;   // forks lean back toward a rising angle
            branch(x, y, z, yaw + off, p, len * (0.72 + r.nextDouble() * 0.14),
                    endRad * (forks == 2 ? 0.86 : 0.78), depth - 1);
        }
    }

    /** A buttress root: arcs out from the trunk and dives into the ground. */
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
        double limit = REACH - 4;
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
    private static double helix(double f) {
        return f < 0.55 ? 9 + 6 * sq(1 - f / 0.55) : 9 + 4 * sq((f - 0.55) / 0.45);
    }

    private static double strand(double f) {
        return 6.6 - 2 * Math.min(1, Math.max(0, f));
    }

    private static double core(double y, double split) {
        double f = Math.max(0, y) / split;
        return Math.max(3, helix(f) - strand(f) * 0.8) + (y < 6 ? (6 - y) * 0.15 : 0);
    }

    private static double sq(double v) {
        return v * v;
    }

    private void add(double ax, double ay, double az, double bx, double by2, double bz, double r0, double r1, Part part) {
        out.add(new Seg(ax, ay, az, bx, by2, bz, r0, r1, part));
    }

    /** Prints the segments as CSV for the offline preview. */
    public static void main(String[] args) {
        long seed = args.length > 0 ? Long.parseLong(args[0]) : 42L;
        double y = args.length > 1 ? Double.parseDouble(args[1]) : 80;
        for (Seg s : build(0, y, 0, seed)) {
            System.out.printf(java.util.Locale.ROOT, "%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%s%n",
                    s.ax, s.ay, s.az, s.bx, s.by, s.bz, s.r0, s.r1, s.part);
        }
    }
}
