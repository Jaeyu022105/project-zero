package com.projectzero.transport.track;

import com.projectzero.registry.ModTransit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Lays railway track (DESIGN-DOCUMENT §16f): what is wanted is added first, as straight cells, curves and sets of
 * points, then {@link #place} writes the blocks. A spot that only straight track runs through becomes a plain
 * {@link TrackBlock}; one that anything else touches becomes a {@link TrackBendBlock} that holds all its parts.
 */
public final class TrackLayer {
    private static final class Spot {
        BlockState plain;
        final List<int[]> parts = new ArrayList<>();
    }

    private final Map<BlockPos, Spot> spots = new HashMap<>();
    private final List<Turnout> turnouts = new ArrayList<>();

    /** The block level of a height (a whole height a hair short counts as whole). */
    private static int floor(double h) {
        return (int) Math.floor(h + 1e-6);
    }

    private Spot spot(int x, int y, int z) {
        return spots.computeIfAbsent(new BlockPos(x, y, z), p -> new Spot());
    }

    // ------------------------------------------------------------------ straight track

    /**
     * One cell of straight track running (dx, dz) through the middle column (x, z), its near and far edges at the
     * heights {@code from} and {@code to}.
     */
    public void straight(int x, int z, int dx, int dz, double from, double to, boolean concrete) {
        int y = floor(Math.min(from, to));
        double h0 = from - y, h1 = to - y;
        boolean down = h1 < h0;
        int fx = down ? -dx : dx, fz = down ? -dz : dz;
        double lo = Math.min(h0, h1), hi = Math.max(h0, h1);
        int step = (int) Math.round(lo * TrackShape.RAMP);
        boolean level = hi < 1e-6;
        boolean plain = level || Math.abs(lo * TrackShape.RAMP - step) < 1e-6 && Math.abs((hi - lo) * TrackShape.RAMP - 1) < 1e-6;
        for (int k = level ? -1 : -3; k <= (level ? 1 : 3); k++) {
            if (level && k == 0) continue;
            // k counts to the left of (fx, fz)
            int px = x + fz * k, pz = z - fx * k, a = Math.abs(k);
            Spot s = spot(px, y, pz);
            TrackBlock.Part part = a == 1 ? TrackBlock.Part.RAIL : a == 3 ? TrackBlock.Part.DIRT : TrackBlock.Part.GRAVEL;
            if (plain) {
                BlockState st = ModTransit.TRACK.get().defaultBlockState().setValue(TrackBlock.PART, part)
                        .setValue(TrackBlock.FACING, Direction.fromDelta(fx, 0, fz)).setValue(TrackBlock.LEFT, k > 0)
                        .setValue(TrackBlock.STEP, level ? TrackShape.RAMP : step).setValue(TrackBlock.CONCRETE, concrete);
                if (s.plain == null) s.plain = st;
                else if (s.plain != st) s.parts.addAll(TrackBlock.parts(st));
                continue;
            }
            s.parts.add(TrackShape.part(a == 3 ? TrackShape.DIRT : TrackShape.GRAVEL, 0.5 - fx * 0.5, 0.5 - fz * 0.5,
                    0.5 + fx * 0.5, 0.5 + fz * 0.5, lo, hi, 0));
            if (a != 1) continue;
            for (int[] q : TrackShape.straight(0, fx, fz, k > 0, TrackShape.RAMP, concrete)) {
                boolean rail = q[0] == TrackShape.RAIL;
                double t0 = rail ? 0 : ((q[1] / 256.0 - 0.5) * fx + (q[2] / 256.0 - 0.5) * fz) + 0.5, t1 = rail ? 1 : t0;
                q[5] = TrackShape.fine(lo + (hi - lo) * t0);
                q[6] = TrackShape.fine(lo + (hi - lo) * t1);
                s.parts.add(q);
            }
        }
    }

    // ------------------------------------------------------------------ curves

    /** Track along a run of closely spaced points {x, z, height}. */
    public void curve(List<double[]> run, boolean concrete) {
        double walked = 0, next = 0.25;
        java.util.Set<BlockPos> filled = new java.util.HashSet<>();
        for (int i = 0; i + 1 < run.size(); i++) {
            double[] a = run.get(i), b = run.get(i + 1);
            double len = Math.hypot(b[0] - a[0], b[1] - a[1]);
            if (len < 1e-6) continue;
            double[] na = normal(run, i), nb = normal(run, i + 1);
            for (int side = -1; side <= 1; side += 2) rail(a, na, b, nb, side);
            double low = Math.min(a[2], b[2]), over = low - floor(low);
            for (int k = -3; k <= 3 && over > 0.02; k++) {          // a slope in a curve: the ballast goes up with it
                BlockPos p = new BlockPos((int) Math.floor(a[0] + na[0] * k), floor(low), (int) Math.floor(a[1] + na[1] * k));
                if (filled.add(p)) {
                    spot(p.getX(), p.getY(), p.getZ()).parts.add(TrackShape.part(Math.abs(k) == 3 ? TrackShape.DIRT : TrackShape.GRAVEL,
                            0, 0.5, 1, 0.5, over, over, 0));
                }
            }
            for (; next < walked + len; next += 0.5) {
                double t = (next - walked) / len;
                sleeper(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, na[0], na[1], a[2] + (b[2] - a[2]) * t,
                        -TrackShape.SLEEPER, TrackShape.SLEEPER, concrete);
            }
            walked += len;
        }
    }

    /** Unit vector to the left of the run at point {@code i}. */
    private static double[] normal(List<double[]> run, int i) {
        double[] a = run.get(Math.max(0, i - 1)), b = run.get(Math.min(run.size() - 1, i + 1));
        double dx = b[0] - a[0], dz = b[1] - a[1], l = Math.max(1e-6, Math.hypot(dx, dz));
        return new double[]{dz / l, -dx / l};
    }

    /** A length of rail between two points of the middle line, on its left (1) or right (-1). */
    private void rail(double[] a, double[] na, double[] b, double[] nb, int side) {
        double g = TrackShape.GAUGE * side;
        railAt(a[0] + na[0] * g, a[1] + na[1] * g, b[0] + nb[0] * g, b[1] + nb[1] * g, a[2], b[2],
                (a[0] + b[0]) / 2 + na[0] * side, (a[1] + b[1]) / 2 + na[1] * side, 0);
    }

    private void railAt(double x0, double z0, double x1, double z1, double h0, double h1, double hostX, double hostZ, int tag) {
        int hx = (int) Math.floor(hostX), hz = (int) Math.floor(hostZ), up = floor(Math.min(h0, h1));
        spot(hx, up, hz).parts.add(TrackShape.part(TrackShape.RAIL, x0 - hx, z0 - hz, x1 - hx, z1 - hz, h0 - up, h1 - up, tag));
    }

    /** A sleeper across (x, z) from {@code from} to {@code to} along the unit vector (nx, nz), drawn in short lengths. */
    private void sleeper(double x, double z, double nx, double nz, double h, double from, double to, boolean concrete) {
        int up = floor(h), pieces = Math.max(1, (int) Math.ceil((to - from) / 2.6));
        for (int k = 0; k < pieces; k++) {
            double a = from + (to - from) * k / pieces, b = from + (to - from) * (k + 1) / pieces;
            // the block that draws it is one off the middle of its own track where that is what this piece is
            double host = pieces == 2 && Math.abs(from + to) < 0.01 ? Math.signum(a + b) : (a + b) / 2;
            int hx = (int) Math.floor(x + nx * host), hz = (int) Math.floor(z + nz * host);
            spot(hx, up, hz).parts.add(TrackShape.part(concrete ? TrackShape.CONCRETE : TrackShape.WOOD,
                    x + nx * a - hx, z + nz * a - hz, x + nx * b - hx, z + nz * b - hz, h - up, h - up, 0));
        }
    }

    // ------------------------------------------------------------------ points

    /** How far the middle of a branch lies from the middle of the line, {@code s} blocks past the tip of the points. */
    public interface Sideways {
        double at(double s);
    }

    /**
     * A set of points: a straight line with one or more branches off to one side of it.
     *
     * @param x      the line's middle block at the tip (the branches run away from its near edge)
     * @param dx     the way the branches run from the tip
     * @param right  the branches go off to the right of (dx, dz)
     * @param length blocks of the line this covers; the branches end there too
     * @param height of the track, {@code s} blocks past the tip
     */
    public record Turnout(int x, int y, int z, int dx, int dz, boolean right, int length, List<Sideways> branches,
                          Sideways height, boolean concrete, List<BlockPos> stands, List<BlockPos> signals) {
        BlockPos tip() {
            return new BlockPos(x, y, z);
        }

        /** Unit step toward the branches. */
        int sideX() { return right ? -dz : dz; }

        int sideZ() { return right ? dx : -dx; }
    }

    public void turnout(Turnout t) {
        turnouts.add(t);
        int m = t.branches.size();
        double ox = t.x + 0.5 - t.dx * 0.5, oz = t.z + 0.5 - t.dz * 0.5;
        int sx = t.sideX(), sz = t.sideZ();
        Sideways far = t.branches.get(0);
        for (Sideways b : t.branches) if (b.at(t.length) > far.at(t.length)) far = b;
        double tips = 0.5;
        while (tips < t.length && far.at(tips) < 0.55) tips += 0.5;      // the blades end where a wheel fits between
        double step = 0.5;
        double[] over = new double[m + 1], next = new double[m + 1], slope = new double[m + 1];
        for (int i = 0; i * step < t.length - 1e-6; i++) {
            double s0 = i * step, s1 = s0 + step, h0 = t.height.at(s0), h1 = t.height.at(s1);
            for (int r = 0; r <= m; r++) {
                over[r] = r == 0 ? 0 : t.branches.get(r - 1).at(s0);
                next[r] = r == 0 ? 0 : t.branches.get(r - 1).at(s1);
                slope[r] = r == 0 ? 0 : (t.branches.get(r - 1).at(s1 + 0.25) - t.branches.get(r - 1).at(Math.max(0, s0 - 0.25))) / (s1 + 0.25 - Math.max(0, s0 - 0.25));
            }
            double shut = 0.2 * Math.max(0, 1 - s0 / tips), shut1 = 0.2 * Math.max(0, 1 - s1 / tips);
            for (int r = 0; r <= m; r++) {
                boolean last = r > 0 && t.branches.get(r - 1) == far;
                for (int side = -1; side <= 1; side += 2) {        // 1: the rail on the branches' side
                    boolean outer = side < 0 ? r == 0 : last;
                    if (s0 >= tips || outer) {
                        rail(t, ox, oz, sx, sz, s0, s1, over[r], next[r], slope[r], side, h0, h1, 0);
                    } else {
                        // a moving blade: against the outer rail when the points lie its way, else a hand off it
                        rail(t, ox, oz, sx, sz, s0, s1, over[r], next[r], slope[r], side, h0, h1, TrackShape.when(r, true));
                        if (side < 0 || r == 0) {
                            rail(t, ox, oz, sx, sz, s0, s1, over[r] - side * shut, next[r] - side * shut1, slope[r], side, h0, h1,
                                    TrackShape.when(r, false));
                        }
                    }
                }
            }
            // timbers: one long one under all the tracks that lie close together
            double sm = s0 + step / 2, hm = (h0 + h1) / 2;
            double[] mid = new double[m + 1];
            for (int r = 0; r <= m; r++) mid[r] = (over[r] + next[r]) / 2;
            double[] order = mid.clone();
            Arrays.sort(order);
            for (int a = 0; a <= m; ) {
                int b = a;
                while (b < m && order[b + 1] - order[b] < 2 * TrackShape.SLEEPER) b++;
                double sl = 0;
                if (a == b) for (int r = 0; r <= m; r++) if (mid[r] == order[a]) sl = slope[r];
                double l = Math.hypot(1, sl), nx = (sx - sl * t.dx) / l, nz = (sz - sl * t.dz) / l;
                sleeper(ox + t.dx * sm + sx * order[a], oz + t.dz * sm + sz * order[a], nx, nz, hm, -TrackShape.SLEEPER,
                        order[b] - order[a] + TrackShape.SLEEPER, t.concrete);
                a = b + 1;
            }
        }
        // on a slope the ballast rises under all of it
        for (int c = 0; c < t.length; c++) {
            double h0 = t.height.at(c), h1 = t.height.at(c + 1);
            int up = floor(Math.min(h0, h1));
            if (h0 - up < 1e-6 && h1 - up < 1e-6) continue;
            int reach = 3 + (int) Math.ceil(far.at(c + 1));
            for (int k = -3; k <= reach; k++) {
                spot(t.x + t.dx * c + sx * k, up, t.z + t.dz * c + sz * k).parts.add(TrackShape.part(
                        k == -3 || k == reach ? TrackShape.DIRT : TrackShape.GRAVEL, 0.5 - t.dx * 0.5, 0.5 - t.dz * 0.5,
                        0.5 + t.dx * 0.5, 0.5 + t.dz * 0.5, h0 - up, h1 - up, 0));
            }
        }
        spot(t.x, t.y, t.z);                               // the tip itself, which knows the rest
    }

    private void rail(Turnout t, double ox, double oz, int sx, int sz, double s0, double s1, double o0, double o1, double slope,
                      int side, double h0, double h1, int tag) {
        double l = Math.hypot(1, slope), g = TrackShape.GAUGE * side;
        double nx = (sx - slope * t.dx) / l, nz = (sz - slope * t.dz) / l;
        double ax = ox + t.dx * s0 + sx * o0, az = oz + t.dz * s0 + sz * o0, bx = ox + t.dx * s1 + sx * o1, bz = oz + t.dz * s1 + sz * o1;
        railAt(ax + nx * g, az + nz * g, bx + nx * g, bz + nz * g, h0, h1, (ax + bx) / 2 + nx * side, (az + bz) / 2 + nz * side, tag);
    }

    // ------------------------------------------------------------------ writing it

    /** Writes the blocks of every spot {@code in} the part of the world being built. */
    public void place(LevelAccessor level, Predicate<BlockPos> in) {
        for (Map.Entry<BlockPos, Spot> e : spots.entrySet()) {
            BlockPos p = e.getKey();
            if (!in.test(p)) continue;
            Spot s = e.getValue();
            Turnout tip = null;
            for (Turnout t : turnouts) if (t.tip().equals(p)) tip = t;
            if (s.parts.isEmpty() && tip == null) {
                level.setBlock(p, s.plain, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                continue;
            }
            if (s.plain != null) {
                s.parts.addAll(TrackBlock.parts(s.plain));
                s.plain = null;
            }
            BlockState now = level.getBlockState(p), bend = ModTransit.TRACK_BEND.get().defaultBlockState();
            level.setBlock(p, now.is(bend.getBlock()) ? now : bend, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (!(level.getBlockEntity(p) instanceof TrackBendBlockEntity be)) continue;
            int[] all = new int[s.parts.size() * TrackShape.INTS];
            for (int i = 0; i < s.parts.size(); i++) System.arraycopy(s.parts.get(i), 0, all, i * TrackShape.INTS, TrackShape.INTS);
            if (tip != null) {
                be.blades = blades(tip);
                be.stands = tip.stands.stream().mapToLong(BlockPos::asLong).toArray();
                be.signals = tip.signals.stream().mapToLong(BlockPos::asLong).toArray();
                be.right = tip.right;
            }
            be.setParts(all);
            if (level instanceof net.minecraft.server.level.ServerLevel sl) sl.getChunkSource().blockChanged(p);
        }
        for (Turnout t : turnouts) {
            Direction toTrain = Direction.fromDelta(-t.dx, 0, -t.dz);
            Direction off = Direction.fromDelta(-t.sideX(), 0, -t.sideZ());     // away from the track
            for (int i = 0; i < t.stands.size(); i++) {
                BlockPos p = t.stands.get(i);
                if (!in.test(p) || level.getBlockState(p).is(ModTransit.SWITCH_STAND.get())) continue;
                level.setBlock(p, ModTransit.SWITCH_STAND.get().defaultBlockState().setValue(SwitchStandBlock.FACING, off), 2 | 16);
                if (level.getBlockEntity(p) instanceof SwitchStandBlockEntity be) be.bind(t.tip(), i + 1);
            }
            for (BlockPos p : t.signals) {
                if (!in.test(p) || level.getBlockState(p).is(ModTransit.TRACK_SIGNAL.get())) continue;
                level.setBlock(p, ModTransit.TRACK_SIGNAL.get().defaultBlockState().setValue(TrackSignalBlock.FACING, toTrain), 2 | 16);
            }
        }
    }

    /** The blocks that draw a blade of these points. */
    private long[] blades(Turnout t) {
        List<Long> out = new ArrayList<>();
        for (Map.Entry<BlockPos, Spot> e : spots.entrySet()) {
            BlockPos p = e.getKey();
            if (p.distManhattan(t.tip()) > 60) continue;
            boolean moves = false;
            for (int[] q : e.getValue().parts) moves |= q[7] != 0;
            if (moves) out.add(p.asLong());
        }
        return out.stream().mapToLong(Long::longValue).toArray();
    }
}
