package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModStreetscape;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

import java.util.Map;

import static com.projectzero.worldgen.civ.building.BuildingKit.logAxis;
import static com.projectzero.worldgen.civ.building.BuildingKit.stair;

/**
 * Towns of the fourth continent (DESIGN-DOCUMENT §36m). Small houses keep their own recipes and take paint, turf and
 * shingles from {@link #dress}; the civic buildings are longhouses with a roof ridge that rises toward its carved ends,
 * and stave halls whose steep shingled roofs stand one inside the other. Same lots, doors and services as elsewhere.
 */
final class NordicBuildings {
    private NordicBuildings() {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState POST = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
    private static final BlockState CORNER = Blocks.DARK_OAK_LOG.defaultBlockState();
    private static final BlockState STAVE = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState DARK = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState STONE = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
    private static final BlockState PAVING = Blocks.TUFF_BRICKS.defaultBlockState();
    private static final BlockState PANE = Blocks.YELLOW_STAINED_GLASS_PANE.defaultBlockState();
    private static final ModStreetscape.Roof TURF = ModStreetscape.TURF_ROOF, SHINGLE = ModStreetscape.SHINGLE_ROOF;

    // ------------------------------------------------------------------ the look of every other building

    /** What house fronts are painted with; one colour a building. */
    private static final BlockState[] PAINT = {Blocks.RED_TERRACOTTA.defaultBlockState(), Blocks.YELLOW_TERRACOTTA.defaultBlockState(),
            STAVE, Blocks.RED_TERRACOTTA.defaultBlockState(), Blocks.CYAN_TERRACOTTA.defaultBlockState(), STAVE};
    private static volatile Map<Block, Block> swaps;

    private static Map<Block, Block> swaps() {
        Map<Block, Block> m = swaps;
        if (m == null) {
            Block tiles = SHINGLE.full().get(), stairs = SHINGLE.stairs().get(), slab = SHINGLE.slab().get();
            ModStreetscape.Roof slate = ModStreetscape.SLATE_ROOF;
            m = new java.util.HashMap<>(Map.of(Blocks.DEEPSLATE_TILES, tiles, Blocks.DEEPSLATE_TILE_STAIRS, stairs, Blocks.DEEPSLATE_TILE_SLAB, slab,
                    slate.full().get(), tiles, slate.stairs().get(), stairs, slate.slab().get(), slab));
            m.putAll(Map.of(Blocks.WAXED_OXIDIZED_CUT_COPPER, tiles, Blocks.WAXED_OXIDIZED_CUT_COPPER_STAIRS, stairs,
                    Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB, slab, Blocks.BRICK_STAIRS, Blocks.SPRUCE_STAIRS, Blocks.BRICK_SLAB, Blocks.SPRUCE_SLAB,
                    Blocks.STONE_BRICKS, Blocks.TUFF_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.TUFF_BRICK_STAIRS,
                    Blocks.STONE_BRICK_SLAB, Blocks.TUFF_BRICK_SLAB, Blocks.STONE_BRICK_WALL, Blocks.TUFF_BRICK_WALL));
            m.putAll(Map.of(Blocks.WEATHERED_CUT_COPPER, tiles, Blocks.WEATHERED_COPPER, tiles, Blocks.OXIDIZED_CUT_COPPER, tiles,
                    Blocks.WEATHERED_CUT_COPPER_SLAB, slab, Blocks.WEATHERED_CUT_COPPER_STAIRS, stairs));
            swaps = m;
        }
        return m;
    }

    /** Plaster and brick become painted boards, slate and copper tarred shingles. */
    static BlockState dress(BlockState s, long seed) {
        Block b = s.getBlock();
        if (b == Blocks.WHITE_TERRACOTTA || b == Blocks.CALCITE || b == Blocks.WHITE_CONCRETE) return PAINT[Math.floorMod((int) (seed >> 5), PAINT.length)];
        if (b == Blocks.BRICKS || b == Blocks.MUD_BRICKS) return PAINT[Math.floorMod((int) (seed >> 9), PAINT.length)];
        Block to = swaps().get(b);
        return to == null ? s : to.withPropertiesOf(s);
    }

    /** The ends of a house's ridge turn up. {@code out} is the way out over the gable at each end. */
    static void ridgeEnds(BuildingKit.BuildCtx ctx, int ax, int az, int bx, int bz, int y, boolean alongX) {
        Direction first = alongX ? Direction.WEST : Direction.NORTH;
        ctx.set(ax, y, az, stair(Blocks.SPRUCE_STAIRS, ctx.worldDir(first), Half.BOTTOM));
        ctx.set(bx, y, bz, stair(Blocks.SPRUCE_STAIRS, ctx.worldDir(first.getOpposite()), Half.BOTTOM));
    }

    // ------------------------------------------------------------------ roofs

    private static BlockState top(Block slab) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    /**
     * A steep gable over the eave rectangle, ridge along x or z, its line sagging in the middle: {@code sway} blocks
     * higher at the ends. Fills the gable walls (which stand {@code over} blocks in from the roof's ends) and carves a
     * beast's head on each end of the ridge. Returns the y above the ridge.
     */
    private static int gable(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int y, boolean alongX, int over, int sway,
                             ModStreetscape.Roof mat, boolean heads) {
        int len = alongX ? x1 - x0 : z1 - z0, half = (alongX ? z1 - z0 : x1 - x0) / 2, best = y;
        for (int u = 0; u <= len; u++) {
            double t = Math.abs(2.0 * u / len - 1.0);
            int lift = (int) Math.round(sway * t * t);
            boolean end = u == 0 || u == len;
            Block stairs = end ? Blocks.SPRUCE_STAIRS : mat.stairs().get();
            BlockState under = end ? DARK : mat.full().get().defaultBlockState();
            for (int v = 0; v <= half; v++) {
                int cy = y + v + lift;
                boolean ridge = v == half;
                for (int side = 0; side < 2; side++) {
                    int w = side == 0 ? v : 2 * half - v;
                    BlockState s = ridge ? under : stair(stairs, ctx.worldDir(alongX ? side == 0 ? Direction.SOUTH : Direction.NORTH
                            : side == 0 ? Direction.EAST : Direction.WEST), Half.BOTTOM);
                    put(ctx, x0, z0, u, cy, w, alongX, s);
                    if (v > 0) put(ctx, x0, z0, u, cy - 1, w, alongX, under);      // two thick: no gap where the ridge line rises
                    boolean wall = u == over || u == len - over;
                    if (v > over) for (int k = y; k < cy - 1; k++) {
                        put(ctx, x0, z0, u, k, w, alongX, wall ? (w - half) % 3 == 0 ? POST : STAVE : u > over && u < len - over ? AIR : null);
                    }
                }
                best = Math.max(best, cy + 1);
            }
        }
        int ry = y + half + sway;
        for (int k = 0; k < 2; k++) {       // a round window high in each gable
            int u = k == 0 ? over : len - over;
            if (half > 5) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                if (a == 0 || b == 0) put(ctx, x0, z0, u, y + half / 2 + b, half + a, alongX, Blocks.YELLOW_STAINED_GLASS.defaultBlockState());
            }
            if (heads) head(ctx, x0, z0, k == 0 ? 0 : len, ry, half, alongX, k == 0 ? -1 : 1);
        }
        return Math.max(best, ry + (heads ? 5 : 1));
    }

