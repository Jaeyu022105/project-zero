package com.projectzero.worldgen.civ.building;

import com.projectzero.den.DenBlocks;
import com.projectzero.registry.ModNature;
import com.projectzero.registry.ModStreetscape;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

import static com.projectzero.worldgen.civ.building.ModernBuildings.stairFlight;

/**
 * Towns of the third continent (DESIGN-DOCUMENT §36e): red posts, paper lattice, white plaster and tiled roofs that run
 * nearly flat at the eaves and sweep up at the corners. Small houses keep their own recipes and only take the roof from
 * here ({@link #houseRoof}); the civic buildings have their own versions on the same lots, with the same doors and services.
 * The landmark temples (tools/worldgen/temples.py) are drawn by the same rules.
 */
final class TempleBuildings {
    private TempleBuildings() {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState POST = Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState();
    private static final BlockState PLASTER = Blocks.CALCITE.defaultBlockState();
    private static final BlockState PLANK = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE_BRICKS.defaultBlockState();
    private static final ModStreetscape.Roof JADE = ModStreetscape.JADE_ROOF, SLATE = ModStreetscape.SLATE_ROOF,
            VERMILION = ModStreetscape.VERMILION_ROOF;
    /** How far the big roofs reach out over the walls; the lots leave three blocks round them. */
    private static final int OVER = 2;

    private static BlockState lime() { return ModNature.LIMESTONE.get().defaultBlockState(); }
    private static BlockState beam() { return DenBlocks.COURT_LACQUER.get().defaultBlockState(); }
    static BlockState lattice() { return DenBlocks.COURT_LATTICE.get().defaultBlockState(); }
    private static BlockState lamp(boolean hanging) {
        return ModNature.SPIRIT_LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, hanging);
    }
    private static BlockState top(Block slab) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    // ------------------------------------------------------------------ roofs

    /** Height over the eave, in half blocks, {@code d} blocks in from it. The house roof has a shorter flat edge. */
    private static int rise(int d, boolean steep) {
        return steep ? (d <= 3 ? d + 1 : 2 * d - 2) : d < 2 ? d : 2 * (d - 1);
    }

