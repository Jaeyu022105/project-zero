package com.projectzero.reach.world;

import com.projectzero.reach.ReachBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** A black plain of ridges and needles with fire running slowly through it, and chains between the needles. */
final class UnderLand {
    private UnderLand() {}

    /** Level of the slow fire. */
    static final int FIRE = 58;
    private static final int CELL = 96;

    /** How much a place belongs to a known site or road: 1 on it, 0 far away; and the height it wants. */
    private static double[] tame(int x, int z) {
        double w = 0, y = 0, best = 0;
        for (ReachMap.Site s : ReachMap.UNDER) {
            double d = s.off(x, z);
            if (d > s.r() + 40) continue;
            double m = 1 - Math.max(0, Math.min(1, (d - s.flat() - 6) / (s.r() - s.flat() + 10)));
            m = m * m * (3 - 2 * m);
            w += m;
            y += m * s.y();
            best = Math.max(best, m);
        }
        return new double[]{best, w > 0 ? y / w : 0};
    }

    private static double wildHeight(int x, int z) {
        double base = 79 + 15 * Hash.hills(x / 84.0, z / 84.0, 51), ridge = 1 - Math.abs(Hash.flat(x / 120.0, z / 120.0, 52));
        base += 44 * Math.pow(Math.max(0, ridge - 0.45) / 0.55, 2.4) * (0.6 + 0.4 * Hash.flat(x / 11.0, z / 11.0, 53));
        double river = Math.abs(Hash.flat(x / 130.0, z / 130.0, 54) + 0.25 * Hash.flat(x / 40.0, z / 40.0, 55));
        if (river < 0.17) {
            double f = river / 0.17;
            base = Math.min(base, FIRE - 5 + 26 * f * f + 3 * Hash.flat(x / 9.0, z / 9.0, 56));
        }
        return base;
    }

    static int top(int x, int z) {
        double[] t = tame(x, z);
        double h = t[0] >= 1 ? t[1] : wildHeight(x, z) * (1 - t[0]) + t[1] * t[0];
        return (int) Math.round(h);
    }

