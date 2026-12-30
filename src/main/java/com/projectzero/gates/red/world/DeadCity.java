package com.projectzero.gates.red.world;

import com.projectzero.den.DenBlocks;
import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModSkyline;
import com.projectzero.registry.ModStreetscape;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Ruined tower blocks for the Underside (§28b), drawn floor by floor. The same building can stand on the ground or
 * hang from a street overhead: {@code flip} turns every block of it over.
 */
final class DeadCity {
    private DeadCity() {}

    static final int FLOOR = 5;
    static final int OFFICE = 0, FLATS = 1, BRUTAL = 2, OLD = 3, FRAME = 4;

    private static BlockState s(Block b) { return b.defaultBlockState(); }

    private static final Block[][] WALLS = {
            {Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.SMOOTH_STONE},
            {Blocks.STONE_BRICKS, Blocks.TUFF_BRICKS, Blocks.DEEPSLATE_BRICKS},
            {null, Blocks.POLISHED_TUFF, Blocks.LIGHT_GRAY_CONCRETE},
            {Blocks.POLISHED_ANDESITE, Blocks.POLISHED_DIORITE, Blocks.SMOOTH_STONE},
            {null, null, null}};

    /** One building. {@code base} is the level of its street: the ground floor is one block above it (or below, hanging). */
    static void building(RedCanvas c, int x0, int z0, int w, int d, int h, int base, boolean flip, int style, int id, double ruin, double lean) {
        int far = (int) Math.ceil(Math.abs(h * lean)) + 1;
        if (!c.touches(x0 - far, z0 - 1, x0 + w + far, z0 + d)) return;
        BlockState wall = WALLS[style][Math.floorMod(id, 3)] == null ? s(ModCity.CAST_CONCRETE.get()) : s(WALLS[style][Math.floorMod(id, 3)]);
        // Up to three bites out of the walls.
        int bites = (int) (c.rnd(id, 5, 1) * 3.6 * ruin);
        double[][] bite = new double[bites][4];
        for (int b = 0; b < bites; b++) {
            boolean side = c.rnd(id, b, 2) < 0.5;
            bite[b][0] = side ? (c.rnd(id, b, 3) < 0.5 ? 0 : w) : c.rnd(id, b, 4) * w;
            bite[b][1] = side ? c.rnd(id, b, 5) * d : (c.rnd(id, b, 3) < 0.5 ? 0 : d);
            bite[b][2] = 4 + c.rnd(id, b, 6) * (h - 4);
            bite[b][3] = 2.5 + c.rnd(id, b, 7) * 4;
        }
        for (int x = Math.max(c.minX, x0 - far); x <= Math.min(c.maxX, x0 + w + far); x++) for (int z = Math.max(c.minZ, z0 - 1); z <= Math.min(c.maxZ, z0 + d); z++) {
            int crown = h - (int) Math.max(0, (c.noise(x * 0.17, z * 0.17, id) + 0.35) * 14 * ruin);
            for (int k = 0; k <= crown; k++) {
                int lx = x - x0 - (int) Math.round(k * lean), lz = z - z0;
                if (lx < -1 || lx > w) continue;
                boolean gone = false;
                for (double[] b : bite) {
                    double dx = lx - b[0], dz = lz - b[1], dy = (k - b[2]) * 0.8;
                    if (dx * dx + dz * dz + dy * dy < b[3] * b[3] * (0.7 + 0.6 * c.rnd(x, k, z, 8))) { gone = true; break; }
                }
                if (gone) continue;
                BlockState st = cell(c, lx, lz, k, w, d, h, style, id, wall, flip, k >= crown - 1 && k < h);
                if (st != null) c.set(x, flip ? base - k : base + k, z, flip ? over(st) : st);
            }
        }
    }

    /** The same block upside down. */
    static BlockState over(BlockState s) {
        if (s.hasProperty(StairBlock.HALF)) return s.setValue(StairBlock.HALF, s.getValue(StairBlock.HALF) == Half.TOP ? Half.BOTTOM : Half.TOP);
        if (s.hasProperty(SlabBlock.TYPE) && s.getValue(SlabBlock.TYPE) != SlabType.DOUBLE)
            return s.setValue(SlabBlock.TYPE, s.getValue(SlabBlock.TYPE) == SlabType.TOP ? SlabType.BOTTOM : SlabType.TOP);
        return s;
    }

