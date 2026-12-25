package com.projectzero.transport;

import com.projectzero.worldgen.civ.SettlementPlanner;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Finds the peak a town's cable car climbs to and where its ropes need a pylon (DESIGN-DOCUMENT §36f). Terrain only, so the
 *  town planner and the server come to the same answer before any of that land exists. */
public final class CableSites {
    private CableSites() {}

    private static final int NEAREST = 150, FARTHEST = 600, STEP = 24, LEAST_CLIMB = 48;
    /** Rope over the ground: the car hangs 8 below it, plus the rope's sag and the trees. */
    private static final int OVER_LAND = 27, OVER_STATION = 14;

    /** {x, z, ground y} of the best peak in front of a station's mouth, or null when the land that way does not climb. */
    public static int @Nullable [] summit(SettlementPlanner.TerrainSampler land, int cx, int cz, int floorY, Direction up, List<int[]> not) {
        Direction side = up.getClockWise();
        int[] best = null;
        double bestScore = 0;
        for (int far = NEAREST; far <= FARTHEST; far += STEP) {
            for (int off = -far * 2 / 5 / STEP * STEP; off <= far * 2 / 5; off += STEP) {
                int x = cx + up.getStepX() * far + side.getStepX() * off, z = cz + up.getStepZ() * far + side.getStepZ() * off;
                int y = land.surfaceY(x, z), climb = y - floorY;
                if (climb < LEAST_CLIMB || climb > far) continue;
                boolean taken = false;
                for (int[] n : not) taken |= Math.hypot(n[0] - x, n[1] - z) < 72;
                if (taken) continue;
                double score = Math.min(climb, 240) - far * 0.12;
                if (score > bestScore) {
                    bestScore = score;
                    best = new int[]{x, z, y};
                }
            }
        }
        if (best == null) return null;
        for (int k = 0; k < 10; k++) {          // from there up to the top
            int[] higher = best;
            for (int dx = -7; dx <= 7; dx += 7) for (int dz = -7; dz <= 7; dz += 7) {
                int y = land.surfaceY(best[0] + dx, best[1] + dz);
                if (y > higher[2]) higher = new int[]{best[0] + dx, best[1] + dz, y};
            }
            if (higher == best) break;
            best = higher;
        }
        return best;
    }

    /**
     * Where the ropes from {@code a} to {@code b} ({x, y, z} at rope height) rest on pylons, as {x, y, z} between the two
     * ropes: the fewest that keep the car clear of the land.
     */
    static List<double[]> pylons(SettlementPlanner.TerrainSampler land, double[] a, double[] b) {
        double dx = b[0] - a[0], dz = b[2] - a[2], far = Math.hypot(dx, dz);
        List<double[]> at = new ArrayList<>();          // {along, height the rope needs}
        at.add(new double[]{0, a[1]});
        int n = (int) (far / STEP);
        for (int i = 1; i < n; i++) {
            double d = i * far / n, need = -1000;
            for (double e = d - STEP / 2.0; e <= d + STEP / 2.0; e += 6) {
                double end = Math.min(e, far - e);
                double over = OVER_STATION + (OVER_LAND - OVER_STATION) * Math.min(1, Math.max(0, end - 8) / 48);
                need = Math.max(need, land.surfaceY((int) Math.round(a[0] + dx * e / far), (int) Math.round(a[2] + dz * e / far)) + over);
            }
            at.add(new double[]{d, need});
        }
        at.add(new double[]{far, b[1]});
        List<double[]> hull = new ArrayList<>();        // the rope pulled tight over all of them
        for (double[] p : at) {
            while (hull.size() >= 2) {
                double[] q = hull.get(hull.size() - 1), r = hull.get(hull.size() - 2);
                if ((q[1] - r[1]) * (p[0] - r[0]) > (p[1] - r[1]) * (q[0] - r[0])) break;
                hull.remove(hull.size() - 1);
            }
            hull.add(p);
        }
        List<double[]> out = new ArrayList<>();
        for (double[] p : hull.subList(1, hull.size() - 1)) {
            out.add(new double[]{Math.floor(a[0] + dx * p[0] / far) + 0.5, Math.ceil(p[1]) + 0.5, Math.floor(a[2] + dz * p[0] / far) + 0.5});
        }
        return out;
    }
}