    static void make(Pen p, int x0, int z0) {
        Look k = Look.of(false);
        BlockState rock = k.plain, ash = k.ground, basalt = Blocks.SMOOTH_BASALT.defaultBlockState(), vein = k.light, lava = Blocks.LAVA.defaultBlockState();
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            int top = top(x, z);
            int slope = Math.max(Math.abs(top(x + 2, z) - top), Math.abs(top(x, z + 2) - top));
            for (int y = 0; y <= Math.max(top, FIRE); y++) {
                BlockState s;
                if (y == 0) s = Blocks.BEDROCK.defaultBlockState();
                else if (y > top) s = lava;
                else if (y > top - 3 && slope < 4 && top > FIRE + 1) s = y == top && Hash.flat(x / 7.0, z / 7.0, 57) > 0.8 ? vein : ash;
                else {
                    double v = Math.abs(Hash.solid(x / 17.0, y / 11.0, z / 17.0, 58));
                    s = v < 0.03 ? vein : Math.floorMod(y + (int) (3 * Hash.flat(x / 14.0, z / 14.0, 59)), 13) < 3 ? basalt : rock;
                }
                p.raw(x, y, z, s);
            }
        }
        needles(p, k, x0, z0);
        for (ReachMap.Site s : ReachMap.UNDER) if (Math.abs(s.x() - x0) < s.r() + 60 && Math.abs(s.z() - z0) < s.r() + 60) dress(p, k, s);
        for (ReachMap.Road r : ReachMap.UNDER_ROADS) UpperLand.road(p, k, r, x0, z0);
        litter(p, k, x0, z0);
    }

    private static int[] needle(int cx, int cz) {
        if (Hash.of(cx, 0, cz, 60) > 0.55) return null;
        int x = cx * CELL + 16 + (int) (Hash.of(cx, 1, cz, 60) * (CELL - 32)), z = cz * CELL + 16 + (int) (Hash.of(cx, 2, cz, 60) * (CELL - 32));
        for (ReachMap.Site s : ReachMap.UNDER) if (s.off(x, z) < s.r() + 24) return null;
        for (ReachMap.Road r : ReachMap.UNDER_ROADS) if (r.off(x, z) < 22) return null;
        return new int[]{x, top(x, z), z, 46 + (int) (Hash.of(cx, 3, cz, 60) * 62)};
    }

    private static void needles(Pen p, Look k, int x0, int z0) {
        int c0 = Math.floorDiv(x0, CELL), d0 = Math.floorDiv(z0, CELL);
        for (int cx = c0 - 2; cx <= c0 + 1; cx++) for (int cz = d0 - 2; cz <= d0 + 1; cz++) {
            int[] n = needle(cx, cz);
            if (n == null) continue;
            double r = 8 + n[3] * 0.09;
            p.at(n[0], n[1], n[2], 0).paint((int) -r - 4, -6, (int) -r - 4, (int) r + 4, n[3], (int) r + 4, (x, y, z) -> {
                double t = (double) y / n[3], lean = 6 * t * t;
                double d = Math.hypot(x - lean, z) + 2.2 * Hash.solid(x / 6.0, y / 14.0, z / 6.0, 61);
                return d < r * Math.pow(Math.max(0, 1 - t), 0.7) + 0.4 ? Hash.of(x, y, z, 62) < 0.02 ? k.light : k.plain : null;
            });
            for (int[] o : new int[][]{{1, 0}, {0, 1}}) {                          // chains to the next needle
                int[] m = needle(cx + o[0], cz + o[1]);
                if (m == null) continue;
                double y0 = n[3] * 0.72, y1 = m[1] - n[1] + m[3] * 0.72;
                Buildings.chain(p.at(n[0], n[1], n[2], 0), k, 3, y0, 0, m[0] - n[0] + 3, y1, m[2] - n[2], 14);
            }
        }
    }

    private static void dress(Pen p, Look k, ReachMap.Site s) {
        p.at(s.x(), s.y(), s.z(), (int) (Hash.of(s.x(), 0, s.z(), 63) * 4));
        switch (s.kind()) {
            case TOWN -> Buildings.town(p, k, s);
            case TOWER -> Buildings.sinking(p, k, s);
            case ARRIVAL -> {
                // The crater whoever falls makes, and what fell before.
                p.at(s.x(), s.y(), s.z(), 0).drum(0, 0, 11, -3, 3, 0, (x, y, z) -> {
                    double d = Math.hypot(x, z), floor = -3 + d * d / 42;
                    return y > floor + 1 ? d < 9 ? Buildings.AIR : null : y > floor ? k.ground : k.plain;
                });
                p.box(-20, 1, 12, -14, 1, 15, Blocks.SMOOTH_QUARTZ.defaultBlockState());
                p.box(-19, 2, 13, -15, 2, 14, Blocks.BLUE_CONCRETE.defaultBlockState());
                p.box(16, 1, -12, 18, 2, -11, Blocks.GRAY_CONCRETE.defaultBlockState());
                p.loot(15, 1, -9, Blocks.BARREL.defaultBlockState(), "chests/lost_luggage");
                Buildings.lamp(p, k, 13, 6);
            }
            case HOME -> Buildings.chimney(p.at(s.x(), s.y(), s.z(), 1), k);
            case HALL -> Buildings.ruinedHall(p, k, 15, 20, true);
            case COLONNADE -> Buildings.colonnade(p, k, 3);
            case ARCH -> Buildings.arch(p, k, 9);
            case POOL -> {                                                         // the old forge
                p.drum(0, 0, 11, 0, 1, 0, (x, y, z) -> k.wall);
                p.drum(0, 0, 8, 1, 1, 0, (x, y, z) -> Blocks.LAVA.defaultBlockState());
                for (int i = 0; i < 6; i++) p.cone(10 * Math.cos(i * 1.047), 10 * Math.sin(i * 1.047), 2, 1, 15, (x, y, z) -> k.plain);
                p.drum(0, 0, 3, 0, 2, 0, (x, y, z) -> k.wall);
                p.set(0, 3, 0, Blocks.ANVIL.defaultBlockState());
                p.loot(0, 3, 2, Blocks.CHEST.defaultBlockState(), "chests/under_reach");
            }
            default -> { }
        }
    }

    /** Burnt trees and the ribs of something that was as big as a street. */
    private static void litter(Pen p, Look k, int x0, int z0) {
        for (int cx = Math.floorDiv(x0, 24) - 1; cx <= Math.floorDiv(x0 + 15, 24) + 1; cx++) for (int cz = Math.floorDiv(z0, 24) - 1; cz <= Math.floorDiv(z0 + 15, 24) + 1; cz++) {
            double h = Hash.of(cx, 0, cz, 64);
            if (h > 0.34) continue;
            int x = cx * 24 + 6 + (int) (Hash.of(cx, 1, cz, 64) * 12), z = cz * 24 + 6 + (int) (Hash.of(cx, 2, cz, 64) * 12), y = top(x, z);
            if (y <= FIRE + 1 || tame(x, z)[0] > 0.4) continue;
            boolean clear = true;
            for (ReachMap.Road r : ReachMap.UNDER_ROADS) if (r.off(x, z) < 9) clear = false;
            if (!clear) continue;
            if (h > 0.05) Buildings.tree(p.at(0, 0, 0, 0), x, y + 1, z, (long) (h * 1e6), false);
            else ribs(p.at(x, y, z, (int) (h * 80)), 5);
        }
    }

    static void ribs(Pen p, int n) {
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState();
        for (int i = 0; i < n; i++) for (int side = -1; side <= 1; side += 2) for (int j = 0; j <= 14; j++) {
            double a = j / 14.0 * 2.2, r = 7 - Math.abs(i - n / 2) * 0.8;
            p.set(side * (int) Math.round(r * Math.sin(a) + 0.5), (int) Math.round(r * (1 - Math.cos(a))) - 1, i * 4 - n * 2, bone);
        }
        p.box(0, 0, -n * 2 - 2, 0, 0, n * 2, Pen.along(bone, net.minecraft.core.Direction.Axis.Z));
    }
}