    static BlockState stair(Block b, Direction up, boolean top) {
        return b.defaultBlockState().setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    private static Direction outward(int lx, int lz, int w, int d) {
        return lx <= 0 ? Direction.WEST : lx >= w - 1 ? Direction.EAST : lz <= 0 ? Direction.NORTH : Direction.SOUTH;
    }

    private static BlockState cell(RedCanvas c, int lx, int lz, int k, int w, int d, int h, int style, int id, BlockState wall, boolean flip, boolean broken) {
        boolean out = lx < 0 || lz < 0 || lx >= w || lz >= d;
        boolean xSide = lx <= 0 || lx >= w - 1;
        int along = xSide ? lz : lx, run = xSide ? d : w, f = k % FLOOR, floor = k / FLOOR;
        Direction outward = outward(lx, lz, w, d);
        if (out) {
            // What sticks out of the wall: sills with air conditioners, balconies, a cornice.
            if ((lx < 0 || lx >= w) && (lz < 0 || lz >= d) || along < 1 || along >= run - 1 || k < 2) return null;
            if (k == h && style != FRAME) return stair(style == OLD ? Blocks.POLISHED_ANDESITE_STAIRS : Blocks.STONE_BRICK_STAIRS, outward.getOpposite(), true);
            if (style == FLATS) {
                if (along % 8 >= 4 && along % 8 <= 6 && k > 4) {
                    if (f == 0) return s(ModCity.PAVING_SLABS.get());
                    if (f == 1 && c.rnd(id + along / 8, floor, outward.ordinal(), 21) < 0.7) return s(Blocks.IRON_BARS);
                }
                if (f == 2 && along % 8 == 1 && c.rnd(id + along, floor, outward.ordinal(), 22) < 0.4)
                    return ModStreetscape.AIR_CONDITIONER.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, outward);
            }
            if (style == OLD && f == 0) return SLAB_TOP;
            return null;
        }
        boolean edge = lx == 0 || lz == 0 || lx == w - 1 || lz == d - 1, corner = xSide && (lz == 0 || lz == d - 1);
        double chip = c.rnd(id * 31 + lx, k, lz, 23);
        if (broken && chip < 0.45) return null;

        // Floors
        if (f == 0) {
            if (style == FRAME) return edge || lx % 6 == 0 || lz % 6 == 0 ? beam(edge && !xSide || !edge && lz % 6 == 0 ? Direction.Axis.X : Direction.Axis.Z) : k > 0 && chip < 0.45 ? s(ModCity.CAST_CONCRETE.get()) : null;
            if (edge) return style == OFFICE ? s(ModSkyline.BRUSHED_STEEL.get()) : style == OLD ? s(Blocks.CHISELED_STONE_BRICKS) : style == BRUTAL ? s(Blocks.SMOOTH_STONE) : wall;
            if (!flip && k > 0 && stairHole(lx, lz, floor - 1)) return null;
            if (k == h) return s(Blocks.GRAY_CONCRETE);
            return s(k == 0 ? DenBlocks.STAINED_TILE.get() : ModCity.CAST_CONCRETE.get());
        }

        // The way in, on all four sides at street level
        if (edge && !flip && k <= 3 && Math.abs(along - run / 2) <= 1) return null;
        if (edge) return face(c, along, run, f, floor, corner, style, id, wall, flip, outward);

        if (style == FRAME) return lx % 6 == 0 && lz % 6 == 0 ? beam(Direction.Axis.Y) : null;
        if (!flip && k < h - 1) {
            int lane = 2 + floor % 2 * 2, step = lx - 2;
            if (lz == lane && step == f - 1) return stair(Blocks.STONE_BRICK_STAIRS, Direction.EAST, false);
            if (lz == lane && step >= f && step <= 4 && f <= step) return step == 4 && f <= 4 ? s(Blocks.IRON_BARS) : null;
        }
        if (style == BRUTAL && (lx == 1 || lz == 1 || lx == w - 2 || lz == d - 2)) {
            int a = lx == 1 || lx == w - 2 ? lz : lx;
            if (a % 3 != 0 && (f == 2 || f == 3)) return c.rnd(id + a / 3, floor, lx * 3 + lz, 24) < 0.6 ? s(Blocks.GRAY_STAINED_GLASS_PANE) : null;
        }
        if (lx % 9 == 4 && lz % 9 == 6 && lx < w - 3 && lz < d - 3) return wall;                          // columns
        if (f == 4 && lx % 6 == 3 && lz % 6 == 3 && c.rnd(id + lx, floor, lz, 25) < (flip ? 0.3 : 0.015)) return s(DenBlocks.TUBE_LAMP.get());
        // Rooms: a wall down the middle with gaps, and what was left standing about.
        if (d > 11 && lz == d / 2 + 1 && lx > 7 && lx % 5 != 2 && c.rnd(id, floor, 3, 26) < 0.6 && chip < 0.93) return s(Blocks.LIGHT_GRAY_CONCRETE);
        if (f == 1 && !flip && lx > 7) {
            if (chip < 0.012) return s(Blocks.CAULDRON);
            if (chip < 0.03) return s(ModStreetscape.CAFE_TABLE.get());
            if (chip < 0.05) return s(Blocks.BARREL);
            if (chip < 0.09) return s(Blocks.COBBLESTONE_SLAB);
            if (chip < 0.10) return s(Blocks.COBWEB);
        }
        return null;
    }

