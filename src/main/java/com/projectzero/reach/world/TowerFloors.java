package com.projectzero.reach.world;

import com.projectzero.reach.ReachBlocks;
import com.projectzero.reach.Realm;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The floors of the towers, each a small world of its own: three above that climb toward the Hall of Hours, three below that
 * sink toward the black hall. A floor runs along x: the gate back, the way, the keeper's ring, the gate on.
 */
final class TowerFloors {
    private TowerFloors() {}

    static void make(Pen p, int x0, int z0) {
        int cell = ReachMap.cell(x0 + 8, z0 + 8);
        if (cell < 0) return;
        Realm r = cell < 4 ? Realm.UPPER : Realm.UNDER;
        int k = cell & 3, dx = x0 - ReachMap.floorX(r, k), dz = z0 - ReachMap.FLOOR_Z;
        if (Math.max(Math.abs(dx + 8), Math.abs(dz + 8)) > 210) return;
        Look l = Look.of(r == Realm.UPPER);
        int y = ReachMap.floorY(r, k);
        p.at(ReachMap.floorX(r, k), y, ReachMap.FLOOR_Z, 0);
        if (r == Realm.UPPER) switch (k) {
            case 0 -> orchard(p, l, dx, dz);
            case 1 -> shallows(p, l, dx, dz);
            case 2 -> stormStair(p, l, dx, dz);
            default -> hallOfHours(p, l);
        } else switch (k) {
            case 0 -> barrows(p, l, dx, dz);
            case 1 -> foundry(p, l, dx, dz);
            case 2 -> drowned(p, l, dx, dz);
            default -> blackHall(p, l);
        }
        if (k < 3) {
            ring(p, l, ReachMap.ARENA, ReachMap.rise(r, k, ReachMap.ARENA));
            gates(p, l, ReachMap.rise(r, k, ReachMap.ON));
        }
    }

    /** Both gates: the one back at the start, the one on behind the keeper. They stand across the way, so they are drawn turned. */
    private static void gates(Pen p, Look l, int farY) {
        Pen q = p;
        int[] at = {ReachMap.BACK, 0, ReachMap.ON, farY};
        for (int i = 0; i < 2; i++) {
            int gx = at[i * 2], gy = at[i * 2 + 1];
            q.drum(gx, 0, 9, gy - 2, gy, 0, (x, y, z) -> (int) Math.hypot(x - gx, z) % 4 == 0 ? l.tile : l.wall);
            q.drum(gx, 0, 9, gy + 1, gy + 11, 0, (x, y, z) -> Buildings.AIR);
            turned(q, l, gx, gy + 1);
        }
    }

    private static void turned(Pen p, Look l, int gx, int gy) {
        BlockState pane = (l.above ? ReachBlocks.VIGIL_GATE : ReachBlocks.CINDER_GATE).get().defaultBlockState().setValue(com.projectzero.reach.FloorGateBlock.AXIS, Direction.Axis.Z);
        p.paint(gx - 1, gy, -4, gx + 1, gy + 9, 4, (x, y, z) -> {
            int a = Math.abs(z), h = y - gy;
            if (a <= 1 && h <= 5 || a == 2 && h <= 4) return x == gx ? pane : Buildings.AIR;
            if (a == 4) return h <= 7 ? h % 3 == 2 ? l.tile : l.pillar : h == 8 ? l.step(false) : null;
            if (h <= 7) return h == 6 && a == 0 ? l.accent : l.wall;
            return a <= 2 && h == 8 || a == 0 && h == 9 ? x == gx ? l.accent : l.step(false) : null;
        });
    }