    /**
     * A hipped roof over the eave rectangle. {@code stop} is how many blocks in it runs before a storey above takes
     * over, or -1 for a whole roof with its ridge. Returns the y above its highest block.
     */
    static int roof(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int y, ModStreetscape.Roof mat, int stop, boolean steep) {
        int deepest = Math.min(x1 - x0, z1 - z0) / 2, last = stop < 0 ? deepest : Math.min(stop, deepest), highest = y;
        Block slab = mat.slab().get(), stairs = mat.stairs().get();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int dw = x - x0, de = x1 - x, dn = z - z0, ds = z1 - z, d = Math.min(Math.min(dw, de), Math.min(dn, ds));
            if (d > last) continue;
            int v = rise(d, steep), corner = Math.max(Math.min(dw, de), Math.min(dn, ds));
            if (d == 0) v += corner == 0 && !steep ? 2 : corner <= (steep ? 0 : 2) ? 1 : 0;
            else if (d == 1 && corner <= 2 && !steep) v += 1;
            int cy = y + v / 2;
            if (stop < 0 && d == deepest) {
                ctx.set(x, cy, z, mat.full().get().defaultBlockState());
                ctx.set(x, cy + 1, z, slab.defaultBlockState());
                highest = Math.max(highest, cy + 2);
                continue;
            }
            if (v % 2 == 1) ctx.set(x, cy, z, top(slab));
            else if (d < 2 && !steep) ctx.set(x, cy, z, slab.defaultBlockState());
            else ctx.set(x, cy, z, slope(ctx, stairs, dw == d, de == d, dn == d, ds == d));
            highest = Math.max(highest, cy + 1);
        }
        if (stop < 0) { // the ends of the ridge turn up
            int ry = y + rise(deepest, steep) / 2 + 1;
            if (x1 - x0 >= z1 - z0) for (int z = z0 + deepest; z <= z1 - deepest; z++) {
                if (x1 - x0 == z1 - z0) break;
                ctx.set(x0 + deepest, ry, z, BuildingKit.stair(stairs, ctx.worldDir(Direction.WEST), Half.BOTTOM));
                ctx.set(x1 - deepest, ry, z, BuildingKit.stair(stairs, ctx.worldDir(Direction.EAST), Half.BOTTOM));
            } else for (int x = x0 + deepest; x <= x1 - deepest; x++) {
                ctx.set(x, ry, z0 + deepest, BuildingKit.stair(stairs, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
                ctx.set(x, ry, z1 - deepest, BuildingKit.stair(stairs, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
            }
        }
        return highest;
    }

    /** Roof stair climbing away from the edges it is nearest to; worldgen runs no shape updates, so corners are turned here. */
    private static BlockState slope(BuildingKit.BuildCtx ctx, Block stairs, boolean w, boolean e, boolean n, boolean s) {
        Direction up;
        StairsShape shape = StairsShape.STRAIGHT;
        if (n && !s) {
            up = Direction.SOUTH;
            if (w != e) shape = w ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
        } else if (s && !n) {
            up = Direction.NORTH;
            if (w != e) shape = w ? StairsShape.OUTER_RIGHT : StairsShape.OUTER_LEFT;
        } else {
            up = w ? Direction.EAST : Direction.WEST;
        }
        return BuildingKit.stair(stairs, ctx.worldDir(up), Half.BOTTOM).setValue(StairBlock.SHAPE, shape);
    }

    /** The roof of an ordinary house, over walls whose top course is at {@code y}. */
    static void houseRoof(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int y, boolean alt) {
        ModStreetscape.Roof mat = ctx.pal.roofStairsA() == JADE.stairs().get() != alt ? JADE : SLATE;
        int up = roof(ctx, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y, mat, -1, true);
        if (x1 - x0 == z1 - z0) ctx.set((x0 + x1) / 2, up - 1, (z0 + z1) / 2, mat.full().get().defaultBlockState());
    }

    /** Lanterns under the corners of an eave and upside-down steps under it, all round a wall. */
    private static void eaves(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int y) {
        Block m = Blocks.MANGROVE_STAIRS;
        for (int x = x0; x <= x1; x++) {
            ctx.set(x, y - 1, z0 - 1, BuildingKit.stair(m, ctx.worldDir(Direction.SOUTH), Half.TOP));
            ctx.set(x, y - 1, z1 + 1, BuildingKit.stair(m, ctx.worldDir(Direction.NORTH), Half.TOP));
        }
        for (int z = z0; z <= z1; z++) {
            ctx.set(x0 - 1, y - 1, z, BuildingKit.stair(m, ctx.worldDir(Direction.EAST), Half.TOP));
            ctx.set(x1 + 1, y - 1, z, BuildingKit.stair(m, ctx.worldDir(Direction.WEST), Half.TOP));
        }
        for (int x : new int[]{x0 - 1, x1 + 1}) for (int z : new int[]{z0 - 1, z1 + 1}) ctx.set(x, y - 1, z, lamp(true));
    }

    // ------------------------------------------------------------------ halls

    /**
     * One storey: a floor plate at {@code yb}, red posts every fourth block, plaster below and paper lattice above, and a
     * painted beam on top. {@code sill} is how many courses are plaster (the lower ones stand behind the roof below).
     */
    private static void storey(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int yb, int h, int sill,
                               BlockState floor, boolean plate) {
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
            if (!ex && !ez) {
                ctx.set(x, yb, z, plate ? floor : AIR);
                for (int y = yb + 1; y < yb + h; y++) ctx.set(x, y, z, AIR);
                continue;
            }
            ctx.set(x, yb, z, floor.is(PLANK.getBlock()) ? beam() : floor);
            boolean post = ex && ez || Math.floorMod((ez ? x - cx : z - cz) + 2, 4) == 0;
            for (int k = 1; k < h; k++) {
                ctx.set(x, yb + k, z, k == h - 1 ? beam() : post ? POST : k <= sill ? PLASTER : lattice());
            }
        }
    }

    /**
     * Storeys of {@code h} blocks from {@code y0} up, each {@code inset} blocks smaller than the one below, with a roof
     * round every storey and the ridge on top. {@code open}: one tall room with clerestories instead of floors and stairs.
     * Returns the y above the ridge.
     */
    private static int hall(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int y0, int storeys, int h, int inset,
                            ModStreetscape.Roof mat, boolean open, int stairX) {
        int highest = y0;
        for (int s = 0; s < storeys; s++) {
            int i = s * inset, ax = x0 + i, az = z0 + i, bx = x1 - i, bz = z1 - i, yb = y0 + s * h, yt = yb + h;
            boolean last = s == storeys - 1;
            if (s > 0) roof(ctx, ax - inset - OVER, az - inset - OVER, bx + inset + OVER, bz + inset + OVER, yb, mat, OVER + inset, false);
            storey(ctx, ax, az, bx, bz, yb, h, s == 0 ? 1 : inset + 1, s == 0 ? lime() : PLANK, s == 0 || !open);
            if (s > 0 && !open) stairFlight(ctx, stairX, bz + inset - 2, yb - h, h, Blocks.SPRUCE_STAIRS);
            eaves(ctx, ax, az, bx, bz, yt);
            if (last) {
                for (int x = ax; x <= bx; x++) for (int z = az; z <= bz; z++) {
                    boolean edge = x == ax || x == bx || z == az || z == bz;
                    ctx.set(x, yt, z, edge ? beam() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
                }
                highest = roof(ctx, ax - OVER, az - OVER, bx + OVER, bz + OVER, yt, mat, -1, false);
            }
            if (!open || last) for (int x = ax + 3; x <= bx - 3; x += 5) BuildingKit.hangLantern(ctx, x, yt - 1, (az + bz) / 2);
        }
        return highest;
    }

    /** The way in: three wide, a lacquered lintel, a step in front and a lantern on each side. */
    private static void portal(BuildingKit.BuildCtx ctx, int cx, int y0, int z) {
        for (int x = cx - 2; x <= cx + 2; x++) for (int y = 1; y <= 4; y++) {
            ctx.set(x, y0 + y, z, Math.abs(x - cx) == 2 ? POST : y == 4 ? beam() : AIR);
        }
        for (int x = cx - 1; x <= cx + 1; x++) {
            ctx.set(x, y0, z - 1, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
        }
        for (int side = -1; side <= 1; side += 2) {
            ctx.set(cx + side * 3, y0 + 4, z - 1, Blocks.MANGROVE_SLAB.defaultBlockState());   // low half: a lantern can hang from it
            ctx.set(cx + side * 3, y0 + 3, z - 1, lamp(true));
        }
    }

    /**
     * A pagoda: square storeys, each a block smaller all round than the one below, a post with a ladder up the middle,
     * and a gilded spire. {@code bell}: the top storey is open, with a bell in it. Returns the y above the roof.
     */
    static int pagoda(BuildingKit.BuildCtx ctx, int cx, int cz, int half, int y0, int storeys, int h, ModStreetscape.Roof mat, boolean bell) {
        int highest = y0;
        for (int s = 0; s < storeys; s++) {
            int r = half - s, yb = y0 + s * h, yt = yb + h;
            if (s > 0) roof(ctx, cx - r - 1 - OVER, cz - r - 1 - OVER, cx + r + 1 + OVER, cz + r + 1 + OVER, yb, mat, OVER + 1, false);
            storey(ctx, cx - r, cz - r, cx + r, cz + r, yb, h, s == 0 ? 1 : 2, s == 0 ? lime() : PLANK, true);
            eaves(ctx, cx - r, cz - r, cx + r, cz + r, yt);
            if (s < storeys - 1) continue;
            if (bell) for (int u = -r; u <= r; u++) for (int v = -r; v <= r; v++) {
                if (Math.max(Math.abs(u), Math.abs(v)) != r || Math.abs(u) == Math.abs(v)) continue;
                for (int y = yb + 3; y < yt - 1; y++) ctx.set(cx + u, y, cz + v, AIR);
            }
            for (int u = -r; u <= r; u++) for (int v = -r; v <= r; v++) {
                ctx.set(cx + u, yt, cz + v, Math.max(Math.abs(u), Math.abs(v)) == r ? beam() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
            }
            highest = roof(ctx, cx - r - OVER, cz - r - OVER, cx + r + OVER, cz + r + OVER, yt, mat, -1, false);
        }
        int upTo = y0 + (storeys - 1) * h;
        for (int y = y0 + 1; y <= upTo; y++) {
            ctx.set(cx, y, cz + 1, POST);
            ctx.set(cx, y, cz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, ctx.worldDir(Direction.NORTH)));
        }
        if (bell) ctx.set(cx, y0 + storeys * h - 1, cz, Blocks.BELL.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
        ctx.set(cx, highest - 1, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        ctx.set(cx, highest, cz, Blocks.LIGHTNING_ROD.defaultBlockState());
        return highest + 1;
    }

    /** A stone terrace {@code high} blocks tall with a wide flight up the front from {@code zStair}. */
    private static void podium(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int high, int cx, int half) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            for (int y = 0; y <= high; y++) ctx.set(x, y, z, y == high ? lime() : edge ? STONE : lime());
            if (edge && !(z == z0 && Math.abs(x - cx) <= half)) {
                boolean pillar = (x - x0) % 4 == 0 && (z - z0) % 4 == 0 || (x == x0 || x == x1) && (z == z0 || z == z1);
                ctx.set(x, high + 1, z, pillar ? lime() : ModStreetscape.STONE_BALUSTRADE.get().defaultBlockState());
                if (pillar) ctx.set(x, high + 2, z, lamp(false));
            }
        }
        for (int k = 1; k <= high; k++) for (int x = cx - half; x <= cx + half; x++) {
            int z = z0 - 1 - high + k;
            for (int y = 1; y < k; y++) ctx.set(x, y, z, STONE);
            ctx.set(x, k, z, x == cx - half || x == cx + half ? lime() : BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
        }
    }

    private static void paved(BuildingKit.BuildCtx ctx) {
        for (int x = 0; x < ctx.lot.width(); x++) for (int z = 0; z < ctx.lot.depth(); z++) {
            ctx.set(x, 0, z, (x + z) % 5 == 0 ? lime() : STONE);
        }
    }

    private static void lampPost(BuildingKit.BuildCtx ctx, int x, int y, int z) {
        ctx.set(x, y, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
        ctx.set(x, y + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
        ctx.set(x, y + 2, z, lamp(false));
    }

    private static void mats(BuildingKit.BuildCtx ctx, int x0, int x1, int z0, int z1, int y, int cx) {
        for (int z = z0; z <= z1; z += 2) for (int x = x0; x <= x1; x += 2) {
            if (Math.abs(x - cx) > 1) ctx.set(x, y, z, Blocks.RED_CARPET.defaultBlockState());
        }
    }

    /** Altar with candles before a seated figure, facing the door. */
    private static void altar(BuildingKit.BuildCtx ctx, int x, int y, int z) {
        for (int dx = -2; dx <= 2; dx++) {
            ctx.set(x + dx, y, z, BuildingKit.stair(Blocks.DARK_OAK_STAIRS, ctx.worldDir(Direction.NORTH), Half.TOP));
        }
        BlockState candle = Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 4)
                .setValue(net.minecraft.world.level.block.CandleBlock.LIT, true);
        for (int dx = -2; dx <= 2; dx += 2) ctx.set(x + dx, y + 1, z, candle);
        for (int dx = -1; dx <= 1; dx++) ctx.set(x + dx, y, z + 2, Blocks.POLISHED_DIORITE.defaultBlockState());
        ctx.set(x, y + 1, z + 2, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        ctx.set(x, y + 2, z + 2, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        ctx.set(x - 1, y + 1, z + 2, BuildingKit.stair(Blocks.QUARTZ_STAIRS, ctx.worldDir(Direction.EAST), Half.BOTTOM));
        ctx.set(x + 1, y + 1, z + 2, BuildingKit.stair(Blocks.QUARTZ_STAIRS, ctx.worldDir(Direction.WEST), Half.BOTTOM));
    }

    private static BlockState facing(Block b, BuildingKit.BuildCtx ctx, Direction local) {
        return b.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(local));
    }

    // ------------------------------------------------------------------ the buildings

    /** Builds this lot's temple version, or returns false when the building keeps its ordinary recipe. */
    static boolean build(BuildingKit.BuildCtx ctx) {
        switch (ctx.lot.type()) {
            case KEEP -> palace(ctx);
            case CITY_HALL -> magistrate(ctx);
            case CIVIC_HALL -> roundHall(ctx);
            case GRAND_HQ -> hunterPagoda(ctx);
            case RESEARCH_INSTITUTE -> library(ctx);
            case AUCTION_HOUSE -> auction(ctx);
            case DEPARTMENT_STORE -> market(ctx);
            case CLINIC -> healers(ctx);
            case TEMPLE -> temple(ctx);
            case CATHEDRAL -> greatTemple(ctx);
            case CLOCK_TOWER -> bellTower(ctx);
            case GATE_TOWER -> gate(ctx);
            default -> { return false; }
        }
        return true;
    }

    /** The palace: a terrace, a three-roofed throne hall on it and a watch pagoda at each front corner. */
    private static void palace(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, high = 3, h = 7;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, ctx.lot.type().heightAbove());
        paved(ctx);
        podium(ctx, 0, high + 1, w - 1, d - 1, high, cx, 4);
        int x0 = w >= 37 ? 9 : 4, x1 = w - 1 - x0, z0 = high + 7, z1 = d - 4;
        hall(ctx, x0, z0, x1, z1, high, 3, h, 2, JADE, false, x0 + 6);
        portal(ctx, cx, high, z0);
        if (w >= 37) for (int tx : new int[]{5, w - 6}) {
            pagoda(ctx, tx, high + 7, 3, high, 3, 6, VERMILION, true);
            for (int y = 1; y <= 3; y++) ctx.set(tx, high + y, high + 4, AIR);
        }
        for (int z = z0 + 1; z <= z1 - 6; z++) for (int x = cx - 1; x <= cx + 1; x++) {
            ctx.set(x, high + 1, z, (x == cx ? Blocks.RED_CARPET : Blocks.YELLOW_CARPET).defaultBlockState());
        }
        for (int z = z0 + 4; z <= z1 - 7; z += 4) for (int side = -1; side <= 1; side += 2) {
            for (int y = 1; y < h; y++) ctx.set(cx + side * 4, high + y, z, y == 1 ? lime() : y == h - 1 ? beam() : POST);
        }
        for (int x = cx - 3; x <= cx + 3; x++) for (int z = z1 - 5; z <= z1 - 3; z++) {
            ctx.set(x, high + 1, z, z == z1 - 5 ? BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(Direction.SOUTH), Half.BOTTOM) : lime());
        }
        BuildingKit.placeArmchair(ctx, cx, high + 2, z1 - 3, Direction.NORTH);
        for (int side = -1; side <= 1; side += 2) ctx.set(cx + side * 2, high + 2, z1 - 3, Blocks.GOLD_BLOCK.defaultBlockState());
        BuildingKit.placeWaypointStone(ctx, cx + 6, high + 1, z0 + 2);
        for (int x = cx - 4; x <= cx + 4; x += 4) BuildingKit.placeTable(ctx, x, high + h + 1, z0 + 6);
        for (int i = 0; i < 6; i++) {
            int bx = cx + (i < 3 ? -2 - i * 2 : 2 + (i - 3) * 2);
            if (bx <= x0 + 4 || bx >= x1 - 4) continue;
            BuildingKit.placeBed(ctx, bx, high + 2 * h + 1, z0 + 6, Direction.NORTH, i % 2 == 0 ? Blocks.RED_BED : Blocks.YELLOW_BED);
        }
        ctx.markers.workSpot = ctx.world(cx, high + 1, z1 - 7);
    }

    /** The magistrate's court: a two-roofed hall on a low terrace, with a council floor above. */
    private static void magistrate(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, h = 7;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 2 * h + 14);
        paved(ctx);
        hall(ctx, 2, 3, w - 3, d - 2, 0, 2, h, 2, VERMILION, false, 5);
        portal(ctx, cx, 0, 3);
        lampPost(ctx, cx - 4, 1, 0);
        lampPost(ctx, cx + 4, 1, 0);
        for (int x = cx - 4; x <= cx + 4; x++) for (int z = d - 7; z <= d - 5; z++) ctx.set(x, 1, z, lime());
        ctx.set(cx, 2, d - 7, facing(Blocks.LECTERN, ctx, Direction.NORTH));
        mats(ctx, cx - 6, cx + 6, 7, d - 10, 1, cx);
        for (int x = cx - 4; x <= cx + 4; x += 4) BuildingKit.placeDeskWithChair(ctx, x, h + 1, 8, Direction.NORTH);
        ctx.markers.workSpot = ctx.world(cx, 2, d - 6);
    }

    /** The council hall: round, under three round roofs, one above the other. */
    private static void roundHall(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, cz = d / 2, r = Math.min(w, d) / 2 - 2, h = 6;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 32);
        paved(ctx);
        int y = 0, highest = 0;
        for (int s = 0; s < 3; s++, y += h) {
            int rs = r - 2 * s;
            for (int dx = -rs; dx <= rs; dx++) for (int dz = -rs; dz <= rs; dz++) {
                double q = Math.hypot(dx, dz);
                if (q > rs + 0.4) continue;
                boolean wall = q > rs - 0.6;
                if (s == 0) ctx.set(cx + dx, 0, cz + dz, lime());
                int turn = (int) Math.floor((Math.atan2(dz, dx) + Math.PI) / (Math.PI * 2) * 24);
                for (int k = s == 0 ? 1 : 0; k < h; k++) {
                    ctx.set(cx + dx, y + k, cz + dz, !wall ? AIR : k == h - 1 ? beam() : turn % 2 == 0 ? POST
                            : k <= (s == 0 ? 1 : 3) ? PLASTER : lattice());
                }
            }
            highest = roundRoof(ctx, cx, cz, rs + OVER, y + h, s < 2 ? OVER + 2 : -1);
        }
        ctx.set(cx, highest, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        ctx.set(cx, highest + 1, cz, Blocks.LIGHTNING_ROD.defaultBlockState());
        for (int side = -1; side <= 1; side += 2) for (int q = -1; q <= 1; q += 2) { // the four great posts
            for (int k = 1; k < y - 1; k++) ctx.set(cx + side * 3, k, cz + q * 3, POST);
            ctx.set(cx + side * 3, 4, cz + q * 4, lamp(false));
            ctx.set(cx + side * 3, 3, cz + q * 4, top(Blocks.MANGROVE_SLAB));
        }
        for (int x = cx - 1; x <= cx + 1; x++) for (int z = 0; z <= cz - r + 1; z++) for (int k = 1; k <= 3; k++) ctx.set(x, k, z, AIR);
        ctx.set(cx, 1, cz + 2, facing(Blocks.LECTERN, ctx, Direction.NORTH));
        for (int dx = -r + 3; dx <= r - 3; dx += 2) if (Math.abs(dx) > 3) BuildingKit.placeChair(ctx, cx + dx, 1, cz, dx < 0 ? Direction.EAST : Direction.WEST);
        BuildingKit.placeWaypointStone(ctx, cx + 4, 1, cz + 5);
        ctx.markers.workSpot = ctx.world(cx, 1, cz + 3);
    }

    /** Round roof with the same sweep, slate over jade. */
    private static int roundRoof(BuildingKit.BuildCtx ctx, int cx, int cz, int r, int y, int stop) {
        ModStreetscape.Roof mat = stop < 0 ? JADE : SLATE;
        int highest = y;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            double q = Math.hypot(dx, dz);
            if (q > r + 0.4) continue;
            int d = (int) Math.floor(r + 0.4 - q);
            if (stop >= 0 && d > stop) continue;
            int v = rise(d, false), cy = y + v / 2;
            Direction up = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.WEST : Direction.EAST) : dz > 0 ? Direction.NORTH : Direction.SOUTH;
            ctx.set(cx + dx, cy, cz + dz, v % 2 == 1 ? top(mat.slab().get()) : d < 2 ? mat.slab().get().defaultBlockState()
                    : q < 1 ? mat.full().get().defaultBlockState() : BuildingKit.stair(mat.stairs().get(), ctx.worldDir(up), Half.BOTTOM));
            highest = Math.max(highest, cy + 1);
        }
        return highest;
    }

    /** The Hunter's Association in the sky capital: a pagoda of nine storeys that can be seen from every gate. */
    private static void hunterPagoda(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, cz = d / 2, h = 6, storeys = 9;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, storeys * h + 12);
        paved(ctx);
        int half = Math.min(11, Math.min(w, d) / 2 - 2);
        pagoda(ctx, cx, cz, half, 0, storeys, h, JADE, false);
        portal(ctx, cx, 0, cz - half);
        // The Association's blue light in the top storey.
        int yb = (storeys - 1) * h, r = half - storeys + 1;
        for (int u = -r + 1; u < r; u++) for (int side = -1; side <= 1; side += 2) for (int k = 3; k <= 4; k++) {
            ctx.set(cx + u, yb + k, cz + side * r, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
            ctx.set(cx + side * r, yb + k, cz + u, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
        }
        ctx.set(cx, yb + h, cz, Blocks.SEA_LANTERN.defaultBlockState());
        ctx.set(cx, yb + h - 1, cz, Blocks.SEA_LANTERN.defaultBlockState());
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            int d2 = u * u + v * v;
            if (d2 <= 17 && d2 >= 11) ctx.set(cx + u, 0, cz - 4 + v, Blocks.GOLD_BLOCK.defaultBlockState());
            else if (d2 <= 2) ctx.set(cx + u, 0, cz - 4 + v, Blocks.LAPIS_BLOCK.defaultBlockState());
        }
        for (int x = cx - 6; x <= cx + 6; x++) ctx.set(x, 1, cz + half - 4, top(Blocks.DARK_OAK_SLAB));
        BuildingKit.placeWaypointStone(ctx, cx - half + 2, 1, cz - half + 2);
        BuildingKit.placeWaypointStone(ctx, cx + half - 2, 1, cz - half + 2);
        for (int s = 1; s < storeys; s++) {
            int rs = half - s;
            for (int u = -1; u <= 1; u += 2) {
                if (rs >= 5) BuildingKit.placeDeskWithChair(ctx, cx + u * 3, s * h + 1, cz - rs + 3, Direction.NORTH);
                ctx.set(cx + u * (rs - 1), s * h + 1, cz + rs - 1, lamp(false));
            }
        }
        for (int u = -1; u <= 1; u += 2) for (int v = -1; v <= 1; v += 2) BuildingKit.hangLantern(ctx, cx + u * 6, h - 1, cz + v * 5);
        ctx.markers.workSpot = ctx.world(cx, 1, cz + half - 3);
    }

    /** The scroll library: shelves below, reading rooms above and a small pagoda on the roof. */
    private static void library(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, h = 6;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 36);
        paved(ctx);
        hall(ctx, 1, 2, w - 2, d - 2, 0, 2, h, 1, SLATE, false, 3);
        pagoda(ctx, cx, d / 2, 3, 2 * h + 4, 2, 5, JADE, false);
        portal(ctx, cx, 0, 2);
        for (int x = 4; x <= w - 5; x += 3) {
            if (Math.abs(x - cx) <= 1) continue;
            for (int z = 6; z <= d - 7; z++) for (int y = 1; y <= 3; y++) ctx.set(x, y, z, Blocks.BOOKSHELF.defaultBlockState());
        }
        for (int x = 5; x <= w - 6; x += 5) BuildingKit.placeDeskWithChair(ctx, x, h + 1, 6, Direction.NORTH);
        ctx.set(cx, h + 1, d / 2, Blocks.ENCHANTING_TABLE.defaultBlockState());
        ctx.set(w - 4, h + 1, d / 2, top(Blocks.DARK_OAK_SLAB));
        ctx.set(w - 4, h + 2, d / 2, Blocks.BREWING_STAND.defaultBlockState());
        ctx.markers.workSpot = ctx.world(cx, 1, d / 2 + 1);
    }

    /** The auction hall: one tall room lit from above, with the stage at the back. */
    private static void auction(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 26);
        paved(ctx);
        hall(ctx, 1, 2, w - 2, d - 2, 0, 2, 6, 2, VERMILION, true, 0);
        portal(ctx, cx, 0, 2);
        for (int x = 4; x <= w - 5; x++) for (int z = d - 6; z <= d - 3; z++) ctx.set(x, 1, z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        ctx.set(cx, 2, d - 5, facing(Blocks.LECTERN, ctx, Direction.NORTH));
        ctx.set(cx - 3, 2, d - 4, Blocks.DECORATED_POT.defaultBlockState());
        ctx.set(cx + 3, 2, d - 4, Blocks.CHEST.defaultBlockState());
        for (int z = 5; z <= d - 8; z += 2) for (int x = 4; x <= w - 5; x++) if (Math.abs(x - cx) > 1) {
            ctx.set(x, 1, z, BuildingKit.stair(Blocks.MANGROVE_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
        }
        ctx.markers.workSpot = ctx.world(cx, 2, d - 4);
    }

    /** The covered market: open on all sides, stalls under silk awnings, a raised roof over the middle. */
    private static void market(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 24);
        paved(ctx);
        hall(ctx, 1, 2, w - 2, d - 2, 0, 2, 6, 2, JADE, true, 0);
        for (int x = 1; x <= w - 2; x++) for (int z = 2; z <= d - 2; z++) {
            if (x != 1 && x != w - 2 && z != 2 && z != d - 2) continue;
            for (int y = 1; y <= 4; y++) if (!ctx.plannedAt(x, y, z).is(Blocks.STRIPPED_MANGROVE_LOG) || z == 2 && Math.abs(x - cx) <= 1) ctx.set(x, y, z, AIR);
        }
        Block[] silk = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.GREEN_WOOL, Blocks.WHITE_WOOL};
        Block[] goods = {Blocks.BARREL, Blocks.MELON, Blocks.HAY_BLOCK, Blocks.DECORATED_POT, Blocks.PUMPKIN};
        int i = 0;
        for (int z = 5; z <= d - 5; z += 5) for (int x = 3; x <= w - 5; x += 5, i++) for (int k = 0; k < 3; k++) {
            if (Math.abs(x + k - cx) <= 1) continue;
            ctx.set(x + k, 1, z, k == 1 ? goods[i % goods.length].defaultBlockState() : top(Blocks.SPRUCE_SLAB));
            if (k != 1) for (int y = 2; y <= 3; y++) ctx.set(x + k, y, z, Blocks.SPRUCE_FENCE.defaultBlockState());
            ctx.set(x + k, 4, z, silk[i % silk.length].defaultBlockState());
        }
        ctx.markers.workSpot = ctx.world(cx, 1, d / 2);
    }

    /** The healers' house: a dispensary with two wards of beds over it. */
    private static void healers(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, h = 5;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 3 * h + 10);
        paved(ctx);
        hall(ctx, 0, 1, w - 1, d - 1, 0, 3, h, 0, SLATE, false, 2);
        portal(ctx, cx, 0, 1);
        for (int s = 1; s < 3; s++) for (int x = 2; x <= w - 3; x += 4) {
            BuildingKit.placeBed(ctx, x, s * h + 1, 3, Direction.NORTH, Blocks.WHITE_BED);
        }
        ctx.set(cx - 4, 1, 3, top(Blocks.DARK_OAK_SLAB));
        ctx.set(cx + 4, 1, 3, Blocks.BREWING_STAND.defaultBlockState());
        ctx.set(cx + 5, 1, 3, Blocks.CAULDRON.defaultBlockState());
        ctx.markers.workSpot = ctx.world(cx, 1, 5);
    }