    private static final BlockState SLAB_TOP = Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);

    private static boolean stairHole(int lx, int lz, int floorBelow) { return lz == 2 + Math.floorMod(floorBelow, 2) * 2 && lx >= 3 && lx <= 5; }

    private static BlockState beam(Direction.Axis a) { return ModSkyline.STEEL_BEAM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, a); }

    /** The outer wall between two floors, f being 1 to 4. */
    private static BlockState face(RedCanvas c, int along, int run, int f, int floor, boolean corner, int style, int id, BlockState wall, boolean flip, Direction outward) {
        int side = outward.ordinal();
        double pane = c.rnd(id * 7 + along / 4, floor, side, 27);                                               // one number to a window
        boolean lit = flip && pane > 0.86, smashed = pane < (flip ? 0.12 : 0.42);
        switch (style) {
            case OFFICE -> {
                if (corner || along % 4 == 0) return wall;
                if (f == 1) return s(Blocks.GRAY_CONCRETE);
                return smashed ? null : lit && f == 4 ? s(DenBlocks.TUBE_LAMP.get()) : s(ModSkyline.CURTAIN_GLASS.get());
            }
            case FLATS -> {
                int a = along % 4;
                if (corner || a == 0 || a == 3 || f == 1 && along % 8 < 4 || f == 4) return chipped(c, id, along, floor, f, side, wall);
                return smashed ? null : lit ? s(Blocks.PEARLESCENT_FROGLIGHT) : s(Blocks.GRAY_STAINED_GLASS_PANE);
            }
            case BRUTAL -> { return corner || along % 3 == 0 || f == 1 || f == 4 ? chipped(c, id, along, floor, f, side, wall) : null; }
            case OLD -> {
                int a = along % 5;
                if (corner || a == 0) return s(f == 4 ? Blocks.CHISELED_STONE_BRICKS : Blocks.POLISHED_ANDESITE);
                if (a == 1 || a == 4 || f == 4 && a != 2 && a != 3) return wall;
                if (f == 4) return stair(Blocks.POLISHED_ANDESITE_STAIRS, side == Direction.WEST.ordinal() || side == Direction.EAST.ordinal()
                        ? (a == 2 ? Direction.NORTH : Direction.SOUTH) : (a == 2 ? Direction.WEST : Direction.EAST), true);
                return smashed ? null : lit ? s(Blocks.PEARLESCENT_FROGLIGHT) : s(Blocks.LIGHT_GRAY_STAINED_GLASS_PANE);
            }
            default -> { return corner || along % 6 == 0 ? beam(Direction.Axis.Y) : null; }
        }
    }

    private static BlockState chipped(RedCanvas c, int id, int along, int floor, int f, int side, BlockState wall) {
        double r = c.rnd(id + along * 13, floor * 5 + f, side, 28);
        if (r < 0.03) return null;
        if (r > 0.9 && wall.is(Blocks.STONE_BRICKS)) return s(Blocks.CRACKED_STONE_BRICKS);
        if (r > 0.9 && wall.is(Blocks.DEEPSLATE_BRICKS)) return s(Blocks.CRACKED_DEEPSLATE_BRICKS);
        return wall;
    }

    /** What lies in the street: broken concrete, stone and grit. */
    static BlockState rubble(RedCanvas c, int x, int y, int z) {
        double r = c.rnd(x, y, z, 29);
        return s(r < 0.26 ? ModCity.CAST_CONCRETE.get() : r < 0.46 ? Blocks.GRAVEL : r < 0.62 ? Blocks.COBBLESTONE : r < 0.76 ? Blocks.ANDESITE : r < 0.88 ? Blocks.TUFF : Blocks.STONE_BRICKS);
    }
}