    private static void put(BuildingKit.BuildCtx ctx, int x0, int z0, int u, int y, int w, boolean alongX, BlockState s) {
        if (s != null) ctx.set(alongX ? x0 + u : x0 + w, y, alongX ? z0 + w : z0 + u, s);
    }

    /** A carved beast rearing up from the end of a ridge: neck, jaw, eyes and a horn. */
    private static void head(BuildingKit.BuildCtx ctx, int x0, int z0, int u, int y, int mid, boolean alongX, int out) {
        Direction way = alongX ? out < 0 ? Direction.WEST : Direction.EAST : out < 0 ? Direction.NORTH : Direction.SOUTH, d = ctx.worldDir(way);
        put(ctx, x0, z0, u, y + 1, mid, alongX, stair(Blocks.DARK_OAK_STAIRS, d, Half.BOTTOM));
        put(ctx, x0, z0, u + out, y + 1, mid, alongX, stair(Blocks.DARK_OAK_STAIRS, d.getOpposite(), Half.TOP));
        put(ctx, x0, z0, u + out, y + 2, mid, alongX, DARK);
        put(ctx, x0, z0, u + out, y + 3, mid, alongX, stair(Blocks.DARK_OAK_STAIRS, d, Half.BOTTOM));
        put(ctx, x0, z0, u + 2 * out, y + 3, mid, alongX, Blocks.CHISELED_TUFF.defaultBlockState());
        put(ctx, x0, z0, u + 3 * out, y + 3, mid, alongX, stair(Blocks.DARK_OAK_STAIRS, d.getOpposite(), Half.BOTTOM));
        put(ctx, x0, z0, u + 2 * out, y + 4, mid, alongX, stair(Blocks.DARK_OAK_STAIRS, d.getOpposite(), Half.BOTTOM));
    }