    /** A town's temple: one tall hall with two roofs, an incense burner before it. */
    private static void temple(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 24);
        paved(ctx);
        hall(ctx, 1, 5, w - 2, d - 2, 0, 2, 6, 2, JADE, true, 0);
        portal(ctx, cx, 0, 5);
        lampPost(ctx, 1, 1, 1);
        lampPost(ctx, w - 2, 1, 1);
        ctx.set(cx - 4, 1, 1, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        ctx.set(cx - 4, 2, 1, Blocks.CAMPFIRE.defaultBlockState());
        altar(ctx, cx, 1, d - 7);
        mats(ctx, 4, w - 5, 8, d - 9, 1, cx);
        BuildingKit.placeBed(ctx, w - 3, 1, d - 4, Direction.SOUTH, Blocks.WHITE_BED);
        ctx.markers.workSpot = ctx.world(cx, 1, d - 9);
    }

    /** The great temple: a gate, a court with a bell pagoda, and a three-roofed hall behind it. */
    private static void greatTemple(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 44);
        paved(ctx);
        // Court wall and gate.
        for (int z = 2; z <= d - 1; z++) for (int x : new int[]{0, w - 1}) wall(ctx, x, z);
        for (int x = 0; x < w; x++) {
            wall(ctx, x, d - 1);
            if (Math.abs(x - cx) > 5) wall(ctx, x, 2);
        }
        for (int x = cx - 5; x <= cx + 5; x++) for (int z = 1; z <= 3; z += 2) {
            if (x == cx - 5 || x == cx + 5 || x == cx - 2 || x == cx + 2) for (int y = 1; y <= 5; y++) ctx.set(x, y, z, POST);
            ctx.set(x, 6, z, beam());
        }
        roof(ctx, cx - 7, -1, cx + 7, 5, 7, VERMILION, -1, false);
        for (int x = cx - 6; x <= cx + 6; x += 12) {
            for (int z = 1; z <= 3; z++) ctx.set(x, 6, z, beam());
            ctx.set(x, 5, 2, lamp(true));
        }
        // Court: the bell pagoda, incense and lamps along the way.
        int hz = d / 2 - 3;
        pagoda(ctx, 5, 11, 3, 0, 2, 6, SLATE, true);
        for (int y = 1; y <= 3; y++) ctx.set(5, y, 8, AIR);
        for (int z = 7; z < hz - 2; z += 4) for (int side = -1; side <= 1; side += 2) lampPost(ctx, cx + side * 3, 1, z);
        ctx.set(cx + 7, 1, 11, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        ctx.set(cx + 7, 2, 11, Blocks.CAMPFIRE.defaultBlockState());
        // The hall.
        hall(ctx, 3, hz, w - 4, d - 4, 0, 3, 7, 3, JADE, true, 0);
        portal(ctx, cx, 0, hz);
        for (int z = hz + 5; z <= d - 9; z += 5) for (int side = -1; side <= 1; side += 2) {
            for (int y = 1; y < 7; y++) ctx.set(cx + side * 6, y, z, y == 1 ? lime() : POST);
        }
        // The seated figure, three times a man's height, on a lotus of stone.
        int fz = d - 9;
        for (int u = -3; u <= 3; u++) for (int v = -2; v <= 2; v++) ctx.set(cx + u, 1, fz + v, Blocks.POLISHED_DIORITE.defaultBlockState());
        for (int u = -2; u <= 2; u++) for (int v = -1; v <= 1; v++) ctx.set(cx + u, 2, fz + v, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        for (int y = 3; y <= 6; y++) for (int u = -1; u <= 1; u++) ctx.set(cx + u, y, fz, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        for (int side = -1; side <= 1; side += 2) {
            ctx.set(cx + side * 2, 3, fz, Blocks.SMOOTH_QUARTZ.defaultBlockState());
            ctx.set(cx + side * 2, 4, fz, BuildingKit.stair(Blocks.SMOOTH_QUARTZ_STAIRS, ctx.worldDir(side < 0 ? Direction.EAST : Direction.WEST), Half.BOTTOM));
        }
        ctx.set(cx, 7, fz, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        ctx.set(cx, 8, fz, Blocks.QUARTZ_SLAB.defaultBlockState());
        for (int u = -2; u <= 2; u++) for (int y = 6; y <= 10; y++) { // the halo behind its head
            int q = u * u + (y - 8) * (y - 8);
            if (q >= 3 && q <= 5) ctx.set(cx + u, y, fz + 1, Blocks.GOLD_BLOCK.defaultBlockState());
        }
        altar(ctx, cx, 1, fz - 5);
        for (int dx = -1; dx <= 1; dx++) for (int y = 1; y <= 3; y++) if (y > 1 || dx != 0) ctx.set(cx + dx, y, fz - 3, AIR);
        ctx.set(cx, 1, fz - 3, AIR);
        mats(ctx, cx - 5, cx + 5, hz + 4, fz - 7, 1, cx);
        BuildingKit.placeBed(ctx, w - 6, 1, d - 7, Direction.SOUTH, Blocks.WHITE_BED);
        ctx.markers.workSpot = ctx.world(cx, 1, fz - 7);
    }

    // ------------------------------------------------------------------ the airport (Airport.java lays the field)

    /** Terminal: a long two-roofed hall whose upper floor is level with the plane's cabin, a pagoda over the door. */
    static void terminal(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int h, int stairX, int doorX) {
        hall(ctx, x0, z0, x1, z1, 0, 2, h, 0, JADE, false, stairX);
        pagoda(ctx, doorX, z0 + 4, 4, 2 * h + 2, 2, 6, VERMILION, true);
        portal(ctx, doorX, 0, z0);
    }

    /** The field's watch tower: a slim pagoda. */
    static void watchPagoda(BuildingKit.BuildCtx ctx, int cx, int cz) {
        pagoda(ctx, cx, cz, 5, 0, 4, 7, VERMILION, true);
        for (int y = 1; y <= 3; y++) ctx.set(cx, y, cz - 5, AIR);
    }

    /**
     * The airship dock (§36f): a three-storey hall whose top floor opens onto a pier on red posts, and the ship itself
     * moored at its end over a paved yard. {@link com.projectzero.transport.AirshipDock} says where the ship lies.
     */
    static void airshipDock(BuildingKit.BuildCtx ctx) {
        int w = com.projectzero.transport.AirshipDock.WIDTH, d = com.projectzero.transport.AirshipDock.DEPTH;
        int deck = com.projectzero.transport.AirshipDock.Kind.SKY.deck, cx = com.projectzero.transport.AirshipDock.SHIP_X;
        int end = com.projectzero.transport.AirshipDock.PIER_END, back = 13;
        Airport.grade(ctx, w, d);
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            boolean yard = x > 3 && x < w - 4 && z < d - 3, line = x == 4 || x == w - 5 || z == d - 4;
            ctx.set(x, 0, z, !yard ? Blocks.GRASS_BLOCK.defaultBlockState() : line ? STONE : (x + z) % 9 == 0 ? STONE : lime());
        }
        hall(ctx, cx - 12, 2, cx + 12, back, 0, 3, 5, 0, JADE, false, cx - 9);
        portal(ctx, cx, 0, 2);
        // the pier: planks between red rails, on posts, straight out of the top floor
        for (int z = back - 1; z < end; z++) for (int x = cx - 3; x <= cx + 3; x++) {
            boolean side = Math.abs(x - cx) == 3, in = z <= back;
            if (in && side) continue;
            ctx.set(x, deck, z, side ? beam() : PLANK);
            if (z == back) {
                for (int y = 1; y <= 4; y++) ctx.set(x, deck + y, z, y == 4 ? beam() : Math.abs(x - cx) == 2 ? POST : AIR);
                continue;
            }
            if (in) continue;
            for (int y = 1; y <= 4; y++) ctx.set(x, deck + y, z, AIR);
            if (side || z == end - 1 && Math.abs(x - cx) == 2) ctx.set(x, deck + 1, z, Blocks.MANGROVE_FENCE.defaultBlockState());
            if (side && (z - back) % 5 == 4) {
                for (int y = 1; y < deck; y++) ctx.set(x, y, z, POST);
                ctx.set(x, deck + 2, z, lamp(false));
            }
        }
        com.projectzero.transport.TrainConsist ship = com.projectzero.transport.TrainConsist.get(
                com.projectzero.transport.AirshipDock.Kind.SKY.homeShip(ctx.lot.centerX(), ctx.lot.centerZ()));
        if (ship == null) return;
        net.minecraft.world.level.block.Rotation turn = com.projectzero.transport.TrainConsist.rotationFor(ctx.worldDir(Direction.WEST));
        com.projectzero.transport.AirshipDock.blocks(ship, (c, s) -> ctx.set(c[0], c[1], c[2], s.rotate(turn)));
        BuildingKit.blendLotEdges(ctx, (x, z) -> 0, com.projectzero.worldgen.civ.SettlementPlan.BuildingLot.STATION_BANK);
    }

    /**
     * A cable car station (§36f), the same in the town and on the peak: a tall hall on a stone base, open at the back, with
     * a platform between the bays of the two cars. {@link com.projectzero.transport.CableLine} has the measures; the cars
     * come with the line. On the peak a terrace to look out from lies before the doors.
     */
    static void cableStation(BuildingKit.BuildCtx ctx) {
        int w = com.projectzero.transport.CableLine.WIDTH, d = com.projectzero.transport.CableLine.DEPTH, cx = w / 2;
        int deck = com.projectzero.transport.CableLine.DECK, front = 5, back = d - 2, top = 15;
        boolean peak = ctx.lot.district().equals("summit");
        Airport.grade(ctx, w, d);
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            int off = Math.abs(x - cx);
            boolean edge = x == 0 || x == w - 1, bay = off >= 3 && off <= 7 && z >= front + 7;
            ctx.set(x, 0, z, edge || z == 0 || z == d - 1 ? STONE : lime());
            if (z < front || z > back) continue;
            for (int y = 1; y <= deck; y++) {
                boolean rim = bay ? false : off == 2 || off == 8 || z == front + 6 || z == back;
                ctx.set(x, y, z, bay ? AIR : y < deck ? STONE : edge || rim ? beam() : PLANK);
            }
            for (int y = deck + 1; y < top; y++) ctx.set(x, y, z, AIR);
            if (edge || z == front) {
                boolean post = (edge ? (z - front) % 4 == 0 || z == back : off % 4 == 2) || edge && z == front;
                for (int y = deck + 1; y < top; y++) {
                    ctx.set(x, y, z, y == top - 1 || y == deck + 6 ? beam() : post ? POST : y == deck + 1 ? PLASTER : lattice());
                }
            }
            if (!bay && !edge && z > front + 5 && (off == 2 || off == 8) && Math.abs(z - com.projectzero.transport.CableLine.BAY) > 1
                    || z == back && off < 2) {
                ctx.set(x, deck + 1, z, Blocks.MANGROVE_FENCE.defaultBlockState());         // open only where the car's doors are
            }
            if (z == front + 6 && off >= 3 && off <= 7) ctx.set(x, deck + 1, z, Blocks.MANGROVE_FENCE.defaultBlockState());
        }
        for (int x : new int[]{0, cx, w - 1}) for (int y = x == cx ? deck + 1 : 1; y < top; y++) ctx.set(x, y, back, POST);
        for (int x = 0; x < w; x++) ctx.set(x, top - 1, back, beam());
        for (int k = 1; k <= deck; k++) for (int x = cx - 3; x <= cx + 3; x++) {           // the flight up to the doors
            for (int y = 1; y < k; y++) ctx.set(x, y, k, STONE);
            ctx.set(x, k, k, Math.abs(x - cx) == 3 ? lime() : BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
        }
        for (int x = cx - 2; x <= cx + 2; x++) for (int y = 1; y <= 4; y++) {
            ctx.set(x, deck + y, front, Math.abs(x - cx) == 2 ? POST : y == 4 ? beam() : AIR);
        }
        for (int side = -1; side <= 1; side += 2) {
            int lane = cx + side * com.projectzero.transport.CableLine.LANE;
            for (int y = 11; y <= 13; y++) ctx.set(lane, y, front + 5, y == 12 ? Blocks.IRON_BLOCK.defaultBlockState() : POST); // the wheel
            for (int x = lane - 2; x <= lane + 2; x++) if (x != lane) ctx.set(x, 12, front + 5, Blocks.IRON_BARS.defaultBlockState());
            for (int y = 1; y <= deck; y++) {                                               // a way out of the bay
                ctx.set(lane, y, front + 7, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, ctx.worldDir(Direction.SOUTH)));
            }
            ctx.set(cx + side * 7, deck + 1, front + 2, BuildingKit.stair(Blocks.MANGROVE_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
            ctx.set(cx + side * 6, deck + 1, front + 2, BuildingKit.stair(Blocks.MANGROVE_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
            ctx.set(cx + side * 4, deck + 4, front - 1, lamp(true));
            ctx.set(cx + side * 4, deck + 5, front - 1, top(Blocks.MANGROVE_SLAB));
        }
        for (int z = front + 3; z < back; z += 5) for (int x : new int[]{cx - 8, cx, cx + 8}) BuildingKit.hangLantern(ctx, x, top - 2, z);
        eaves(ctx, 0, front, w - 1, back, top);
        roof(ctx, -OVER, front - OVER, w - 1 + OVER, back + OVER, top, JADE, -1, false);
        if (!peak) {
            BuildingKit.blendLotEdges(ctx, (x, z) -> 0, com.projectzero.worldgen.civ.SettlementPlan.BuildingLot.STATION_BANK);
            return;
        }
        for (int x = 0; x < w; x++) for (int z = -9; z < 0; z++) {                          // the lookout
            boolean rim = x == 0 || x == w - 1 || z == -9;
            for (int y = 1; y <= 20; y++) ctx.set(x, y, z, AIR);
            ctx.set(x, 0, z, rim ? STONE : (x + z) % 5 == 0 ? STONE : lime());
            if (!rim) continue;
            boolean pillar = (x % 5 == 0 || x == w - 1) && (z == -9 || (z + 9) % 4 == 0);
            ctx.set(x, 1, z, pillar ? lime() : ModStreetscape.STONE_BALUSTRADE.get().defaultBlockState());
            if (pillar) ctx.set(x, 2, z, lamp(false));
        }
        for (int side = -1; side <= 1; side += 2) for (int k = 5; k <= 6; k++) {
            ctx.set(cx + side * k, 1, -7, BuildingKit.stair(Blocks.MANGROVE_STAIRS, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
        }
    }

    /** Hangar: open to the field, red posts under one long roof. */
    static void hangar(BuildingKit.BuildCtx ctx, int x0, int x1, int z0, int z1) {
        int eaves = 9;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean side = x == x0 || x == x1, wall = side || z == z0;
            boolean post = side && (z - z0) % 4 == 0 || z == z0 && (x - x0) % 4 == 0 || side && z == z1;
            ctx.set(x, 0, z, STONE);
            for (int y = 1; y <= eaves; y++) {
                ctx.set(x, y, z, y == eaves && (wall || (z - z0) % 4 == 0) ? beam() : !wall ? AIR : post ? POST : y <= 2 ? PLASTER : lattice());
            }
        }
        for (int z = z0 + 4; z < z1; z += 8) for (int x = x0 + 4; x < x1; x += 6) ctx.set(x, eaves - 1, z, lamp(true));
        roof(ctx, x0 - OVER, z0 - OVER, x1 + OVER, z1 + OVER, eaves + 1, SLATE, -1, false);
        ctx.set(x0 + 2, 1, z0 + 1, Blocks.ANVIL.defaultBlockState());
        ctx.set(x0 + 3, 1, z0 + 1, Blocks.SMITHING_TABLE.defaultBlockState());
        for (int x = x1 - 4; x < x1; x++) ctx.set(x, 1, z0 + 1, Blocks.BARREL.defaultBlockState());
    }

    private static void wall(BuildingKit.BuildCtx ctx, int x, int z) {
        for (int y = 1; y <= 3; y++) ctx.set(x, y, z, y == 1 ? STONE : PLASTER);
        ctx.set(x, 4, z, SLATE.slab().get().defaultBlockState());
    }

    /** The bell tower on a market town's square. */
    private static void bellTower(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, cz = d / 2, base = 7;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 40);
        paved(ctx);
        for (int y = 1; y <= base; y++) for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            int m = Math.max(Math.abs(u), Math.abs(v));
            boolean arch = Math.abs(u) <= 1 && y <= 4 || Math.abs(v) <= 1 && y <= 4;
            ctx.set(cx + u, y, cz + v, y == base ? lime() : arch || m < 3 && y <= 4 ? AIR : m == 4 && (y == 1 || Math.abs(u) == Math.abs(v)) ? lime() : STONE);
        }
        pagoda(ctx, cx, cz, 4, base, 3, 6, VERMILION, true);
        for (int y = 1; y <= base; y++) { // the ladder carries on down through the stone base
            ctx.set(cx, y, cz + 1, POST);
            ctx.set(cx, y, cz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, ctx.worldDir(Direction.NORTH)));
        }
        ctx.markers.workSpot = ctx.world(cx + 2, 1, cz - 2);
    }

    /** A town gate: a stone base with the road through it and a roofed watch room on top. */
    private static void gate(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2, base = 7;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 22);
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            boolean road = Math.abs(x - cx) <= 2;
            ctx.set(x, 0, z, road ? ctx.pal.plazaStone(ctx.rng) : STONE);
            for (int y = 1; y <= base; y++) {
                boolean open = road && (y <= 4 || y == 5 && Math.abs(x - cx) < 2);
                boolean face = x == 0 || x == w - 1 || z == 0 || z == d - 1;
                ctx.set(x, y, z, open ? AIR : y == base || y == 1 || face && Math.abs(x - cx) == 3 ? lime() : STONE);
            }
        }
        int x0 = 1, x1 = w - 2, z0 = 1, z1 = d - 2;
        hall(ctx, x0, z0, x1, z1, base, 1, 5, 0, ctx.pal.roofStairsA() == JADE.stairs().get() ? VERMILION : SLATE, true, 0);
        for (int z : new int[]{z0, z1}) for (int y = 1; y <= 2; y++) ctx.set(cx, base + y, z, AIR);
        for (int z : new int[]{0, d - 1}) ctx.set(cx, 5, z, lamp(true));
        // Way up: a ladder in a groove on the west side, to a door in the watch room.
        for (int y = 1; y <= base; y++) ctx.set(0, y, d / 2, facing(Blocks.LADDER, ctx, Direction.WEST));
        for (int y = 1; y <= 2; y++) ctx.set(1, base + y, d / 2, AIR);
        ctx.markers.workSpot = ctx.world(cx, 1, d / 2);
    }
}