    /** The level round where a floor's keeper waits, marked by eight stones. */
    private static void ring(Pen p, Look l, int cx, int gy) {
        int r = ReachMap.ARENA_R;
        p.drum(cx, 0, r, gy, gy, 0, (x, y, z) -> {
            int d = (int) Math.hypot(x - cx, z);
            return d == r || d == r - 1 ? l.wall : d == 14 || d == 6 ? l.tile : Hash.of(x, 0, z, 71) < 0.5 ? l.plain : l.wall;
        });
        p.drum(cx, 0, r, gy - 3, gy - 1, 0, (x, y, z) -> l.plain);
        p.drum(cx, 0, r, gy + 1, gy + 18, 0, (x, y, z) -> Buildings.AIR);
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) * Math.PI / 4;
            int x = cx + (int) Math.round(Math.cos(a) * (r + 1)), z = (int) Math.round(Math.sin(a) * (r + 1));
            p.greatColumn(x, z, gy - 1, gy + 11, (u, v, w) -> l.worn(u, v, w), (u, v, w) -> l.tile);
            if (l.above) p.cone(x, z, 1.6, gy + 12, 6, (u, v, w) -> l.accent);
            else p.cone(x, z, 2.2, gy + 12, 9, (u, v, w) -> l.plain);
        }
    }

    /** The way between arrival and ring. */
    private static void way(Pen p, Look l, int gy) {
        p.paint(ReachMap.BACK, gy, -3, ReachMap.ON, gy, 3, (x, y, z) -> {
            double c = 2 * Math.sin(x / 13.0) * 0.4;
            return Math.abs(z - c) < 2.6 && Hash.of(x, 0, z, 72) > 0.1 ? Math.abs(z - c) < 0.8 ? l.tile : l.wall : null;
        });
    }

    // ------------------------------------------------------------------ above

    /** 1: an orchard on one great island, in a morning that does not end. */
    private static void orchard(Pen p, Look l, int dx, int dz) {
        BlockState rock = ReachBlocks.CLOUDSTONE.get().defaultBlockState(), gold = ReachBlocks.GILDED_CLOUDSTONE.get().defaultBlockState(), cloud = ReachBlocks.CLOUDBANK.get().defaultBlockState();
        for (int x = dx; x < dx + 16; x++) for (int z = dz; z < dz + 16; z++) {
            double u = edge(x, z);
            if (u >= 1) continue;
            int top = orchardTop(x, z, u), low = (int) (top - 44 * Math.pow(1 - u * u, 0.7) * (1 + 0.3 * Hash.flat(x / 9.0, z / 9.0, 73)) - 3);
            for (int y = low; y <= top; y++) p.set(x, y, z, y == top ? l.ground : y < low + 3 ? cloud : Math.abs(Hash.solid(x / 13.0, y / 9.0, z / 13.0, 74)) < 0.04 ? gold : rock);
            double h = Hash.of(x, 1, z, 75);
            if (h < 0.06) p.set(x, top + 1, z, (h < 0.02 ? Blocks.OXEYE_DAISY : h < 0.03 ? Blocks.DANDELION : Blocks.SHORT_GRASS).defaultBlockState());
        }
        for (int i = -13; i <= 13; i++) for (int j = -13; j <= 13; j++) {
            int x = i * 9 + (j & 1) * 4, z = j * 9;
            if (Math.abs(x - dx - 8) > 14 || Math.abs(z - dz - 8) > 14) continue;
            double u = edge(x, z);
            if (u > 0.88 || Math.abs(z) < 7 || Math.hypot(x - ReachMap.ARENA, z) < 33 || Math.hypot(x - ReachMap.BACK, z) < 14 || Math.hypot(x - ReachMap.ON, z) < 14 || Hash.of(i, 0, j, 76) > 0.7) continue;
            Buildings.tree(p, x, orchardTop(x, z, u) + 1, z, (long) (Hash.of(i, 1, j, 76) * 1e6), true);
        }
        way(p, l, 0);
        int ox = ReachMap.floorX(Realm.UPPER, 0), oy = ReachMap.floorY(Realm.UPPER, 0);
        Buildings.ruinedHall(p.at(ox - 30, oy, ReachMap.FLOOR_Z + 52, 0), l, 11, 15, true);
        Buildings.colonnade(p.at(ox - 48, oy, ReachMap.FLOOR_Z - 44, 1), l, 3);
        p.at(ox, oy, ReachMap.FLOOR_Z, 0);
    }

    private static double edge(int x, int z) { return Math.hypot(x, z) / (126 + 14 * Hash.flat(x / 21.0, z / 21.0, 77)); }

    private static int orchardTop(int x, int z, double u) {
        double wild = Math.max(0, Math.min(1, (Math.abs(z) - 7) / 18.0));
        return (int) Math.round(wild * (5 * Hash.hills(x / 30.0, z / 30.0, 78) + 1.5) - 5 * Math.pow(u, 8));
    }

    /** 2: a sheet of water one step deep over white floors, with a drowned city standing in it. */
    private static void shallows(Pen p, Look l, int dx, int dz) {
        for (int x = dx; x < dx + 16; x++) for (int z = dz; z < dz + 16; z++) {
            double u = edge(x, z);
            if (u >= 1) continue;
            boolean isle = Hash.flat(x / 12.0, z / 12.0, 79) > 0.62;
            for (int y = -14 - (int) (18 * (1 - u)); y <= 0; y++) p.set(x, y, z, y == 0 ? isle || u > 0.97 ? l.wall : Blocks.WATER.defaultBlockState()
                    : y == -1 ? Math.floorMod(x, 8) == 0 || Math.floorMod(z, 8) == 0 ? l.tile : l.plain : y < -3 ? ReachBlocks.CLOUDSTONE.get().defaultBlockState() : l.wall);
        }
        for (int i = -7; i <= 7; i++) for (int j = -7; j <= 7; j++) {
            int x = i * 16, z = j * 16 + 8;
            if (Math.hypot(x, z) > 112 || Math.abs(x - dx - 8) > 22 || Math.abs(z - dz - 8) > 22 || Math.hypot(x - ReachMap.ARENA, z) < 34 || Math.hypot(x - ReachMap.BACK, z) < 14 || Math.hypot(x - ReachMap.ON, z) < 14) continue;
            double h = Hash.of(i, 0, j, 80);
            if (h < 0.35) p.greatColumn(x, z, -1, h < 0.12 ? 5 : 15, (a, y, b) -> l.worn(a, y, b), (a, y, b) -> l.tile);
            else if (h < 0.5) Buildings.statue(p, l, x, 0, z, 2);
            else if (h < 0.62) p.wheel(x, 0, z - 1, z + 1, 7, 1.2, (a, y, b) -> y < -1 ? null : l.worn(a, y, b));
        }
        way(p, l, 0);
        p.loot(-20, 1, 40, Blocks.CHEST.defaultBlockState(), "chests/upper_reach");
        p.box(-21, 0, 39, -19, 0, 41, l.wall);
    }

    /** 3: stairs from rock to rock, up through a storm that hangs still. */
    private static void stormStair(Pen p, Look l, int dx, int dz) {
        Realm r = Realm.UPPER;
        BlockState rock = ReachBlocks.CLOUDSTONE.get().defaultBlockState(), cloud = ReachBlocks.CLOUDBANK.get().defaultBlockState();
        for (int x = Math.max(dx, ReachMap.BACK); x < dx + 16 && x <= ReachMap.ON; x++) {
            double exact = Math.max(0, Math.min(1, (x + 84) / 116.0)) * 64, h = Math.round(exact * 2) / 2.0;
            int b = (int) Math.floor(h);
            for (int z = Math.max(dz, -4); z < dz + 16 && z <= 4; z++) {
                boolean rim = Math.abs(z) == 4;
                double arch = Math.abs(((x + 200) / 22.0 % 1) * 2 - 1);
                for (int y = b - 1 - (int) (arch * arch * 7); y <= b; y++) p.set(x, y, z, y == b ? rim ? l.plain : z == 0 ? l.tile : l.wall : l.worn(x, y, z));
                if (rim ? Hash.flat(x / 5.0, z, 81) > -0.3 : h > b) p.set(x, b + 1, z, rim ? l.wall : l.step(false));
                if (rim && Math.floorMod(x, 14) == 0) {
                    p.set(x, b + 2, z, l.pillar);
                    p.set(x, b + 3, z, l.light);
                }
            }
        }
        // Rocks beside and under the stair, some with a landing.
        for (int i = 0; i < 26; i++) {
            int cx = -100 + (int) (Hash.of(i, 0, 0, 82) * 200), cz = (int) ((Hash.of(i, 1, 0, 82) - 0.5) * 170);
            double rr = 6 + 13 * Hash.of(i, 2, 0, 82);
            if (Math.abs(cz) < rr + 8 || Math.hypot(cx - ReachMap.ARENA, cz) < rr + 34) continue;
            int cy = ReachMap.rise(r, 2, cx) - 6 + (int) (Hash.of(i, 3, 0, 82) * 30);
            blob(p, l, cx, cy, cz, rr, rock, cloud);
            if (rr > 13) Buildings.arch(p.at(ReachMap.floorX(r, 2) + cx, ReachMap.floorY(r, 2) + cy, ReachMap.FLOOR_Z + cz, i & 1), l, 7);
            p.at(ReachMap.floorX(r, 2), ReachMap.floorY(r, 2), ReachMap.FLOOR_Z, 0);
        }
        blob(p, l, ReachMap.ARENA, 63, 0, 34, rock, cloud);
        blob(p, l, ReachMap.ON, 63, 0, 15, rock, cloud);
        blob(p, l, ReachMap.BACK, -1, 0, 16, rock, cloud);
    }

    private static void blob(Pen p, Look l, int cx, int cy, int cz, double r, BlockState rock, BlockState cloud) {
        int n = (int) Math.ceil(r * 1.25);
        p.paint(cx - n, cy - (int) (r * 0.9), cz - n, cx + n, cy, cz + n, (x, y, z) -> {
            double u = Math.hypot(x - cx, z - cz) / (r * (1 + 0.2 * Hash.flat(x / 7.0, z / 7.0, 83))), deep = (cy - y) / (r * 0.85);
            if (u * u + deep * deep > 1) return null;
            return y == cy ? l.ground : u * u + deep * deep > 0.78 ? cloud : Math.abs(Hash.solid(x / 9.0, y / 7.0, z / 9.0, 84)) < 0.05 ? ReachBlocks.GILDED_CLOUDSTONE.get().defaultBlockState() : rock;
        });
    }

    // Half sizes of the Hall of Hours, and its height.
    static final int NAVE_X = 36, NAVE_Z = 23, NAVE_Y = 50;

    /** 4: the Hall of Hours. A nave with its last wall torn open on the dark, and four pillars that hold a judge's chains. */
    private static void hallOfHours(Pen p, Look l) {
        p.box(-NAVE_X - 3, -4, -NAVE_Z - 3, NAVE_X + 9, -1, NAVE_Z + 3, l.plain);
        p.paint(-NAVE_X - 3, 0, -NAVE_Z - 3, NAVE_X + 9, 0, NAVE_Z + 3, (x, y, z) -> {
            // The face of a clock is laid into the floor.
            double d = Math.hypot(x - 12, z), a = Math.atan2(z, x - 12);
            if (d < 21) {
                if (d > 19.4 || d > 13 && d < 14) return l.tile;
                double hour = Math.abs(Math.floorMod((int) Math.round(Math.toDegrees(a)) + 15, 30) - 15);
                return d > 14 && hour * d / 57 < 0.8 ? l.accent : d < 3 ? l.accent : (x + z & 1) == 0 ? l.wall : l.plain;
            }
            return Math.floorMod(x, 6) == 0 || Math.floorMod(z, 6) == 0 ? l.tile : l.plain;
        });
        for (int side = -1; side <= 1; side += 2) {
            int s = side;
            p.paint(-NAVE_X - 3, 1, s * (NAVE_Z + 1), NAVE_X + 3, NAVE_Y, s * (NAVE_Z + 3), (x, y, z) -> null);
            p.paint(-NAVE_X - 3, 1, s > 0 ? NAVE_Z + 1 : -NAVE_Z - 3, NAVE_X + 3, NAVE_Y, s > 0 ? NAVE_Z + 3 : -NAVE_Z - 1, (x, y, z) -> {
                int bay = Math.floorMod(x + 36, 12);
                boolean window = bay >= 3 && bay <= 9 && y >= 9 && y <= 36 - Math.abs(bay - 6) * 2;
                if (window) return Math.abs(z) == NAVE_Z + 2 ? bay == 6 || y % 7 == 0 ? l.pillar : l.pane(Direction.Axis.X) : Buildings.AIR;
                return y % 16 == 0 ? l.tile : bay == 0 ? l.pillar : l.worn(x, y, z);
            });
            // Great columns down the nave, carrying ribs.
            for (int x = -30; x <= 30; x += 12) {
                p.greatColumn(x, s * 18, 1, 34, (a, y, b) -> y % 11 == 0 ? l.tile : l.wall, (a, y, b) -> l.tile);
                p.set(x, 12, s * 15, l.light);
                p.set(x, 13, s * 15, l.stair(s > 0 ? Direction.SOUTH : Direction.NORTH, true));
                p.box(x, 11, s * 15, x, 11, s * 16, l.wall);
                for (int j = 0; j <= 18; j++) {
                    int y = 35 + (int) Math.round(12 * Math.sin(j / 18.0 * Math.PI / 2));
                    p.box(x - 1, y, s * (18 - j), x + 1, y + 1, s * (18 - j), l.wall);
                }
            }
        }
        p.paint(-NAVE_X - 3, 1, -NAVE_Z - 3, -NAVE_X, NAVE_Y, NAVE_Z + 3, (x, y, z) -> {
            if (Math.abs(z) <= 5 && y <= 11 - Math.max(0, Math.abs(z) - 3)) return Buildings.AIR;
            double rose = Math.hypot(z, y - 30);
            if (rose < 10) return x == -NAVE_X - 1 ? rose < 2 || Math.abs(rose - 6) < 0.6 || Math.floorMod((int) Math.toDegrees(Math.atan2(y - 30, z)), 30) < 5 ? l.accent : l.pane(Direction.Axis.Z) : Buildings.AIR;
            return y % 16 == 0 ? l.tile : l.worn(x, y, z);
        });
        // The far wall: whole at the sides, torn open in the middle.
        p.paint(NAVE_X, 1, -NAVE_Z - 3, NAVE_X + 3, NAVE_Y, NAVE_Z + 3, (x, y, z) -> {
            double gap = 9 + 5 * Math.sin(y / 6.0) + 3 * Hash.flat(y / 3.0, x, 85) + y * 0.1;
            return y > 3 && Math.abs(z) < gap ? null : l.worn(x, y, z);
        });
        for (int i = 0; i < 40; i++) {                                               // stones that never fell
            int x = NAVE_X + 4 + (int) (Hash.of(i, 0, 0, 86) * 34), y = 4 + (int) (Hash.of(i, 1, 0, 86) * 44), z = (int) ((Hash.of(i, 2, 0, 86) - 0.5) * 44), n = (int) (Hash.of(i, 3, 0, 86) * 3);
            p.box(x, y, z, x + n, y + n / 2, z + n, l.wall);
        }
        // Roof, open over the clock.
        p.paint(-NAVE_X - 3, NAVE_Y, -NAVE_Z - 3, NAVE_X + 3, NAVE_Y + 1, NAVE_Z + 3, (x, y, z) -> Math.hypot(x - 12, z) < 14 + 3 * Hash.flat(x / 4.0, z / 4.0, 87) ? null : l.wall);
        Buildings.statue(p, l, 32, 1, 0, 3);
        p.drum(32, 0, 5, 1, 1, 0, (x, y, z) -> l.tile);
        // The pillars of his chains.
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) {
            int x = 12 + a * 13, z = b * 13;
            p.drum(x, z, 2.2, 1, 20, 0, (u, y, w) -> y % 5 == 0 ? l.accent : l.pillar);
            p.drum(x, z, 3.0, 1, 2, 0, (u, y, w) -> l.tile);
            p.drum(x, z, 3.0, 20, 21, 0, (u, y, w) -> l.tile);
        }
        // An outer ledge and the gate back.
        p.paint(-NAVE_X - 16, -4, -9, -NAVE_X - 4, 0, 9, (x, y, z) -> y == 0 && (x + z) % 5 == 0 ? l.tile : l.wall);
        turned(p, l, -NAVE_X - 10, 1);
    }

    // ------------------------------------------------------------------ below

    /** Black cliffs that shut a floor in. True if the column is cliff. */
    private static boolean cliff(Pen p, Look l, int x, int z, int foot) {
        double d = Math.hypot(x, z) + 7 * Hash.flat(x / 13.0, z / 13.0, 91);
        if (d < 126 || d > 172) return false;
        int high = (int) Math.min(74, 8 + (d - 126) * 5 + 9 * Hash.flat(x / 5.0, z / 5.0, 92));
        for (int y = foot - 6; y <= high; y++) p.set(x, y, z, Hash.of(x, y, z, 93) < 0.012 ? l.light : Math.floorMod(y, 11) < 2 ? Blocks.SMOOTH_BASALT.defaultBlockState() : l.plain);
        return true;
    }

    /** 1: dunes of ash over the bones of what burned here. */
    private static void barrows(Pen p, Look l, int dx, int dz) {
        for (int x = dx; x < dx + 16; x++) for (int z = dz; z < dz + 16; z++) {
            if (Math.hypot(x, z) > 175 || cliff(p, l, x, z, -8)) continue;
            if (Math.hypot(x, z) > 150) continue;
            int top = barrowTop(x, z);
            for (int y = -8; y <= top; y++) p.set(x, y, z, y > top - 3 ? y == top && Hash.flat(x / 6.0, z / 6.0, 94) > 0.82 ? l.light : l.ground : l.plain);
        }
        way(p, l, 0);
        int ox = ReachMap.floorX(Realm.UNDER, 0), oy = ReachMap.floorY(Realm.UNDER, 0);
        for (int i = 0; i < 22; i++) {
            int x = -95 + (int) (Hash.of(i, 0, 0, 95) * 190), z = (int) ((Hash.of(i, 1, 0, 95) - 0.5) * 190);
            if (Math.abs(z) < 16 || Math.hypot(x, z) > 108 || Math.hypot(x - ReachMap.ARENA, z) < 42) continue;
            p.at(ox + x, oy + barrowTop(x, z), ReachMap.FLOOR_Z + z, i);
            if (i % 3 == 0) UnderLand.ribs(p, 6);
            else if (i % 3 == 1) Buildings.tree(p.at(0, 0, 0, 0), ox + x, oy + barrowTop(x, z) + 1, ReachMap.FLOOR_Z + z, i * 917L, false);
            else {
                p.drum(0, 0, 6, 0, 1, 0, (a, y, b) -> l.wall);
                p.dome(0, 0, 5, 2, 0.8, 1.2, (a, y, b) -> b < -2 && Math.abs(a) < 2 && y < 5 ? null : l.worn(a, y, b));
                p.loot(0, 2, 2, Blocks.CHEST.defaultBlockState(), "chests/under_reach");
            }
        }
        p.at(ox, oy, ReachMap.FLOOR_Z, 0);
    }

    private static int barrowTop(int x, int z) {
        double wild = Math.max(0, Math.min(1, (Math.abs(z) - 5) / 16.0));
        double crest = 1 - Math.abs(Hash.flat((x + z * 0.4) / 24.0, z / 50.0, 96));
        return (int) Math.round(wild * (9 * crest * crest + 3 * Hash.flat(x / 17.0, z / 17.0, 97)));
    }

    /** 2: iron walks over a lake of fire, under chains that still turn nothing. */
    private static void foundry(Pen p, Look l, int dx, int dz) {
        for (int x = dx; x < dx + 16; x++) for (int z = dz; z < dz + 16; z++) {
            if (Math.hypot(x, z) > 175 || cliff(p, l, x, z, -16) || Math.hypot(x, z) > 150) continue;
            for (int y = -18; y <= -9; y++) p.set(x, y, z, y > -14 ? Blocks.LAVA.defaultBlockState() : l.plain);
        }
        p.paint(ReachMap.BACK, 0, -4, ReachMap.ON, 1, 4, (x, y, z) -> y == 0 ? Math.abs(z) == 4 ? l.wall : z == 0 ? l.tile : Hash.of(x, 0, z, 98) < 0.06 ? null : l.wall
                : Math.abs(z) == 4 && Math.floorMod(x, 3) != 0 && Hash.of(x, 1, z, 98) > 0.2 ? Blocks.IRON_BARS.defaultBlockState().setValue(net.minecraft.world.level.block.IronBarsBlock.EAST, true).setValue(net.minecraft.world.level.block.IronBarsBlock.WEST, true) : null);
        for (int x = -90; x <= 90; x += 20) for (int z = -3; z <= 3; z += 6) p.box(x - 1, -14, z - 1, x + 1, -1, z + 1, l.pillar);
        for (int i = 0; i < 9; i++) {
            int cx = -84 + i * 19, cz = (i % 2 == 0 ? 1 : -1) * (26 + (int) (Hash.of(i, 0, 0, 99) * 34)), r = 7 + (int) (Hash.of(i, 1, 0, 99) * 5), dir = Integer.signum(cz);
            if (Math.hypot(cx - ReachMap.ARENA, cz) < 27 + r) continue;
            p.drum(cx, cz, r, -16, 0, 0, (x, y, z) -> y == 0 ? l.tile : y % 5 == 0 ? l.pillar : l.wall);
            p.paint(cx - 1, 0, Math.min(dir * 4, cz), cx + 1, 0, Math.max(dir * 4, cz), (x, y, z) -> l.wall);
            if (i % 3 == 0) {                                                      // a crucible on its chains
                p.drum(cx, cz, 4.5, 5, 9, 1.2, (x, y, z) -> l.pillar);
                p.drum(cx, cz, 4.5, 4, 4, 0, (x, y, z) -> l.pillar);
                p.drum(cx, cz, 3.2, 5, 8, 0, (x, y, z) -> Blocks.LAVA.defaultBlockState());
                for (int s = -4; s <= 4; s += 8) for (int y = 10; y < 40; y++) p.set(cx + s, y, cz, Buildings.CHAIN);
            } else if (i % 3 == 1) {
                p.cone(cx, cz, 5, 1, 24, (x, y, z) -> Hash.of(x, y, z, 100) < 0.08 ? l.light : l.worn(x, y, z));
            } else {
                p.set(cx, 1, cz, Blocks.ANVIL.defaultBlockState());
                p.loot(cx + 2, 1, cz + 2, Blocks.CHEST.defaultBlockState(), "chests/under_reach");
                Buildings.lamp(p, l, cx - 3, cz);
            }
        }
        for (int i = 0; i < 6; i++) Buildings.chain(p, l, -110 + i * 40, 60, -110, -70 + i * 34, 44, 110, 26);
        p.drum(ReachMap.ARENA, 0, 26, -16, -4, 0, (x, y, z) -> y % 5 == 0 ? l.pillar : l.wall);
    }

    /** 3: black water under a roof of rock. The lanterns along the way are the only light. */
    private static void drowned(Pen p, Look l, int dx, int dz) {
        for (int x = dx; x < dx + 16; x++) for (int z = dz; z < dz + 16; z++) {
            double d = Math.hypot(x, z);
            if (d > 175) continue;
            int roof = 34 + (int) (10 * Hash.hills(x / 22.0, z / 22.0, 101)) - (int) (9 * Math.pow(Math.max(0, Hash.flat(x / 5.0, z / 5.0, 102)), 3));
            for (int y = roof; y < roof + 14; y++) p.set(x, y, z, l.plain);
            if (cliff(p, l, x, z, -8) || d > 150) continue;
            boolean land = Hash.hills(x / 26.0, z / 26.0, 103) > 0.12 || Math.abs(z) < 5;
            for (int y = -8; y <= 0; y++) p.set(x, y, z, y > -3 && !land ? Blocks.WATER.defaultBlockState() : y == 0 ? Hash.of(x, 0, z, 104) < 0.3 ? l.ground : Blocks.SMOOTH_BASALT.defaultBlockState() : l.plain);
        }
        way(p, l, 0);
        for (int i = -12; i <= 12; i++) for (int j = -12; j <= 12; j++) {
            int x = i * 10 + (int) (Hash.of(i, 0, j, 105) * 6), z = j * 10 + (int) (Hash.of(i, 1, j, 105) * 6);
            if (Math.abs(x - dx - 8) > 13 || Math.abs(z - dz - 8) > 13 || Math.abs(z) < 7 || Math.hypot(x, z) > 118 || Math.hypot(x - ReachMap.ARENA, z) < 32 || Hash.of(i, 2, j, 105) > 0.55) continue;
            double h = Hash.of(i, 3, j, 105);
            p.drum(x, z, 1.5 + h * 1.6, -4, h > 0.6 ? 44 : 4 + (int) (h * 26), 0, (a, y, b) -> Pen.along(Blocks.BASALT.defaultBlockState(), Direction.Axis.Y));
        }
        for (int x = -88; x <= 26; x += 19) Buildings.lamp(p, l, x, x % 2 == 0 ? 5 : -5);
        p.loot(-30, 1, -38, Blocks.CHEST.defaultBlockState(), "chests/under_reach");
        p.box(-31, 0, -39, -29, 0, -37, l.wall);
    }

    /** 4: a hall sixty long, fifty wide and thirty high with nothing in it. The Loom will hang here. */
    private static void blackHall(Pen p, Look l) {
        p.box(-33, -4, -28, 33, -1, 28, l.plain);
        p.paint(-33, 0, -28, 33, 0, 28, (x, y, z) -> Math.floorMod(x, 9) == 0 || Math.floorMod(z, 9) == 0 ? l.tile : l.plain);
        p.walls(-33, 1, -28, 33, 31, 28, (x, y, z) -> l.worn(x, y, z));
        p.walls(-32, 1, -27, 32, 31, 27, (x, y, z) -> y % 10 == 0 ? l.tile : Math.floorMod(Math.abs(x) == 32 ? z : x, 9) == 0 ? l.pillar : l.plain);
        p.air(-31, 1, -26, 31, 30, 26);
        p.box(-33, 31, -28, 33, 33, 28, l.plain);
        for (int x = -27; x <= 27; x += 18) for (int z = -25; z <= 25; z += 50) {
            p.set(x, 1, z, l.wall);
            p.set(x, 2, z, l.lantern(false));
        }
        turned(p, l, -31, 1);
        p.box(-33, 1, -4, -32, 11, 4, l.wall);
    }
}
