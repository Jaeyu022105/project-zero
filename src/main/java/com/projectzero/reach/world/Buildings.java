package com.projectzero.reach.world;

import com.projectzero.reach.FloorGateBlock;
import com.projectzero.reach.ReachBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Everything that is built in the two realms. The front of a building looks to -z; y 0 is the ground block it stands on. */
final class Buildings {
    private Buildings() {}

    static final BlockState AIR = Blocks.AIR.defaultBlockState();
    static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();

    // ------------------------------------------------------------------ towns

    static void town(Pen p, Look k, ReachMap.Site s) {
        // Streets: a round square, two rings and eight spokes, laid flush with the ground.
        p.at(s.x(), s.y(), s.z(), 0).paint(-90, 0, -90, 90, 0, 90, (x, y, z) -> {
            double d = Math.hypot(x, z), a = Math.atan2(z, x);
            if (d > 90) return null;
            double spoke = Math.abs(Math.sin(a * 4)) * d / 4;
            boolean street = d < 26 || d > 36 && d < 41 || d > 78 && d < 82 || spoke < 2.6;
            if (!street) return null;
            if (d < 26) return (int) d == 25 || (int) d == 14 ? k.plain : ((int) d / 4 + (int) Math.floor((a + Math.PI) * 8 / Math.PI)) % 2 == 0 ? k.tile : k.wall;
            return Hash.of(x, 0, z, 3) < 0.1 ? k.plain : k.wall;
        });
        // Lamp posts along the rings.
        for (int i = 0; i < 24; i++) {
            double a = (i + 0.5) * Math.PI / 12;
            lamp(p.at(s.x(), s.y(), s.z(), 0), k, (int) Math.round(Math.cos(a) * 43), (int) Math.round(Math.sin(a) * 43));
            if (i % 2 == 0) lamp(p, k, (int) Math.round(Math.cos(a) * 84), (int) Math.round(Math.sin(a) * 84));
        }
        for (ReachMap.Plot o : ReachMap.PLOTS) {
            p.at(s.x() + o.x(), s.y(), s.z() + o.z(), o.turn());
            switch (o.what()) {
                case ReachMap.HALL -> hall(p, k);
                case ReachMap.MARKET -> market(p, k);
                case ReachMap.HOUSE -> house(p, k, (int) (Hash.of(o.x(), 0, o.z(), 9) * 3));
                case ReachMap.SPIRE -> spire(p, k, 26 + (int) (Hash.of(o.x(), 0, o.z(), 10) * 14));
                case ReachMap.SHRINE -> shrine(p, k);
                default -> well(p, k);
            }
        }
        if (!k.above) wallRing(p.at(s.x(), s.y(), s.z(), 0), k);
    }

    static void lamp(Pen p, Look k, int x, int z) {
        p.set(x, 1, z, k.pillar);
        p.set(x, 2, z, k.pillar);
        p.set(x, 3, z, k.pillar);
        p.set(x, 4, z, k.above ? k.light : k.wall);
        if (!k.above) for (Direction d : Direction.Plane.HORIZONTAL) {
            p.set(x + d.getStepX(), 4, z + d.getStepZ(), k.stair(d.getOpposite(), true));
            p.set(x + d.getStepX() , 3, z + d.getStepZ(), k.lantern(true));
        } else p.set(x, 5, z, k.step(false));
    }