    /** A skirt of roof round a rectangle: {@code wide} courses, rising inward one block each. */
    private static void skirt(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int y, int wide, ModStreetscape.Roof mat) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int w = x - x0, e = x1 - x, n = z - z0, s = z1 - z, d = Math.min(Math.min(w, e), Math.min(n, s));
            if (d >= wide) continue;
            ctx.set(x, y + d, z, slope(ctx, mat.stairs().get(), w == d, e == d, n == d, s == d));
            if (d > 0) ctx.set(x, y + d - 1, z, mat.full().get().defaultBlockState());
        }
    }

    private static BlockState slope(BuildingKit.BuildCtx ctx, Block stairs, boolean w, boolean e, boolean n, boolean s) {
        Direction up = n ? Direction.SOUTH : s ? Direction.NORTH : w ? Direction.EAST : Direction.WEST;
        StairsShape shape = (n || s) && w != e ? w == n ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT : StairsShape.STRAIGHT;
        return stair(stairs, ctx.worldDir(up), Half.BOTTOM).setValue(net.minecraft.world.level.block.StairBlock.SHAPE, shape);
    }

    /** A steep pyramid of shingles with a pole and a gilded vane. */
    private static int spire(BuildingKit.BuildCtx ctx, int cx, int cz, int r, int y) {
        for (int d = 0; d <= r; d++) for (int k = 0; k < 2; k++, y++) {
            int q = r - d;
            for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
                if (Math.max(Math.abs(a), Math.abs(b)) != q) continue;
                ctx.set(cx + a, y, cz + b, k == 1 && q > 0 ? slope(ctx, SHINGLE.stairs().get(), a == -q, a == q, b == -q, b == q)
                        : SHINGLE.full().get().defaultBlockState());
            }
        }
        for (int k = 0; k < 2; k++) ctx.set(cx, y++, cz, Blocks.DARK_OAK_FENCE.defaultBlockState());
        ctx.set(cx, y++, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        ctx.set(cx, y++, cz, Blocks.LIGHTNING_ROD.defaultBlockState());
        return y;
    }

    // ------------------------------------------------------------------ walls and rooms

    /** Stave walls round a rectangle, y0 the floor: a stone sill, a post every third block, boards between, a dark beam on top. */
    private static void walls(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int y0, int h, boolean windows, BlockState boards) {
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
            for (int k = 0; k <= h; k++) {
                if (!ex && !ez) {
                    if (k > 0) ctx.set(x, y0 + k, z, AIR);
                    continue;
                }
                int along = Math.floorMod(ez ? x - cx : z - cz, 4);
                boolean post = ex && ez, window = windows && !post && along == 0 && k >= 2 && k <= Math.min(3, h - 2);
                ctx.set(x, y0 + k, z, k == 0 ? STONE : k == h ? logAxis(CORNER, ctx.worldAxis(ez ? Direction.Axis.X : Direction.Axis.Z))
                        : post ? CORNER : window ? PANE : along == 2 ? POST : k == 1 ? DARK : boards);
            }
        }
    }

    private static void floor(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int y, BlockState s) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) ctx.set(x, y, z, s);
    }

    /** Lot ground: dark cobbles with worn paving down the middle to the door. */
    private static void yard(BuildingKit.BuildCtx ctx, int high) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, high);
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            ctx.set(x, 0, z, Math.abs(x - w / 2) <= 2 ? PAVING : (x * 7 + z * 3) % 11 == 0 ? Blocks.GRAVEL.defaultBlockState() : STONE);
        }
    }

    /** The way in on the front wall: three wide, carved posts, a gabled hood on brackets and lanterns. */
    private static void door(BuildingKit.BuildCtx ctx, int cx, int y0, int z) {
        for (int x = cx - 2; x <= cx + 2; x++) for (int k = 1; k <= 4; k++) {
            ctx.set(x, y0 + k, z, Math.abs(x - cx) == 2 ? CORNER : k == 4 ? Blocks.CHISELED_TUFF.defaultBlockState() : AIR);
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 1; k <= 4; k++) ctx.set(cx + side * 3, y0 + k, z - 1, POST);
            ctx.set(cx + side * 2, y0 + 4, z - 1, lamp());
            for (int v = 0; v < 4; v++) {
                ctx.set(cx + side * (4 - v), y0 + 5 + v, z - 1, stair(SHINGLE.stairs().get(), ctx.worldDir(side < 0 ? Direction.EAST : Direction.WEST), Half.BOTTOM));
                ctx.set(cx + side * (4 - v), y0 + 5 + v, z - 2, stair(Blocks.SPRUCE_STAIRS, ctx.worldDir(side < 0 ? Direction.EAST : Direction.WEST), Half.BOTTOM));
                for (int k = 5; k < 5 + v; k++) ctx.set(cx + side * (4 - v), y0 + k, z - 1, k == 5 ? DARK : STAVE);
            }
        }
        for (int k = 5; k <= 8; k++) ctx.set(cx, y0 + k, z - 1, k == 5 ? DARK : STAVE);
        ctx.set(cx, y0 + 9, z - 1, SHINGLE.slab().get().defaultBlockState());
        ctx.set(cx, y0 + 9, z - 2, Blocks.SPRUCE_SLAB.defaultBlockState());
        ctx.set(cx, y0 + 8, z - 2, Blocks.CHISELED_TUFF.defaultBlockState());
    }

    private static BlockState lamp() {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    /** A long fire down the middle of a hall, banked with stone. */
    private static void hearth(BuildingKit.BuildCtx ctx, int cx, int z0, int z1, int y) {
        for (int z = z0; z <= z1; z++) for (int x = cx - 1; x <= cx + 1; x++) {
            boolean rim = x != cx || z == z0 || z == z1;
            ctx.set(x, y, z, rim ? STONE : Blocks.NETHERRACK.defaultBlockState());
            if (rim) ctx.set(x, y + 1, z, Blocks.COBBLED_DEEPSLATE_SLAB.defaultBlockState());
            else ctx.set(x, y + 1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.FACING, ctx.worldDir(Direction.NORTH)));
        }
    }

    /** Benches and boards along both sides of a hall, a round shield on every other post. */
    private static void feast(BuildingKit.BuildCtx ctx, int x0, int x1, int z0, int z1, int y) {
        for (int z = z0; z <= z1; z++) for (int side = 0; side < 2; side++) {
            int wall = side == 0 ? x0 : x1, in = side == 0 ? 1 : -1;
            ctx.set(wall + in, y, z, stair(Blocks.SPRUCE_STAIRS, ctx.worldDir(side == 0 ? Direction.WEST : Direction.EAST), Half.BOTTOM));
            if ((z - z0) % 5 != 4) ctx.set(wall + 2 * in, y, z, top(Blocks.DARK_OAK_SLAB));
            if ((z - z0) % 5 == 1) ctx.set(wall + 2 * in, y + 1, z, Blocks.CANDLE.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3).setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
        }
    }

    private static BlockState facing(Block b, BuildingKit.BuildCtx ctx, Direction local) {
        return b.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(local));
    }

    /**
     * A longhouse over the rectangle: one tall room under the ridge, tie beams with lanterns. {@code alongX}: the way the
     * ridge runs. Returns the y above it.
     */
    private static int longhouse(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int h, boolean alongX, ModStreetscape.Roof mat, BlockState boards) {
        int sway = Math.max(2, (alongX ? x1 - x0 : z1 - z0) / 11);
        walls(ctx, x0, z0, x1, z1, 0, h, true, boards);
        floor(ctx, x0 + 1, z0 + 1, x1 - 1, z1 - 1, 0, STAVE);
        int up = gable(ctx, x0 - 2, z0 - 2, x1 + 2, z1 + 2, h - 1, alongX, 2, sway, mat, true);
        walls(ctx, x0, z0, x1, z1, 0, h, true, boards);         // the eaves cut into the top course
        int len = alongX ? x1 - x0 : z1 - z0;
        for (int u = 5; u <= len - 5; u += 5) {
            int a = alongX ? x0 + u : x0, b = alongX ? z0 : z0 + u, n = alongX ? z1 - z0 : x1 - x0;
            for (int v = 1; v < n; v++) ctx.set(alongX ? a : a + v, h, alongX ? b + v : b, logAxis(CORNER, ctx.worldAxis(alongX ? Direction.Axis.Z : Direction.Axis.X)));
            for (int v : new int[]{n / 3, n - n / 3}) ctx.set(alongX ? a : a + v, h - 1, alongX ? b + v : b, lamp());
        }
        return up;
    }

    /**
     * A stave hall: storeys of boards, each set back from the one below behind a steep skirt of shingles, a cross gable
     * with beasts' heads over them and a spire on top. One open room, lit by a row of windows under every roof.
     */
    private static int staves(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int storeys, int h, int inset, int spire) {
        int y = 0, highest = 0;
        for (int s = 0; s < storeys; s++) {
            int i = s * inset, ax = x0 + i, az = z0 + i, bx = x1 - i, bz = z1 - i;
            if (s > 0) skirt(ctx, ax - inset - 2, az - inset - 2, bx + inset + 2, bz + inset + 2, y - 1, inset + 2, SHINGLE);
            walls(ctx, ax, az, bx, bz, y, h + (s > 0 ? inset : 0), false, STAVE);
            if (s > 0) {
                y += inset;
                for (int x = ax; x <= bx; x++) for (int z = az; z <= bz; z++) {     // clear what the skirt left inside
                    boolean edge = x == ax || x == bx || z == az || z == bz, corner = (x == ax || x == bx) && (z == az || z == bz);
                    if (!edge) for (int k = y - inset - 1; k < y; k++) ctx.set(x, k, z, AIR);
                    else if (!corner && ((x == ax || x == bx ? z - az : x - ax) & 1) == 1) ctx.set(x, y + h - 2, z, PANE);
                }
            }
            y += h;
        }
        int i = (storeys - 1) * inset, ax = x0 + i, az = z0 + i, bx = x1 - i, bz = z1 - i;
        boolean alongX = bx - ax > bz - az;
        highest = gable(ctx, ax - 2, az - 2, bx + 2, bz + 2, y - 1, alongX, 2, 1, SHINGLE, true);
        walls(ctx, ax, az, bx, bz, y - h, h, false, STAVE);
        for (int x = ax + 1; x < bx; x += 2) for (int z : new int[]{az, bz}) ctx.set(x, y - 2, z, PANE);
        if (spire > 0) {
            int cx = (ax + bx) / 2, cz = (az + bz) / 2, ridge = y - 1 + (Math.min(bx - ax, bz - az) + 4) / 2;
            for (int a = -spire; a <= spire; a++) for (int b = -spire; b <= spire; b++) for (int k = ridge - spire; k < ridge + 4; k++) {
                boolean edge = Math.max(Math.abs(a), Math.abs(b)) == spire, corner = Math.abs(a) == spire && Math.abs(b) == spire;
                ctx.set(cx + a, k, cz + b, corner ? CORNER : edge ? k == ridge + 2 ? PANE : STAVE : k == ridge + 3 ? lampUnder(a, b) : AIR);
            }
            highest = Math.max(highest, spire(ctx, cx, cz, spire + 1, ridge + 4));
        }
        return highest;
    }

    private static BlockState lampUnder(int a, int b) {
        return a == 0 && b == 0 ? lamp() : AIR;
    }

    // ------------------------------------------------------------------ the buildings

    /** Builds this lot's Nordic version, or returns false when the building keeps its ordinary recipe. */
    static boolean build(BuildingKit.BuildCtx ctx) {
        switch (ctx.lot.type()) {
            case KEEP -> greatHall(ctx);
            case CITY_HALL -> thingHall(ctx);
            case CIVIC_HALL -> crossHall(ctx);
            case GRAND_HQ -> watchHall(ctx);
            case RESEARCH_INSTITUTE -> loreHouse(ctx);
            case AUCTION_HOUSE -> auction(ctx);
            case DEPARTMENT_STORE -> market(ctx);
            case CLINIC -> healers(ctx);
            case TEMPLE, CATHEDRAL -> staveTemple(ctx);
            case CLOCK_TOWER -> bellTower(ctx);
            default -> { return false; }
        }
        return true;
    }

    /** The jarl's hall: a turf-roofed longhouse on a stone terrace, a fire down its middle and the high seat at its end. */
    private static void greatHall(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, h = 8;
        yard(ctx, 48);
        int half = Math.min(12, w / 2 - 4), x0 = cx - half, x1 = cx + half, z0 = 5, z1 = d - 4;
        longhouse(ctx, x0, z0, x1, z1, h, false, TURF, STAVE);
        for (int z = z0 + 3; z <= z1 - 3; z += 4) for (int side = -1; side <= 1; side += 2) {   // raking buttresses along the walls
            int bx = side < 0 ? x0 - 2 : x1 + 2;
            for (int k = 1; k <= 4; k++) ctx.set(bx, k, z, CORNER);
            ctx.set(bx - side, 5, z, stair(Blocks.DARK_OAK_STAIRS, ctx.worldDir(side < 0 ? Direction.EAST : Direction.WEST), Half.BOTTOM));
        }
        door(ctx, cx, 0, z0);
        if (w >= 37) for (int side = -1; side <= 1; side += 2) {        // a watch tower at each front corner
            int tx = cx + side * (w / 2 - 3);
            tower(ctx, tx, 4, 2, 13, false);
        }
        hearth(ctx, cx, z0 + 6, z1 - 10, 0);
        feast(ctx, x0, x1, z0 + 3, z1 - 8, 1);
        for (int z = z0 + 4; z <= z1 - 6; z += 5) for (int side = -1; side <= 1; side += 2) {
            for (int k = 1; k <= h + 3; k++) ctx.set(cx + side * 6, k, z, k == 3 ? Blocks.CHISELED_TUFF.defaultBlockState() : CORNER);
        }
        for (int x = cx - 5; x <= cx + 5; x++) for (int z = z1 - 5; z < z1; z++) {
            ctx.set(x, 1, z, z == z1 - 5 ? stair(Blocks.DARK_OAK_STAIRS, ctx.worldDir(Direction.SOUTH), Half.BOTTOM) : DARK);
        }
        BuildingKit.placeArmchair(ctx, cx, 2, z1 - 2, Direction.NORTH);
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 2; k <= 5; k++) ctx.set(cx + side * 2, k, z1 - 1, k == 5 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.CHISELED_TUFF.defaultBlockState());
            ctx.set(cx + side * 4, 2, z1 - 2, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, ctx.worldDir(Direction.NORTH)));
        }
        for (int i = 0; i < 6; i++) {
            int x = (i & 1) == 0 ? x0 + 4 : x1 - 4;
            BuildingKit.placeBed(ctx, x, 1, z1 - 6 + i / 2 * 2 - (i / 2 == 2 ? 6 : 0), (i & 1) == 0 ? Direction.WEST : Direction.EAST, Blocks.RED_BED);
        }
        BuildingKit.placeWaypointStone(ctx, cx + 4, 1, z0 + 2);
        ctx.markers.workSpot = ctx.world(cx, 1, z1 - 7);
    }

    /** A square stave tower: ladder inside, an open lookout under the spire. */
    private static int tower(BuildingKit.BuildCtx ctx, int cx, int cz, int r, int h, boolean bell) {
        walls(ctx, cx - r, cz - r, cx + r, cz + r, 0, h, false, STAVE);
        floor(ctx, cx - r + 1, cz - r + 1, cx + r - 1, cz + r - 1, 0, STONE);
        for (int a = -r - 1; a <= r + 1; a++) for (int b = -r - 1; b <= r + 1; b++) {
            boolean rim = Math.max(Math.abs(a), Math.abs(b)) == r + 1;
            ctx.set(cx + a, h, cz + b, rim ? top(Blocks.DARK_OAK_SLAB) : DARK);
            if (rim) ctx.set(cx + a, h + 1, cz + b, Math.abs(a) == Math.abs(b) ? CORNER : Blocks.SPRUCE_FENCE.defaultBlockState());
            if (rim && Math.abs(a) == Math.abs(b)) for (int k = 2; k <= 4; k++) ctx.set(cx + a, h + k, cz + b, CORNER);
        }
        for (int k = 1; k <= h; k++) {
            ctx.set(cx, k, cz + 1, POST);
            ctx.set(cx, k, cz, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, ctx.worldDir(Direction.NORTH)));
        }
        for (int k = 1; k <= 2; k++) ctx.set(cx, k, cz - r, AIR);
        floor(ctx, cx - r - 1, cz - r - 1, cx + r + 1, cz + r + 1, h + 5, DARK);
        ctx.set(cx, h + 4, cz, bell ? Blocks.BELL.defaultBlockState().setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT,
                net.minecraft.world.level.block.state.properties.BellAttachType.CEILING) : lamp());
        return spire(ctx, cx, cz, r + 2, h + 6);
    }

    /** The thing: where the free folk speak. A longhouse across the lot with a stone ring before the speaker. */
    private static void thingHall(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, h = 7;
        yard(ctx, 36);
        longhouse(ctx, 3, 4, w - 4, d - 4, h, true, SHINGLE, Blocks.RED_TERRACOTTA.defaultBlockState());
        door(ctx, cx, 0, 4);
        hearth(ctx, cx, d / 2 - 1, d / 2 + 1, 0);
        for (int a = -7; a <= 7; a++) for (int b = -4; b <= 4; b++) {
            double q = Math.hypot(a, b * 1.7);
            if (q > 5.8 && q < 7.4 && (Math.abs(a) > 2 || b > 0)) ctx.set(cx + a, 1, d / 2 + b, Blocks.TUFF_BRICK_SLAB.defaultBlockState());
        }
        ctx.set(cx, 1, d - 6, facing(Blocks.LECTERN, ctx, Direction.NORTH));
        for (int side = -1; side <= 1; side += 2) for (int k = 1; k <= 4; k++) ctx.set(cx + side * 3, k, d - 6, k == 4 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.CHISELED_TUFF.defaultBlockState());
        for (int x = 6; x <= w - 7; x += 4) if (Math.abs(x - cx) > 5) BuildingKit.placeDeskWithChair(ctx, x, 1, 7, Direction.NORTH);
        ctx.markers.workSpot = ctx.world(cx, 1, d - 7);
    }

    /** The council's house: two halls crossing, a spire over the middle. */
    private static void crossHall(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, cz = d / 2;
        yard(ctx, 38);
        int arm = Math.min(w, d) / 2 - 3;
        staves(ctx, cx - arm, cz - arm + 1, cx + arm, cz + arm - 1, 2, 6, 4, 2);
        door(ctx, cx, 0, cz - arm + 1);
        hearth(ctx, cx, cz - 2, cz + 2, 0);
        ctx.set(cx, 1, cz + 5, facing(Blocks.LECTERN, ctx, Direction.NORTH));
        for (int a = -arm + 3; a <= arm - 3; a += 2) if (Math.abs(a) > 3) BuildingKit.placeChair(ctx, cx + a, 1, cz, a < 0 ? Direction.EAST : Direction.WEST);
        BuildingKit.placeWaypointStone(ctx, cx + 5, 1, cz + 5);
        ctx.markers.workSpot = ctx.world(cx, 1, cz + 6);
    }

    /** The Hunter's Association in the capital: the tallest stave hall on the islands, with its blue light on top. */
    private static void watchHall(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, cz = d / 2, r = Math.min(w, d) / 2 - 3;
        yard(ctx, 80);
        staves(ctx, cx - r, cz - r, cx + r, cz + r, 4, 9, 2, 2);
        door(ctx, cx, 0, cz - r);
        for (int side = -1; side <= 1; side += 2) for (int q = -1; q <= 1; q += 2) {
            for (int k = 1; k <= 34; k++) ctx.set(cx + side * 3, k, cz + q * 3, k % 9 == 4 ? Blocks.CHISELED_TUFF.defaultBlockState() : CORNER);
            for (int k = 6; k <= 30; k += 8) ctx.set(cx + side * 2, k, cz + q * 3, Blocks.SEA_LANTERN.defaultBlockState());
        }
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            int q = u * u + v * v;
            if (q <= 17 && q >= 11 && Math.abs(u) + Math.abs(v) != 6) ctx.set(cx + u, 0, cz + v, Blocks.GOLD_BLOCK.defaultBlockState());
            else if (q <= 2) ctx.set(cx + u, 0, cz + v, Blocks.LAPIS_BLOCK.defaultBlockState());
        }
        for (int x = cx - 6; x <= cx + 6; x++) ctx.set(x, 1, cz + r - 4, top(Blocks.DARK_OAK_SLAB));
        BuildingKit.placeWaypointStone(ctx, cx - r + 2, 1, cz - r + 2);
        BuildingKit.placeWaypointStone(ctx, cx + r - 2, 1, cz - r + 2);
        ctx.markers.workSpot = ctx.world(cx, 1, cz + r - 3);
    }

    /** The house of runes: carved stones and shelves in a turf-roofed hall. */
    private static void loreHouse(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2;
        yard(ctx, 36);
        longhouse(ctx, 3, 4, w - 4, d - 4, 7, true, TURF, STAVE);
        door(ctx, cx, 0, 4);
        for (int x = 6; x <= w - 7; x += 3) if (Math.abs(x - cx) > 2) for (int z = 8; z <= d - 8; z++) for (int k = 1; k <= 3; k++) ctx.set(x, k, z, Blocks.BOOKSHELF.defaultBlockState());
        for (int side = -1; side <= 1; side += 2) for (int k = 1; k <= 5; k++) ctx.set(cx + side * 2, k, d - 6, k == 3 ? Blocks.CHISELED_TUFF_BRICKS.defaultBlockState() : Blocks.POLISHED_TUFF.defaultBlockState());
        ctx.set(cx, 1, d - 6, Blocks.ENCHANTING_TABLE.defaultBlockState());
        ctx.set(5, 1, d - 6, top(Blocks.DARK_OAK_SLAB));
        ctx.set(5, 2, d - 6, Blocks.BREWING_STAND.defaultBlockState());
        ctx.markers.workSpot = ctx.world(cx, 1, d - 8);
    }

    private static void auction(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2;
        yard(ctx, 36);
        longhouse(ctx, 3, 4, w - 4, d - 4, 7, true, SHINGLE, Blocks.YELLOW_TERRACOTTA.defaultBlockState());
        door(ctx, cx, 0, 4);
        for (int x = 6; x <= w - 7; x++) for (int z = d - 7; z <= d - 5; z++) ctx.set(x, 1, z, DARK);
        ctx.set(cx, 2, d - 7, facing(Blocks.LECTERN, ctx, Direction.NORTH));
        ctx.set(cx - 3, 2, d - 5, Blocks.DECORATED_POT.defaultBlockState());
        ctx.set(cx + 3, 2, d - 5, Blocks.CHEST.defaultBlockState());
        for (int z = 7; z <= d - 9; z += 2) for (int x = 6; x <= w - 7; x++) if (Math.abs(x - cx) > 1) {
            ctx.set(x, 1, z, stair(Blocks.SPRUCE_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
        }
        ctx.markers.workSpot = ctx.world(cx, 2, d - 6);
    }

    /** The covered market: a longhouse with its walls left open between the posts, stalls under sailcloth. */
    private static void market(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2;
        yard(ctx, 34);
        longhouse(ctx, 2, 3, w - 3, d - 3, 7, true, TURF, STAVE);
        for (int x = 2; x <= w - 3; x++) for (int z = 3; z <= d - 3; z++) {
            boolean ex = x == 2 || x == w - 3, ez = z == 3 || z == d - 3;
            if (!ex && !ez || ex && ez || Math.floorMod(ez ? x - cx : z - (3 + d - 3) / 2, 4) == 2) continue;
            for (int k = 1; k <= 5; k++) ctx.set(x, k, z, AIR);
        }
        Block[] cloth = {Blocks.RED_WOOL, Blocks.WHITE_WOOL, Blocks.YELLOW_WOOL, Blocks.BLUE_WOOL};
        Block[] goods = {Blocks.BARREL, Blocks.HAY_BLOCK, Blocks.DECORATED_POT, Blocks.PUMPKIN, Blocks.DRIED_KELP_BLOCK};
        int i = 0;
        for (int z = 6; z <= d - 6; z += 5) for (int x = 4; x <= w - 7; x += 5, i++) for (int k = 0; k < 3; k++) {
            if (Math.abs(x + k - cx) <= 1) continue;
            ctx.set(x + k, 1, z, k == 1 ? goods[i % goods.length].defaultBlockState() : top(Blocks.SPRUCE_SLAB));
            if (k != 1) for (int y = 2; y <= 3; y++) ctx.set(x + k, y, z, Blocks.SPRUCE_FENCE.defaultBlockState());
            ctx.set(x + k, 4, z, cloth[i % cloth.length].defaultBlockState());
        }
        ctx.markers.workSpot = ctx.world(cx, 1, d / 2);
    }

    private static void healers(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2;
        yard(ctx, 30);
        longhouse(ctx, 2, 3, w - 3, d - 3, 6, true, TURF, Blocks.RED_TERRACOTTA.defaultBlockState());
        door(ctx, cx, 0, 3);
        for (int i = 0; i < 6; i++) {
            int x = i < 3 ? 3 + i * 2 - (i == 2 ? 4 : 0) : w - 4 - (i - 3) * 2 + (i == 5 ? 4 : 0);
            BuildingKit.placeBed(ctx, x, 1, i % 3 == 2 ? 5 : d - 6, i % 3 == 2 ? Direction.NORTH : Direction.SOUTH, Blocks.WHITE_BED);
        }
        ctx.set(cx - 1, 1, d - 4, Blocks.CAULDRON.defaultBlockState());
        ctx.set(cx, 1, d - 4, top(Blocks.DARK_OAK_SLAB));
        ctx.set(cx, 2, d - 4, Blocks.BREWING_STAND.defaultBlockState());
        ctx.markers.workSpot = ctx.world(cx, 1, d - 5);
    }

    /** The stave temple, small on a town's rise and huge in the capital: the old gods' posts stand along its aisle. */
    private static void staveTemple(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2;
        boolean great = d > 40;
        yard(ctx, great ? 60 : 38);
        int x0 = 3, z0 = great ? 8 : 5, x1 = w - 4, z1 = d - 4;
        if ((x1 - x0) % 2 != 0) x1--;
        cx = (x0 + x1) / 2;
        staves(ctx, x0, z0, x1, z1, great ? 3 : 2, great ? 8 : 6, great ? 3 : 2, great ? 2 : 1);
        door(ctx, w / 2 - (great ? 0 : 1), 0, z0);
        int aisle = great ? 6 : 3;
        for (int z = z0 + 4; z <= z1 - 5; z += 4) for (int side = -1; side <= 1; side += 2) {
            for (int k = 1; k <= (great ? 9 : 6); k++) ctx.set(cx + side * aisle, k, z, k == 1 ? STONE : k == 4 ? Blocks.CHISELED_TUFF.defaultBlockState() : CORNER);
        }
        for (int z = z0 + 1; z <= z1 - 4; z++) ctx.set(cx, 1, z, Blocks.RED_CARPET.defaultBlockState());
        // The altar: a ship's prow of stone between two fires.
        for (int x = cx - 2; x <= cx + 2; x++) ctx.set(x, 1, z1 - 3, Blocks.POLISHED_TUFF.defaultBlockState());
        for (int k = 2; k <= (great ? 7 : 4); k++) ctx.set(cx, k, z1 - 2, k == 4 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.CHISELED_TUFF_BRICKS.defaultBlockState());
        ctx.set(cx, 1, z1 - 2, STONE);
        for (int side = -1; side <= 1; side += 2) ctx.set(cx + side * 2, 2, z1 - 3, Blocks.CAMPFIRE.defaultBlockState());
        for (int z = z0 + 5; z <= z1 - 8; z += 2) for (int side = -1; side <= 1; side += 2) for (int k = 2; k < aisle; k++) {
            ctx.set(cx + side * k, 1, z, stair(Blocks.SPRUCE_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
        }
        BuildingKit.placeBed(ctx, x1 - 1, 1, z1 - 2, Direction.SOUTH, Blocks.WHITE_BED);
        ctx.markers.workSpot = ctx.world(cx, 1, z1 - 5);
    }

    /**
     * The harbour (§36m): a stone quay along the shore with a ferry house, nets, casks and a crane on it, a pier on posts,
     * and the ferry itself lying at its end. {@link com.projectzero.transport.AirshipDock} says where the ship lies.
     */
    static void ferryDock(BuildingKit.BuildCtx ctx) {
        int w = com.projectzero.transport.AirshipDock.WIDTH, d = com.projectzero.transport.AirshipDock.DEPTH;
        int cx = com.projectzero.transport.AirshipDock.SHIP_X, end = com.projectzero.transport.AirshipDock.PIER_END, quay = 14, bank = 9;
        BlockState water = Blocks.WATER.defaultBlockState(), grass = Blocks.GRASS_BLOCK.defaultBlockState();
        // The land round it: cut back in steps from the quay and the water, never filled into the sea.
        for (int x = -bank; x < w + bank; x++) for (int z = -bank; z < d + bank; z++) {
            net.minecraft.core.BlockPos at = ctx.world(x, 0, z);
            if (ctx.clip != null && !ctx.clip.isInside(at)) continue;
            int out = Math.max(Math.max(-x, x - w + 1), Math.max(-z, z - d + 1)), floor = Math.max(0, out - 1);
            boolean cut = false;
            for (int y = 44; y > floor; y--) {
                net.minecraft.core.BlockPos p = at.above(y);
                if (ctx.clip != null && !ctx.clip.isInside(p) || ctx.level.getBlockState(p).isAir()) continue;
                ctx.setWorld(p, AIR);
                cut = true;
            }
            if (out > 0) {
                BlockState left = ctx.level.getBlockState(at.above(floor));
                if (cut && left.isSolid() && left.getFluidState().isEmpty()) ctx.setWorld(at.above(floor), out % 3 == 2 ? STONE : grass);
                continue;
            }
            if (z <= quay) {
                boolean face = z == quay || x == 0 || x == w - 1;
                for (int y = 1; y <= Airport.FILL; y++) {
                    net.minecraft.core.BlockPos p = at.below(y);
                    if (ctx.clip != null && !ctx.clip.isInside(p)) break;
                    BlockState cur = ctx.level.getBlockState(p);
                    if (!(face && y < 8) && cur.isSolid() && cur.getFluidState().isEmpty()) break;
                    ctx.setWorld(p, face ? y % 3 == 0 ? PAVING : STONE : STONE);
                }
                ctx.set(x, 0, z, z == quay ? Blocks.POLISHED_TUFF.defaultBlockState() : Math.abs(x - cx) <= 3 || (x * 5 + z * 3) % 13 == 0 ? PAVING : STONE);
                continue;
            }
            for (int y = 0; y >= -8; y--) {         // a berth deep enough to lie in
                BlockState cur = ctx.level.getBlockState(at.above(y));
                if (y >= -1 ? !cur.isAir() : cur.getFluidState().isEmpty()) ctx.setWorld(at.above(y), y >= -1 ? AIR : water);
            }
        }
        // The ferry house stands back from the quay's edge, its long side to the water.
        int hx0 = cx - 11, hx1 = cx + 11, hz0 = 2, hz1 = 10;
        longhouse(ctx, hx0, hz0, hx1, hz1, 6, true, TURF, Blocks.RED_TERRACOTTA.defaultBlockState());
        door(ctx, cx, 0, hz0);
        for (int x = cx - 2; x <= cx + 2; x++) for (int k = 1; k <= 4; k++) {
            ctx.set(x, k, hz1, Math.abs(x - cx) == 2 ? CORNER : k == 4 ? Blocks.CHISELED_TUFF.defaultBlockState() : AIR);
        }
        for (int x = hx0 + 1; x < hx1; x++) if (Math.abs(x - cx) > 3) {
            ctx.set(x, 1, hz0 + 1, stair(Blocks.SPRUCE_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
        }
        for (int x = cx + 4; x <= cx + 8; x++) ctx.set(x, 1, 7, x == cx + 6 ? facing(Blocks.LECTERN, ctx, Direction.NORTH) : top(Blocks.DARK_OAK_SLAB));
        ctx.set(cx - 5, 1, 7, STONE);
        ctx.set(cx - 5, 2, 7, Blocks.CAMPFIRE.defaultBlockState());
        ctx.markers.workSpot = ctx.world(cx + 6, 1, 8);
        // The pier: planks on tarred posts, straight on from the house's back door.
        for (int z = quay + 1; z < end; z++) for (int x = cx - 3; x <= cx + 3; x++) {
            boolean side = Math.abs(x - cx) == 3;
            ctx.set(x, 0, z, side ? DARK : STAVE);
            if (!side || (z - quay) % 4 != 2) continue;
            for (int y = 1; y >= -12; y--) {
                net.minecraft.core.BlockPos p = ctx.world(x, y, z);
                if (ctx.clip != null && !ctx.clip.isInside(p)) continue;
                if (y < -8 && ctx.level.getBlockState(p).isSolid()) break;
                ctx.setWorld(p, CORNER);
            }
            ctx.set(x, 2, z, Blocks.LANTERN.defaultBlockState());
        }
        // Bollards along the edge, and what lies about on any quay.
        for (int x = 3; x < w - 2; x += 6) if (Math.abs(x - cx) > 4) {
            ctx.set(x, 1, quay, CORNER);
            if (x % 12 == 3) ctx.set(x, 2, quay, Blocks.LANTERN.defaultBlockState());
        }
        BlockState[] goods = {Blocks.BARREL.defaultBlockState(), Blocks.HAY_BLOCK.defaultBlockState(), Blocks.DRIED_KELP_BLOCK.defaultBlockState(),
                Blocks.BARREL.defaultBlockState(), Blocks.COMPOSTER.defaultBlockState()};
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 9; i++) {
            int x = cx + side * (17 + i % 3), z = 4 + i / 3 * 2 + (i % 3 == 1 ? 1 : 0);
            ctx.set(x, 1, z, goods[(i + (side + 1)) % goods.length]);
            if (i % 4 == 0) ctx.set(x, 2, z, goods[0]);
        }
        for (int side = -1; side <= 1; side += 2) {     // drying racks with the day's catch
            int x0 = cx + side * 26;
            for (int z = 3; z <= 9; z += 3) {
                for (int k = 1; k <= 3; k++) for (int e = -4; e <= 4; e += 8) ctx.set(x0 + e, k, z, Blocks.SPRUCE_FENCE.defaultBlockState());
                for (int e = -4; e <= 4; e++) ctx.set(x0 + e, 4, z, logAxis(POST, ctx.worldAxis(Direction.Axis.X)));
                for (int e = -3; e <= 3; e++) if ((e + z) % 3 != 0) ctx.set(x0 + e, 3, z, Blocks.COBWEB.defaultBlockState());
            }
        }
        for (int k = 1; k <= 8; k++) ctx.set(cx - 14, k, quay - 1, CORNER);       // the crane
        for (int k = 0; k <= 5; k++) ctx.set(cx - 14, 8, quay - 2 + k, logAxis(CORNER, ctx.worldAxis(Direction.Axis.Z)));
        for (int k = 5; k <= 7; k++) ctx.set(cx - 14, k, quay + 3, Blocks.CHAIN.defaultBlockState());
        ctx.set(cx - 14, 4, quay + 3, Blocks.BARREL.defaultBlockState());

        com.projectzero.transport.TrainConsist ship = com.projectzero.transport.TrainConsist.get(
                com.projectzero.transport.AirshipDock.Kind.SEA.homeShip(ctx.lot.centerX(), ctx.lot.centerZ()));
        if (ship == null) return;
        net.minecraft.world.level.block.Rotation turn = com.projectzero.transport.TrainConsist.rotationFor(ctx.worldDir(Direction.WEST));
        com.projectzero.transport.AirshipDock.blocks(ship, (c, s) -> ctx.setAsIs(c[0], c[1], c[2], s.rotate(turn)));
    }

    private static void bellTower(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        yard(ctx, 48);
        tower(ctx, w / 2, d / 2, 3, 20, true);
        skirt(ctx, w / 2 - 5, d / 2 - 5, w / 2 + 5, d / 2 + 5, 6, 2, SHINGLE);
        ctx.markers.workSpot = ctx.world(w / 2, 1, 0);
    }
}
