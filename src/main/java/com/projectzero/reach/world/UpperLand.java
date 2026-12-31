package com.projectzero.reach.world;

import com.projectzero.reach.ReachBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Islands of cloud and gold-veined stone with white roads between them, and light falling off their edges. */
final class UpperLand {
    private UpperLand() {}

    private static double edge(ReachMap.Site s, int x, int z) {
        return s.off(x, z) / (s.r() * (1 + 0.16 * Hash.flat(x / 21.0, z / 21.0, 31) + 0.07 * Hash.flat(x / 8.0, z / 8.0, 32)));
    }

    private static double top(ReachMap.Site s, double u, int x, int z) {
        double d = s.off(x, z), wild = Math.max(0, Math.min(1, (d - s.flat()) / 12));
        return s.y() + wild * (3.4 * Hash.hills(x / 26.0, z / 26.0, 33) + 1.2) - 6 * Math.pow(Math.min(1, u), 6);
    }

    static int top(int x, int z) {
        int best = -1;
        for (ReachMap.Site s : ReachMap.isles(x, z, x, z)) {
            double u = edge(s, x, z);
            if (u < 1) best = Math.max(best, (int) Math.round(top(s, u, x, z)));
        }
        return best;
    }

    static void make(Pen p, int x0, int z0) {
        Look k = Look.of(true);
        List<ReachMap.Site> near = ReachMap.isles(x0, z0, x0 + 15, z0 + 15);
        BlockState turf = k.ground, rock = ReachBlocks.CLOUDSTONE.get().defaultBlockState(), gold = ReachBlocks.GILDED_CLOUDSTONE.get().defaultBlockState(),
                cloud = ReachBlocks.CLOUDBANK.get().defaultBlockState();
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) for (ReachMap.Site s : near) {
            double u = edge(s, x, z);
            if (u >= 1.3) continue;
            if (u < 1) {
                int top = (int) Math.round(top(s, u, x, z));
                double deep = s.r() * 0.5 * Math.pow(1 - u * u, 0.75) * (1 + 0.45 * Hash.flat(x / 9.0, z / 9.0, 34)) + 3;
                int low = Math.max(1, (int) (top - deep));
                for (int y = low; y <= top; y++) {
                    boolean under = y - low < 3 + 2 * Hash.flat(x / 5.0, z / 5.0, 35);
                    p.raw(x, y, z, y == top ? turf : under && u > 0.3 ? cloud : Math.abs(Hash.solid(x / 15.0, y / 9.0, z / 15.0, 36)) < 0.04 ? gold : rock);
                }
            }
            if (u > 0.72) {                                                        // cloud piled against the rim
                double puff = 5.5 * (1 - Math.abs(u - 0.98) / 0.32);
                for (int y = (int) (s.y() - 9 - puff); y <= s.y() - 3; y++) {
                    double v = Math.abs(y - (s.y() - 9)) / Math.max(0.5, puff);
                    if (v + 0.55 * Hash.solid(x / 8.0, y / 6.0, z / 8.0, 37) < 0.72 && p.get(x, y, z).isAir()) p.raw(x, y, z, cloud);
                }
            }
        }
        for (ReachMap.Site s : near) dress(p, k, s, x0, z0);
        for (ReachMap.Road r : ReachMap.UPPER_ROADS) road(p, k, r, x0, z0);
    }

    /** What stands on an island. */
    private static void dress(Pen p, Look k, ReachMap.Site s, int x0, int z0) {
        // Trees and flowers off the level ground.
        for (int cx = Math.floorDiv(x0, 9) - 1; cx <= Math.floorDiv(x0 + 15, 9) + 1; cx++) for (int cz = Math.floorDiv(z0, 9) - 1; cz <= Math.floorDiv(z0 + 15, 9) + 1; cz++) {
            double h = Hash.of(cx, s.x(), cz, 38);
            if (h > (s.kind() == ReachMap.Kind.GROVE ? 0.7 : 0.26)) continue;
            int x = cx * 9 + (int) (Hash.of(cx, 1, cz, 39) * 8), z = cz * 9 + (int) (Hash.of(cx, 2, cz, 39) * 8);
            double u = edge(s, x, z);
            if (u > 0.86 || s.off(x, z) < s.flat() + 4 || onRoad(x, z)) continue;
            Buildings.tree(p.at(0, 0, 0, 0), x, (int) Math.round(top(s, u, x, z)) + 1, z, (long) (h * 1e6), true);
        }
        p.at(0, 0, 0, 0).paint(x0, 0, z0, x0 + 15, 0, z0 + 15, (x, y, z) -> {
            double h = Hash.of(x, 5, z, 40), u;
            if (h < 0.05 && s.off(x, z) > s.flat() + 2 && (u = edge(s, x, z)) < 0.95) {
                int t = (int) Math.round(top(s, u, x, z));
                if (p.get(x, t, z).is(ReachBlocks.CLOUDTURF.get()) && p.get(x, t + 1, z).isAir()) p.raw(x, t + 1, z,
                        (h < 0.02 ? Blocks.WHITE_TULIP : h < 0.03 ? Blocks.OXEYE_DAISY : Blocks.SHORT_GRASS).defaultBlockState());
            }
            return null;
        });
        // One place at the rim where the light runs over.
        if (s.r() > 26) for (int i = 0; i < 2 + (int) (s.r() / 40); i++) {
            double a = Hash.of(s.x(), i, s.z(), 42) * Math.PI * 2;
            int lx = s.x() + (int) (Math.cos(a) * s.r() * 0.9), lz = s.z() + (int) (Math.sin(a) * s.r() * 0.9);
            if (onRoad(lx, lz)) continue;
            BlockState fall = ReachBlocks.LIGHTFALL.get().defaultBlockState();
            p.at(0, 0, 0, 0).drum(lx, lz, 2.2, Math.max(8, s.y() - 70), s.y() + 4, 0, (x, y, z) -> {
                double fray = (s.y() - y) / 70.0;
                return Hash.of(x, y / 3, z, 43) < fray * 0.9 ? null : fall;
            });
        }
        p.at(s.x(), s.y(), s.z(), (int) (Hash.of(s.x(), 0, s.z(), 44) * 4));
        switch (s.kind()) {
            case TOWN -> Buildings.town(p, k, s);
            case TOWER -> Buildings.vigil(p, k, s);
            case ARRIVAL -> Buildings.wreck(p.at(s.x(), s.y(), s.z(), 0), k);
            case HOME -> Buildings.brokenRing(p.at(s.x() + 22, s.y(), s.z() + 30, 2), k);
            case HALL -> Buildings.ruinedHall(p, k, s.r() > 50 ? 15 : 9, s.r() > 50 ? 20 : 12, true);
            case COLONNADE -> Buildings.colonnade(p, k, 3);
            case ARCH -> Buildings.arch(p, k, 9);
            case POOL -> {
                p.drum(0, 0, 9, 0, 0, 0, (x, y, z) -> k.wall);
                p.drum(0, 0, 7.5, 0, 0, 0, (x, y, z) -> Blocks.WATER.defaultBlockState());
                p.drum(0, 0, 7.5, -1, -1, 0, (x, y, z) -> k.tile);
                Buildings.statue(p, k, 0, 0, 0, 1);
            }
            default -> { }
        }
    }

    private static boolean onRoad(int x, int z) {
        for (ReachMap.Road r : ReachMap.UPPER_ROADS) if (r.off(x, z) < 8) return true;
        return false;
    }

    /** A white causeway on hanging arches, its rail broken in places. */
    static void road(Pen p, Look k, ReachMap.Road r, int x0, int z0) {
        double len = r.length();
        if (Math.min(r.off(x0, z0), Math.min(r.off(x0 + 15, z0), Math.min(r.off(x0, z0 + 15), r.off(x0 + 15, z0 + 15)))) > 28) return;
        double nx = -(r.b().z() - r.a().z()) / len, nz = (r.b().x() - r.a().x()) / len;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            double t = r.along(x, z), side = (x - r.a().x()) * nx + (z - r.a().z()) * nz, s = t * len;
            if (Math.abs(side) > 4.5 || s < r.a().flat() * 0.9 || s > len - r.b().flat() * 0.9) continue;
            double h = r.height(t);
            int b = (int) Math.floor(h);
            boolean rim = Math.abs(side) > 3.4;
            double arch = Math.abs(((s / 26) % 1) * 2 - 1);
            int depth = 1 + (int) Math.round(arch * arch * arch * (k.above ? 9 : 26));
            for (int y = b - depth; y <= b; y++) if (y == b || p.get(x, y, z).isAir()) {
                if (y < b - 1 && Math.abs(side) > 3.4) continue;
                p.raw(x, y, z, y == b ? rim ? k.plain : Math.abs(side) < 0.7 ? k.tile : k.worn(x, 0, z) : k.worn(x, y, z));
            }
            for (int y = b + 1; y <= b + 5; y++) p.raw(x, y, z, Buildings.AIR);
            if (h > b) p.raw(x, b + 1, z, k.step(false));
            if (rim && Hash.flat(x / 6.0, z / 6.0, 45) > -0.35) {
                p.raw(x, b + 1, z, k.wall);
                if (Math.floorMod((int) s, 13) == 0) {
                    p.raw(x, b + 2, z, k.pillar);
                    p.raw(x, b + 3, z, k.above ? k.light : k.lantern(false));
                }
            }
        }
    }
}