    /** The square's middle: light welling up in a stepped basin above, a fire bowl on chains below. */
    private static void well(Pen p, Look k) {
        p.drum(0, 0, 6, 1, 1, 0, (x, y, z) -> k.wall);
        p.drum(0, 0, 6, 1, 1, 1, (x, y, z) -> k.step(false));
        p.drum(0, 0, 4, 1, 1, 0, (x, y, z) -> k.above ? ReachBlocks.LIGHTFALL.get().defaultBlockState() : Blocks.LAVA.defaultBlockState());
        p.drum(0, 0, 4.6, 2, 2, 1, (x, y, z) -> k.wall);
        if (k.above) {
            p.column(0, 0, 1, 9, k.pillar, k.tile);
            p.drum(0, 0, 2, 10, 10, 0, (x, y, z) -> k.tile);
            p.drum(0, 0, 2.4, 9, 9, 1, (x, y, z) -> x == 0 && z == 0 ? null : ReachBlocks.LIGHTFALL.get().defaultBlockState());
            p.paint(-2, 2, -2, 2, 9, 2, (x, y, z) -> Math.abs(x) + Math.abs(z) == 2 ? ReachBlocks.LIGHTFALL.get().defaultBlockState() : null);
            p.wheel(0, 15, 0, 0, 3.4, 0.5, (x, y, z) -> k.accent);
            p.set(0, 11, 0, k.accent);
        } else {
            for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) {
                p.column(a * 5, b * 5, 1, 11, k.pillar, k.accent);
                for (int i = 1; i < 5; i++) p.set(a * (5 - i), 11 - i, b * (5 - i), CHAIN);
            }
            p.drum(0, 0, 2.3, 6, 6, 0, (x, y, z) -> k.wall);
            p.drum(0, 0, 2.3, 7, 7, 1, (x, y, z) -> k.accent);
            p.drum(0, 0, 1, 7, 7, 0, (x, y, z) -> Blocks.MAGMA_BLOCK.defaultBlockState());
            p.set(0, 8, 0, Blocks.FIRE.defaultBlockState());
        }
    }

    /** The great hall: a stepped platform, a porch of columns, a nave with a dome above or a smoke tower below. */
    static void hall(Pen p, Look k) {
        for (int i = 0; i < 3; i++) {
            int n = i;
            p.paint(-17 + i, 1 + i, -8 + i, 17 - i, 1 + i, 24 - i, (x, y, z) -> z == -8 + n && Math.abs(x) < 17 - n ? k.stair(Direction.SOUTH, false) : k.wall);
        }
        p.box(-13, 3, -4, 13, 3, 20, k.tile);
        p.air(-13, 4, -4, 13, 24, 20);
        for (int x = -12; x <= 12; x += 4) if (x != 0) p.column(x, -4, 4, 12, k.pillar, k.tile);
        p.walls(-13, 4, 0, 13, 13, 20, (x, y, z) -> {
            boolean window = (z == 20 || Math.abs(x) == 13) && y >= 6 && y <= 10 && Math.floorMod(z == 20 ? x : z, 4) == 2;
            if (z == 0 && Math.abs(x) <= 2 && y <= 9 - (Math.abs(x) == 2 ? 1 : 0)) return AIR;
            return window ? k.pane(z == 20 ? Direction.Axis.X : Direction.Axis.Z) : y == 13 ? k.tile : k.worn(x, y, z);
        });
        p.box(-14, 13, -5, 14, 13, 21, k.wall);
        for (int x = -14; x <= 14; x++) p.set(x, 13, -6, k.stair(Direction.SOUTH, true));
        for (int z = 4; z <= 16; z += 6) for (int x = -8; x <= 8; x += 16) {
            p.column(x, z, 4, 12, k.pillar, k.tile);
            p.set(x, 11, z + 1, k.lantern(true));
            p.set(x, 12, z + 1, k.tile);
        }
        if (k.above) {
            // The gable over the porch and a dome with a lantern on top.
            for (int i = 0; i < 6; i++) {
                int n = i;
                p.paint(-14 + 2 * i, 14 + i, -5, 14 - 2 * i, 14 + i, -2, (x, y, z) -> x <= -14 + 2 * n + 1 || x >= 14 - 2 * n - 1 ? k.wall : n > 0 && n < 5 && z == -5 ? k.tile : k.plain);
            }
            p.air(-8, 13, 2, 8, 13, 18);
            p.drum(0, 10, 9.4, 14, 16, 1.2, (x, y, z) -> y == 15 && Math.floorMod(x + z, 3) == 0 ? k.light : k.wall);
            p.dome(0, 10, 9.4, 17, 1.0, 1.2, (x, y, z) -> (int) Math.round(Math.toDegrees(Math.atan2(z - 10, x)) / 7.5) % 6 == 0 ? k.accent : k.plain);
            p.air(-8, 13, 3, 8, 16, 17);
            p.drum(0, 10, 9.4, 13, 16, 1.2, (x, y, z) -> y == 15 && Math.floorMod(x + z, 3) == 0 ? k.light : k.wall);
            p.drum(0, 10, 1.6, 26, 29, 1, (x, y, z) -> k.pillar);
            p.cone(0, 10, 2.4, 30, 7, (x, y, z) -> k.accent);
        } else {
            for (int x = -14; x <= 14; x++) for (int z : new int[]{-5, 21}) if (x % 2 == 0) p.set(x, 14, z, k.wall);
            for (int z = -5; z <= 21; z++) for (int x : new int[]{-14, 14}) if (z % 2 == 0) p.set(x, 14, z, k.wall);
            p.walls(-5, 14, 5, 5, 26, 15, (x, y, z) -> y > 20 && y < 25 && (x + z) % 3 == 0 ? k.pane(Math.abs(x) == 5 ? Direction.Axis.Z : Direction.Axis.X) : k.worn(x, y, z));
            p.air(-4, 13, 6, 4, 25, 14);
            p.box(-5, 26, 5, 5, 26, 15, k.wall);
            p.box(-1, 26, 9, 1, 26, 11, AIR);
            for (int a = -5; a <= 5; a += 10) for (int b = 5; b <= 15; b += 10) p.cone(a, b, 1.7, 27, 9, (x, y, z) -> k.plain);
            for (int a = -13; a <= 13; a += 26) for (int b = -4; b <= 20; b += 24) p.cone(a, b, 2.4, 14, 13, (x, y, z) -> k.plain);
            for (int y = 16; y <= 25; y++) p.set(0, y, 10, CHAIN);
            p.set(0, 15, 10, k.lantern(true));
        }
        // The seat at the far end, and the lamps.
        p.box(-4, 4, 15, 4, 4, 19, k.wall);
        for (int x = -4; x <= 4; x++) p.set(x, 4, 14, k.stair(Direction.SOUTH, false));
        p.box(-1, 5, 18, 1, 9, 19, k.tile);
        p.set(0, 5, 17, k.stair(Direction.SOUTH, false));
        for (int x = -3; x <= 3; x += 6) p.column(x, 18, 5, 8, k.pillar, k.light);
        for (int x = -11; x <= 11; x += 22) for (int z = 3; z <= 17; z += 7) p.set(x, 4, z, k.above ? k.light : Blocks.CAMPFIRE.defaultBlockState());
        p.loot(6, 5, 18, Blocks.CHEST.defaultBlockState(), k.above ? "chests/upper_reach" : "chests/under_reach");
        p.set(6, 4, 18, k.wall);
    }

    /** An open market under cloth: four stalls round a counter. */
    private static void market(Pen p, Look k) {
        p.box(-10, 0, -8, 10, 0, 8, k.tile);
        for (int x = -9; x <= 9; x += 6) for (int z = -7; z <= 7; z += 14) p.column(x, z, 1, 6, k.pillar, k.wall);
        p.paint(-10, 7, -8, 10, 9, 8, (x, y, z) -> y == 7 + (8 - Math.abs(z)) / 3 ? (Math.floorMod(x, 4) < 2 ? k.cloth : k.above ? Blocks.YELLOW_WOOL.defaultBlockState() : Blocks.BLACK_WOOL.defaultBlockState()) : null);
        for (int x = -7; x <= 7; x++) if (Math.abs(x) > 1) {
            p.set(x, 1, 3, Math.abs(x) == 2 || Math.abs(x) == 7 ? k.wall : k.wood);
            p.set(x, 2, 3, k.step(false));
        }
        for (int x = -8; x <= 8; x += 4) {
            p.set(x, 1, 6, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP));
            if (x % 8 == 0) p.set(x, 2, 6, k.above ? Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true) : Blocks.IRON_BLOCK.defaultBlockState());
        }
        p.loot(8, 1, 5, Blocks.BARREL.defaultBlockState(), k.above ? "chests/upper_reach" : "chests/under_reach");
        for (int x = -6; x <= 6; x += 6) p.set(x, 8, 0, k.lantern(true));
        for (int x = -6; x <= 6; x += 6) p.set(x, 9, 0, k.wood);
    }

    /** A home in three shapes, two rooms high, furnished. */
    private static void house(Pen p, Look k, int kind) {
        int w = 5 + kind % 2, d = 5, h = kind == 2 ? 11 : 9;
        p.box(-w - 1, 0, -d - 2, w + 1, 0, d + 1, k.wall);
        p.box(-w, 0, -d, w, 0, d, k.wood);
        p.air(-w, 1, -d, w, h + 6, d);
        p.walls(-w, 1, -d, w, h, d, (x, y, z) -> {
            if (z == -d && Math.abs(x) <= 0 && y <= 2) return AIR;
            if (z == -d && Math.abs(x) <= 1 && y <= 3) return k.pillar;
            boolean corner = Math.abs(x) == w && Math.abs(z) == d;
            boolean row = y == 2 || y == 3 || y == 6 || y == 7;
            if (corner) return k.pillar;
            if (row && Math.floorMod(Math.abs(z) == d ? x : z, 3) == 0 && !(z == -d && Math.abs(x) < 3 && y < 5)) return k.pane(Math.abs(z) == d ? Direction.Axis.X : Direction.Axis.Z);
            return y == 5 || y == h ? k.tile : k.worn(x, y, z);
        });
        p.set(0, 1, -d, Blocks.AIR.defaultBlockState());
        // Upper floor with a stairwell along the back wall.
        p.paint(-w + 1, 5, -d + 1, w - 1, 5, d - 1, (x, y, z) -> z == d - 1 && x > -w + 1 && x < -w + 6 ? null : k.wood);
        for (int i = 0; i < 5; i++) {
            p.set(-w + 1 + i, 1 + i, d - 1, k.stair(Direction.EAST, false));
            for (int y = 1; y <= i; y++) p.set(-w + 1 + i, y, d - 1, k.wall);
        }
        // Furniture.
        p.set(w - 1, 1, d - 1, Blocks.BOOKSHELF.defaultBlockState());
        p.set(w - 1, 2, d - 1, Blocks.BOOKSHELF.defaultBlockState());
        p.set(w - 1, 1, 0, k.wood);
        p.set(w - 1, 1, 1, Pen.stair(k.stairs, Direction.EAST, true));
        p.set(w - 2, 1, 0, k.stair(Direction.WEST, false));
        p.set(-w + 1, 1, -d + 1, k.above ? Blocks.CAULDRON.defaultBlockState() : Blocks.BLAST_FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, Direction.SOUTH));
        p.box(w - 3, 6, -d + 1, w - 1, 6, -d + 2, k.cloth);
        p.set(w - 1, 6, d - 1, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP));
        p.set(0, 4, 0, k.lantern(true));
        p.set(0, h - 1, 0, k.lantern(true));
        p.box(-w, h, -d, w, h, d, k.wall);
        if (kind == 2) {
            if (k.above) p.dome(0, 0, 5.2, h + 1, 1.0, 1, (x, y, z) -> (x == 0 || z == 0) ? k.accent : k.plain);
            else p.cone(0, 0, 5.6, h + 1, 14, (x, y, z) -> Hash.of(x, y, z, 8) < 0.06 ? k.light : k.plain);
        } else if (k.above) {
            for (int i = 0; i <= d + 1; i++) for (int side = -1; side <= 1; side += 2) {
                int z = side * (d + 1 - i), y = h + 1 + i;
                if (i <= d) p.paint(-w - 1, y, z, w + 1, y, z, (x, yy, zz) -> k.stair(zz < 0 ? Direction.SOUTH : Direction.NORTH, false));
                if (Math.abs(z) < d) { p.box(-w, h + 1, z, -w, y - 1, z, k.wall); p.box(w, h + 1, z, w, y - 1, z, k.wall); }
            }
            p.box(-w - 1, h + d + 2, 0, w + 1, h + d + 2, 0, k.step(false));
        } else {
            p.paint(-w - 1, h, -d - 1, w + 1, h + 1, d + 1, (x, y, z) -> Math.abs(x) <= w && Math.abs(z) <= d ? null : y == h ? k.stair(Math.abs(x) > w ? (x > 0 ? Direction.WEST : Direction.EAST) : z > 0 ? Direction.NORTH : Direction.SOUTH, true) : (x + z) % 2 == 0 ? k.wall : null);
            for (int a = -w; a <= w; a += 2 * w) for (int b = -d; b <= d; b += 2 * d) p.cone(a, b, 1.5, h + 1, 7, (x, y, z) -> k.plain);
            p.box(w - 2, h + 1, d - 2, w - 1, h + 5, d - 1, k.wall);
            p.set(w - 2, h + 6, d - 2, Blocks.CAMPFIRE.defaultBlockState());
        }
        p.set(-1, 4, -d - 1, k.lantern(true));
        p.set(-1, 5, -d - 1, k.stair(Direction.SOUTH, true));
    }

    /** A slim tower: a ring of gold round its head above, a cage of fire below. */
    private static void spire(Pen p, Look k, int high) {
        p.drum(0, 0, 4.6, 0, 2, 0, (x, y, z) -> k.wall);
        p.drum(0, 0, 3.4, 1, high, 0, (x, y, z) -> {
            boolean slit = Math.floorMod(y, 7) > 3 && (Math.abs(x) >= 3 && z == 0 || Math.abs(z) >= 3 && x == 0);
            return slit ? k.light : y % 9 == 0 ? k.tile : k.worn(x, y, z);
        });
        if (k.above) {
            p.drum(0, 0, 4.4, high + 1, high + 1, 0, (x, y, z) -> k.tile);
            for (int i = 0; i < 8; i++) p.column((int) Math.round(3.4 * Math.cos(i * Math.PI / 4)), (int) Math.round(3.4 * Math.sin(i * Math.PI / 4)), high + 2, high + 6, k.pillar, k.wall);
            p.drum(0, 0, 1, high + 2, high + 5, 0, (x, y, z) -> k.light);
            p.dome(0, 0, 4.4, high + 7, 1.2, 1, (x, y, z) -> k.plain);
            p.cone(0, 0, 1.4, high + 12, 9, (x, y, z) -> k.accent);
            p.wheel(0, high + 15, 0, 0, 5.4, 0.55, (x, y, z) -> k.accent);
        } else {
            p.drum(0, 0, 4.6, high + 1, high + 2, 1, (x, y, z) -> y == high + 1 || (x + z) % 2 == 0 ? k.wall : null);
            p.cone(0, 0, 3.0, high + 1, 17, (x, y, z) -> Hash.of(x, y, z, 5) < 0.1 ? k.light : k.plain);
            for (int i = 0; i < 4; i++) {
                int a = (int) Math.round(4.6 * Math.cos(i * Math.PI / 2 + 0.78)), b = (int) Math.round(4.6 * Math.sin(i * Math.PI / 2 + 0.78));
                for (int y = high; y > high - 7; y--) p.set(a, y, b, CHAIN);
                p.set(a, high - 7, b, k.lantern(true));
            }
        }
    }

    /** A round open shrine over the realm's sign. */
    private static void shrine(Pen p, Look k) {
        p.drum(0, 0, 9, 1, 1, 0, (x, y, z) -> k.wall);
        p.drum(0, 0, 9, 1, 1, 1, (x, y, z) -> k.step(false));
        p.drum(0, 0, 7.4, 1, 1, 0, (x, y, z) -> (int) Math.round(Math.hypot(x, z)) % 3 == 0 ? k.tile : k.plain);
        for (int i = 0; i < 8; i++) {
            int a = (int) Math.round(6.5 * Math.cos(i * Math.PI / 4)), b = (int) Math.round(6.5 * Math.sin(i * Math.PI / 4));
            p.column(a, b, 2, 10, k.pillar, k.tile);
        }
        p.drum(0, 0, 7.6, 11, 11, 2.2, (x, y, z) -> k.wall);
        if (k.above) p.dome(0, 0, 7.4, 12, 0.7, 1, (x, y, z) -> Math.abs(x) == Math.abs(z) || x == 0 || z == 0 ? k.accent : k.plain);
        else for (int i = 0; i < 8; i++) p.cone(6.5 * Math.cos(i * Math.PI / 4), 6.5 * Math.sin(i * Math.PI / 4), 1.3, 12, 8, (x, y, z) -> k.plain);
        p.drum(0, 0, 2.2, 2, 2, 0, (x, y, z) -> k.tile);
        statue(p, k, 0, 3, 0, 1);
    }

    /** A winged figure, or a horned one with a chain in its hands; {@code n} times the size. */
    static void statue(Pen p, Look k, int cx, int y0, int cz, int n) {
        BlockState s = k.plain, t = k.above ? k.accent : k.light;
        p.paint(cx - 5 * n, y0, cz - 2 * n, cx + 5 * n, y0 + 9 * n - 1, cz + 2 * n, (wx, wy, wz) -> {
            double x = Math.abs(wx - cx) / (double) n, y = (wy - y0) / (double) n, z = (wz - cz) / (double) n;
            boolean robe = y < 4 && x <= 1.6 - y * 0.2 && Math.abs(z) <= 1.2 - y * 0.12;
            boolean chest = y >= 4 && y < 6 && x <= 1.3 && Math.abs(z) <= 0.8;
            boolean head = y >= 6 && y < 7.6 && x <= 0.7 && Math.abs(z) <= 0.7;
            boolean arm = y >= 3 && y < 5.8 && x > 1.2 && x <= 2 && z <= 0.6 && z >= -1.6 + (y - 3) * 0.7;
            if (robe || chest || head || arm) return Hash.of(wx, wy, wz, 6) < 0.05 ? k.ruin : s;
            if (k.above && z > 0.6 && z <= 1.6 && x > 0.8 && x <= 5 && y > 2.2 + x * 0.35 && y < 5.4 + x * 0.65) return s;
            if (k.above && y >= 8 && y < 8.7 && x <= 1.2 && Math.abs(z) <= 1.2 && Math.hypot(x, z) > 0.7) return t;
            if (!k.above && y >= 7 && y < 9 && Math.abs(x - 0.9 - (y - 7) * 0.4) <= 0.45 && Math.abs(z) <= 0.4) return t;
            if (!k.above && z > 0.8 && z <= 1.5 && x > 0.8 && x <= 4.6 && y > 4.6 - x * 0.9 + (x % 1.5) && y < 6.2 + x * 0.3) return s;
            return null;
        });
    }

    /** The black town keeps a wall with four gates. */
    private static void wallRing(Pen p, Look k) {
        p.drum(0, 0, 97, -3, 13, 3.2, (x, y, z) -> {
            double a = Math.atan2(z, x), gate = Math.abs(Math.sin(a * 2)) * 97 / 2;
            if (gate < 5 && y >= 1 && y <= 8 - (gate > 3 ? 2 : 0)) return AIR;
            if (y > 10 && Math.hypot(x, z) < 96) return null;
            if (y == 13 && Math.floorMod((int) Math.floor(a * 97 / 2), 2) == 0) return null;
            return Hash.of(x, y, z, 4) < 0.025 && y > 2 ? k.light : k.worn(x, y, z);
        });
        for (int i = 0; i < 16; i++) {
            double a = (i + 0.5) * Math.PI / 8;
            int x = (int) Math.round(Math.cos(a) * 96), z = (int) Math.round(Math.sin(a) * 96);
            p.drum(x, z, 4.2, -3, 17, 0, (xx, y, zz) -> y % 6 == 5 ? k.tile : k.worn(xx, y, zz));
            p.cone(x, z, 5, 18, 15, (xx, y, zz) -> k.plain);
        }
    }

    // ------------------------------------------------------------------ the two towers, from outside

    /** The Vigil: a tapering white tower that goes out of the top of the world, wound with a stair of light. */
    static void vigil(Pen p, Look k, ReachMap.Site s) {
        p.at(s.x(), s.y(), s.z(), 0);
        for (int i = 0; i < 4; i++) p.drum(0, 0, 44 - i * 3, 1 + i, 1 + i, i == 3 ? 0 : 5, (x, y, z) -> k.wall);
        p.drum(0, 0, 35, 4, 4, 0, (x, y, z) -> ((int) Math.hypot(x, z) / 3) % 2 == 0 ? k.tile : k.wall);
        for (int i = 0; i < 4; i++) for (int x = -5; x <= 5; x++) p.set(x, 1 + i, 45 - i * 3 - 1, k.stair(Direction.NORTH, false));
        for (int i = 0; i < 4; i++) p.paint(-5, 1 + i, 32, 5, 1 + i, 42 - i * 3, (x, y, z) -> k.wall);
        for (int i = 0; i < 4; i++) p.paint(-5, 5, 33, 5, 9, 46, (x, y, z) -> null);
        int top = 383 - s.y();
        p.drum(0, 0, 24, 5, top, 3, (x, y, z) -> {
            double r = 23.5 - y * 0.055, d = Math.hypot(x, z);
            if (d > r || d < r - 2.4) return null;
            if (z > 0 && Math.abs(x) <= 4 && y <= 14 && y - 5 <= 9 - Math.max(0, Math.abs(x) - 2)) return AIR;
            double a = Math.atan2(z, x), band = Math.floorMod((int) Math.floor(a * 12 / Math.PI), 3);
            if (y % 24 == 0 || y % 24 == 1) return k.tile;
            if (Math.floorMod((int) (a * 23 + y * 0.9), 48) < 3) return k.light;
            if (band == 1 && y % 24 > 6 && y % 24 < 19) return k.pane(Math.abs(x) > Math.abs(z) ? Direction.Axis.Z : Direction.Axis.X);
            return band == 0 ? k.pillar : k.worn(x, y, z);
        });
        // Eight flying buttresses, each ending in a small spire.
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + Math.PI / 8;
            int bx = (int) Math.round(33 * Math.cos(a)), bz = (int) Math.round(33 * Math.sin(a));
            p.drum(bx, bz, 2.6, 4, 40, 0, (x, y, z) -> y % 10 == 0 ? k.tile : k.worn(x, y, z));
            p.cone(bx, bz, 3.4, 41, 14, (x, y, z) -> k.accent);
            for (int j = 0; j <= 12; j++) {
                double r = 33 - j * 0.95;
                int x = (int) Math.round(r * Math.cos(a)), z = (int) Math.round(r * Math.sin(a)), y = 30 + (int) Math.round(9 * Math.sin(j * Math.PI / 24));
                p.box(x - 1, y - 1, z - 1, x + 1, y + 1, z + 1, k.wall);
            }
        }
        // Three broken rings hang round it.
        for (int i = 0; i < 3; i++) {
            int y0 = 62 + i * 44;
            double r = 34 - i * 4;
            int n = i;
            p.drum(0, 0, r, y0, y0 + 2, 2.4, (x, y, z) -> Math.floorMod((int) (Math.atan2(z, x) * 20 / Math.PI) + n * 7, 20) < 3 ? null : y == y0 + 1 ? k.accent : k.wall);
        }
        entrance(p, k, 5, 14);
    }

    /** The hall inside the foot of a tower: a round floor, a ring of columns, and the gate at the back. */
    private static void entrance(Pen p, Look k, int y0, int gateZ) {
        for (int i = 0; i < 10; i++) {
            double a = (i + 0.5) * Math.PI / 5;
            p.column((int) Math.round(15 * Math.cos(a)), (int) Math.round(15 * Math.sin(a)), y0, y0 + 13, k.pillar, k.tile);
        }
        p.drum(0, 0, 21, y0 + 14, y0 + 14, 0, (x, y, z) -> k.wall);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            p.set((int) Math.round(9 * Math.cos(a)), y0 + 13, (int) Math.round(9 * Math.sin(a)), k.lantern(true));
        }
        gate(p, k, 0, y0, -gateZ);
        statue(p, k, -8, y0, -12, 1);
        statue(p, k, 8, y0, -12, 1);
    }

    /** A gate frame five wide and seven high in the x direction; the panes are the way itself. */
    static void gate(Pen p, Look k, int cx, int y0, int z) {
        BlockState pane = (k.above ? ReachBlocks.VIGIL_GATE : ReachBlocks.CINDER_GATE).get().defaultBlockState().setValue(FloorGateBlock.AXIS, Direction.Axis.X);
        p.paint(cx - 4, y0, z - 1, cx + 4, y0 + 9, z + 1, (x, y, zz) -> {
            int ax = Math.abs(x - cx), h = y - y0;
            boolean open = ax <= 1 && h <= 5 || ax == 2 && h <= 4;
            if (open) return zz == z ? pane : AIR;
            if (ax == 4) return h <= 7 ? (h % 3 == 2 ? k.tile : k.pillar) : h == 8 ? k.step(false) : null;
            if (ax == 3 && h <= 7) return k.wall;
            if (h <= 7) return h == 6 && ax == 0 ? k.accent : k.wall;
            return ax <= 2 && h == 8 || ax == 0 && h == 9 ? (zz == z ? k.accent : k.step(false)) : null;
        });
    }

    /** The Sinking Tower: a shaft with a road winding down its wall, the gate in the glow at the bottom. */
    static void sinking(Pen p, Look k, ReachMap.Site s) {
        int depth = s.y() - 12;
        p.at(s.x(), s.y(), s.z(), 0);
        p.drum(0, 0, 40, -depth, 4, 0, (x, y, z) -> {
            double d = Math.hypot(x, z), a = Math.atan2(z, x);
            if (y > 0) return d > 35 && d <= 38.5 ? (y == 4 ? ((int) (a * 19)) % 2 == 0 ? k.wall : null : Math.abs(x) < 6 && z > 0 ? null : k.worn(x, y, z)) : null;
            if (d > 35) return y % 12 == 0 ? k.tile : Hash.of(x, y, z, 4) < 0.03 ? k.light : Math.floorMod((int) Math.floor(a * 16 / Math.PI), 4) == 0 ? k.pillar : k.worn(x, y, z);
            // The road: one turn for every 36 blocks down, 8 wide, half steps so nobody has to jump.
            double turn = (Math.PI / 2 - a) / (2 * Math.PI);
            turn -= Math.floor(turn);
            if (d > 26) {
                for (int lap = -1; lap < 3; lap++) {
                    double h = Math.round(-(turn + lap) * 36 * 2) / 2.0;
                    if (h > 0.4 || h < -depth) continue;
                    int b = (int) Math.floor(h);
                    if (y == b || y == b - 1) return d > 34 || d < 27.2 ? k.wall : k.tile;
                    if (y == b + 1 && h > b) return k.step(false);
                    if (d < 27.2 && y == b + 1 && h == b && Math.floorMod(x + z, 3) == 0) return k.pillar;
                }
            }
            return y == -depth ? ((int) d / 4) % 2 == 0 ? k.tile : k.plain : AIR;
        });
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.4;
            p.column((int) Math.round(18 * Math.cos(a)), (int) Math.round(18 * Math.sin(a)), -depth + 1, -depth + 10, k.pillar, k.light);
        }
        // Four great chains hold something that is not there any more.
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + Math.PI / 4;
            chain(p, k, 34 * Math.cos(a), 2, 34 * Math.sin(a), 6 * Math.cos(a), -depth + 14, 6 * Math.sin(a), 4);
        }
        p.drum(0, 0, 8, -depth + 1, -depth + 1, 0, (x, y, z) -> k.wall);
        p.drum(0, 0, 8, -depth + 1, -depth + 1, 1, (x, y, z) -> k.step(false));
        gate(p, k, 0, -depth + 2, 0);
    }

    /** A chain of links as thick as a person, hanging between two points. Local coordinates. */
    static void chain(Pen p, Look k, double x0, double y0, double z0, double x1, double y1, double z1, double sag) {
        double len = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
        double fx = (x1 - x0) / Math.max(1, Math.hypot(x1 - x0, z1 - z0)), fz = (z1 - z0) / Math.max(1, Math.hypot(x1 - x0, z1 - z0));
        int steps = (int) (len / 0.7);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps, x = x0 + (x1 - x0) * t, z = z0 + (z1 - z0) * t, y = y0 + (y1 - y0) * t - sag * 4 * t * (1 - t);
            double along = (t * len) % 5;
            boolean flat = (int) (t * len / 5) % 2 == 0, end = along < 1 || along > 4;
            for (int side = -1; side <= 1; side++) {
                if (side == 0 != end) continue;
                double ox = flat ? -fz * side * 1.3 : 0, oz = flat ? fx * side * 1.3 : 0, oy = flat ? 0 : side * 1.3;
                p.set((int) Math.round(x + ox), (int) Math.round(y + oy), (int) Math.round(z + oz), k.pillar);
            }
        }
    }

    // ------------------------------------------------------------------ ruins

    /** A hall without a roof: some columns stand, some lie. */
    static void ruinedHall(Pen p, Look k, int w, int d, boolean loot) {
        p.paint(-w - 1, 0, -d - 1, w + 1, 0, d + 1, (x, y, z) -> Hash.of(x, 0, z, 12) < 0.14 ? null : Math.abs(x) > w || Math.abs(z) > d ? k.wall : (x / 3 + z / 3) % 2 == 0 ? k.tile : k.plain);
        p.walls(-w, 1, -d, w, 12, d, (x, y, z) -> {
            double keep = 5 + 6 * Hash.flat(x / 5.0, z / 5.0, 13) + 3 * Hash.of(x, 0, z, 14);
            if (y > keep || Math.abs(x) <= 2 && y < 7) return null;
            return y >= 3 && y <= 6 && Math.floorMod(Math.abs(x) == w ? z : x, 5) == 0 ? null : k.worn(x, y, z);
        });
        for (int z = -d + 4; z <= d - 4; z += 5) for (int x = -w + 4; x <= w - 4; x += 2 * (w - 4)) {
            double h = Hash.of(x, 1, z, 15);
            if (h < 0.3) {                                                  // fallen
                for (int i = 0; i < 7; i++) p.set(x + (x < 0 ? i + 1 : -i - 1), 1, z, Pen.along(k.pillar, Direction.Axis.X));
                p.set(x, 1, z, k.pillar);
            } else p.column(x, z, 1, h < 0.6 ? 4 + (int) (h * 6) : 12, k.pillar, k.tile);
        }
        p.box(-3, 1, d - 5, 3, 1, d - 2, k.wall);
        statue(p, k, 0, 2, d - 3, 1);
        if (loot) p.loot(-w + 2, 1, d - 2, Blocks.CHEST.defaultBlockState(), k.above ? "chests/upper_reach" : "chests/under_reach");
    }

    static void colonnade(Pen p, Look k, int n) {
        for (int i = -n; i <= n; i++) for (int side = -1; side <= 1; side += 2) {
            int x = side * 6, z = i * 5, h = Hash.of(x, 2, z, 16) < 0.35 ? 3 + (int) (Hash.of(x, 3, z, 16) * 5) : 11;
            p.greatColumn(x, z, 0, h, (a, y, b) -> k.worn(a, y, b), (a, y, b) -> k.wall);
            if (h == 11 && i < n && Hash.of(x, 2, z + 5, 16) >= 0.35) p.box(x - 1, 12, z - 2, x + 1, 13, z + 7, k.wall);
        }
    }

    static void arch(Pen p, Look k, int r) {
        p.wheel(0, 0, -2, 2, r, 1.6, (x, y, z) -> y < -2 ? null : Math.abs(z) == 2 && Math.abs(Math.hypot(x, y) - r) > 0.9 ? null : Hash.of(x, y, z, 17) < 0.07 ? null : Math.floorMod((int) (Math.atan2(y, x) * 9), 4) == 0 ? k.tile : k.worn(x, y, z));
        lamp(p, k, r - 5, 4);
        lamp(p, k, -r + 5, -4);
    }

    /** The plane that did not come home: on its belly, nose down, one wing gone. */
    static void wreck(Pen p, Look k) {
        com.projectzero.transport.Airliner.flying().forEach((at, s) -> {
            int x = at.getX(), y = at.getY(), z = at.getZ();
            if (z > 9 || x < -12 && y > 11 || Hash.of(x, y, z, 21) < (y >= 8 ? 0.22 : 0.05) || s.getBlock() instanceof com.projectzero.reach.CockpitDoorBlock) return;
            if (z == com.projectzero.transport.Airliner.DOOR_Z && x >= 9 && x <= 12 && y >= 6 && y <= 8) return;
            p.set(x, y - 4 - (x > 6 ? (x - 6) / 5 : 0), z, s.is(Blocks.REDSTONE_LAMP) ? Blocks.COAL_BLOCK.defaultBlockState() : s);
        });
        for (int i = 0; i < 26; i++) {
            int x = -20 - i, z = (int) (Hash.of(i, 0, 0, 22) * 7) - 3;                // the furrow it cut
            p.box(x, 0, z - 3, x, 0, z + 3, Hash.of(i, 1, 0, 22) < 0.4 ? Blocks.COARSE_DIRT.defaultBlockState() : k.plain);
            if (i % 5 == 0) p.set(x, 1, z, Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
        }
        for (int i = 0; i < 12; i++) {                                              // the wing and the bags
            p.box(4 + i, 0, 18 + i / 4, 7 + i, 0, 19 + i / 4, Blocks.SMOOTH_QUARTZ.defaultBlockState());
            if (i % 3 == 0) p.set(-6 + i * 2, 1, -9 - (i % 4), Blocks.BARREL.defaultBlockState());
        }
        p.loot(8, 1, -8, Blocks.BARREL.defaultBlockState(), "chests/lost_luggage");
        p.set(2, 1, 9, Blocks.CAMPFIRE.defaultBlockState());
        p.set(3, 1, 8, Blocks.CAMPFIRE.defaultBlockState());
    }

    static void tree(Pen p, int x, int y, int z, long seed, boolean above) {
        int h = 6 + (int) Math.floorMod(seed, 5L);
        BlockState log = above ? Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState() : Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
        double bx = 0, bz = 0, lean = seed * 0.7;
        for (int i = 0; i < h; i++) {
            p.set(x + (int) Math.round(bx), y + i, z + (int) Math.round(bz), log);
            bx += Math.cos(lean) * 0.18;
            bz += Math.sin(lean) * 0.18;
        }
        int tx = x + (int) Math.round(bx), tz = z + (int) Math.round(bz);
        if (!above) {                                                               // burnt: bare arms
            for (int i = 0; i < 4; i++) for (int j = 1; j <= 3; j++) {
                double a = lean + i * Math.PI / 2;
                p.set(tx + (int) Math.round(Math.cos(a) * j), y + h - 2 + j / 2 + i % 2, tz + (int) Math.round(Math.sin(a) * j), log);
            }
            return;
        }
        BlockState leaf = ReachBlocks.HALOLEAF.get().defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        for (int c = 0; c < 4; c++) {
            double a = lean + c * 2.1;
            int cx = tx + (c == 0 ? 0 : (int) Math.round(Math.cos(a) * 2.4)), cz = tz + (c == 0 ? 0 : (int) Math.round(Math.sin(a) * 2.4)), cy = y + h - (c == 0 ? 0 : 2);
            double r = c == 0 ? 2.7 : 2.0;
            p.paint(cx - 3, cy - 2, cz - 3, cx + 3, cy + 2, cz + 3, (xx, yy, zz) ->
                    (xx - cx) * (xx - cx) + (yy - cy) * (yy - cy) * 1.8 + (zz - cz) * (zz - cz) <= r * r - Hash.of(xx, yy, zz, 23) * 1.6 && !(xx == tx && zz == tz && yy < y + h) ? leaf : null);
        }
    }

    // ------------------------------------------------------------------ the ways home

    /** A ring that broke at the edge of the last island. Whoever steps through falls out of the sky over the world. */
    static void brokenRing(Pen p, Look k) {
        p.wheel(0, 12, -2, 2, 13, 1.5, (x, y, z) -> y > 18 && x > 3 ? null : Math.abs(z) == 2 && Math.abs(Math.hypot(x, y - 12) - 13) > 0.8 ? null : Math.floorMod((int) (Math.atan2(y - 12, x) * 12), 6) == 0 ? k.light : Math.abs(z) < 2 ? k.accent : k.worn(x, y, z));
        p.wheel(0, 12, 0, 0, 5.5, 6.2, (x, y, z) -> Math.hypot(x, y - 12) < 11.4 && y > 0 ? ReachBlocks.LIGHTFALL.get().defaultBlockState() : null);
        for (int i = 0; i < 9; i++) p.box(6 + i, 1, -9 + i / 3, 8 + i, 1 + i % 2, -7 + i / 3, k.accent);           // the piece that fell
        for (int z = 4; z <= 20; z += 8) { lamp(p, k, -6, z); lamp(p, k, 6, z); }
    }

    /** A hollow rock chimney with a hot wind in it that goes up into the dark. */
    static void chimney(Pen p, Look k) {
        p.drum(0, 0, 14, 0, 118, 0, (x, y, z) -> {
            double r = 13.5 - y * 0.055 + 1.8 * Hash.solid(x / 5.0, y / 7.0, z / 5.0, 24), d = Math.hypot(x, z);
            if (d > r) return null;
            if (d < 3.6) return y == 0 ? k.light : ReachBlocks.UPDRAFT.get().defaultBlockState();
            if (z < 0 && Math.abs(x) <= 2 && y >= 1 && y <= 5) return AIR;
            return Hash.of(x, y, z, 25) < 0.03 ? k.light : k.plain;
        });
        p.box(-2, 0, -14, 2, 0, -4, k.tile);
        lamp(p, k, -5, -16);
        lamp(p, k, 5, -16);
    }
}
