package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModStreetscape;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import static com.projectzero.worldgen.civ.building.ModernBuildings.*;

/**
 * Civic buildings of the first continent's kingdom (DESIGN-DOCUMENT §36c): grey stone, slate roofs, round towers and
 * the crown's blue and gold. Each stands on the same lot, with the same door and the same services, as the modern
 * building of its type on the second continent. Lot space as in {@link ModernBuildings}.
 */
final class KingdomBuildings {
    private KingdomBuildings() {}

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState TRIM = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState SLATE = Blocks.DEEPSLATE_TILES.defaultBlockState();

    private static BlockState top(Block slab) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    private static Facade facade(Block wall, int bay) {
        return new Facade(wall.defaultBlockState(), TRIM, TRIM, Blocks.GLASS_PANE, bay, false);
    }

    // ------------------------------------------------------------------ parts

    /** The crown's banner on a wall; {@code z} is the block in front of the wall. */
    private static void banner(BuildingKit.BuildCtx ctx, int x, int y, int z, Direction localOut) {
        ctx.set(x, y, z, Blocks.BLUE_WALL_BANNER.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(localOut)));
    }

    /**
     * Round tower with slit windows, a floor every {@code h} blocks, a corbelled top and a steep slate cone. A ladder
     * runs all the way up, and {@code door} is the side that opens into the house on every floor.
     */
    private static void roundTower(BuildingKit.BuildCtx ctx, int cx, int cz, int r, int height, int h, Direction door) {
        double rr = (r + 0.4) * (r + 0.4), inner = (r - 0.6) * (r - 0.6);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            int d2 = dx * dx + dz * dz;
            if (d2 > rr) continue;
            boolean wall = d2 > inner;
            for (int y = 0; y <= height; y++) {
                boolean floor = y % h == 0;
                BlockState s = floor ? (wall ? TRIM : Blocks.SPRUCE_PLANKS.defaultBlockState()) : wall ? STONE : AIR;
                if (wall && !floor && (dx == 0 || dz == 0) && y % h >= 2 && y % h <= 3) {
                    s = pane(ctx, Blocks.GLASS_PANE, dx == 0 ? Direction.Axis.X : Direction.Axis.Z);
                }
                ctx.set(cx + dx, y, cz + dz, s);
            }
        }
        // Steep cone with a one-block eave, two courses to a step.
        int y = height;
        for (int k = r + 1; k >= 0; k--) {
            double kk = (k + 0.4) * (k + 0.4), hole = (k - 0.8) * (k - 0.8);
            for (int step = 0; step < 2; step++, y++) {
                for (int dx = -k; dx <= k; dx++) for (int dz = -k; dz <= k; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 <= kk && (k == 0 || d2 > hole)) {
                        if (y == height && d2 <= rr) continue; // the tower's own top course
                        ctx.set(cx + dx, y, cz + dz, SLATE);
                    }
                }
            }
        }
        ctx.set(cx, y, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        ctx.set(cx, y + 1, cz, Blocks.LIGHTNING_ROD.defaultBlockState());
        // Ladder on the wall away from the door, through every floor.
        int lx = cx - door.getStepX() * (r - 1), lz = cz - door.getStepZ() * (r - 1);
        for (int ly = 1; ly <= height; ly++) {
            ctx.set(lx - door.getStepX(), ly, lz - door.getStepZ(), STONE); // no window behind the ladder
            ctx.set(lx, ly, lz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, ctx.worldDir(door)));
        }
    }

    /** Opening two blocks high from a tower into the house next to it, on each floor. */
    private static void towerDoor(BuildingKit.BuildCtx ctx, int cx, int cz, int r, int storeys, int h, Direction door) {
        for (int s = 0; s < storeys; s++) for (int k = r - 1; k <= r + 1; k++) for (int y = 1; y <= 2; y++) {
            ctx.set(cx + door.getStepX() * k, s * h + y, cz + door.getStepZ() * k, AIR);
        }
    }

    /**
     * The front tower over the main door: square, taller than the house, with a clock or the crown's shield on its
     * face and a steep slate cap.
     */
    private static void frontTower(BuildingKit.BuildCtx ctx, int cx, int z0, int half, int from, int to, boolean clock) {
        int z1 = z0 + 2 * half;
        for (int y = from; y <= to; y++) for (int x = cx - half; x <= cx + half; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == cx - half || x == cx + half || z == z0 || z == z1;
            boolean corner = (x == cx - half || x == cx + half) && (z == z0 || z == z1);
            BlockState s = !edge ? (y == from || y == to ? Blocks.SPRUCE_PLANKS.defaultBlockState() : AIR)
                    : corner || y == from || y == to ? TRIM : STONE;
            ctx.set(x, y, z, s);
        }
        int cy = to - 3;
        for (int v = -2; v <= 2; v++) for (int u = -2; u <= 2; u++) {
            if (Math.abs(u) == 2 && Math.abs(v) == 2) continue;
            boolean rim = Math.abs(u) == 2 || Math.abs(v) == 2;
            BlockState s = rim ? Blocks.POLISHED_BLACKSTONE.defaultBlockState()
                    : clock ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.BLUE_TERRACOTTA.defaultBlockState();
            if (clock && ((u == 0 && v >= 0 && v < 2) || (v == 0 && u == 1))) s = Blocks.BLACK_CONCRETE.defaultBlockState();
            if (!clock && !rim && (u == 0 || v == 0)) s = Blocks.GOLD_BLOCK.defaultBlockState();
            ctx.set(cx + u, cy + v, z0, s);
        }
        // Steep cap: a slate pyramid, two courses to a step.
        int y = to;
        for (int k = half + 1; k >= 0; k--) for (int step = 0; step < 2; step++, y++) {
            for (int x = cx - k; x <= cx + k; x++) for (int z = z0 + half - k; z <= z0 + half + k; z++) {
                boolean edge = Math.abs(x - cx) == k || Math.abs(z - z0 - half) == k;
                if (edge && !(y == to && k == half)) ctx.set(x, y, z, SLATE);
            }
        }
        ctx.set(cx, y, z0 + half, Blocks.GOLD_BLOCK.defaultBlockState());
        ctx.set(cx, y + 1, z0 + half, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    /** Double oak door at the lot's door spot in a gilded stone arch, a step, and a lantern each side. */
    private static void portal(BuildingKit.BuildCtx ctx, int cx, int z) {
        for (int x = cx - 2; x <= cx + 2; x++) for (int y = 1; y <= 4; y++) {
            ctx.set(x, y, z, Math.abs(x - cx) == 2 || y == 4 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                    : y == 3 ? pane(ctx, Blocks.YELLOW_STAINED_GLASS_PANE, Direction.Axis.X) : STONE);
        }
        BuildingKit.placeDoor(ctx, cx, 0, z, Direction.SOUTH);
        ctx.set(cx, 4, z, Blocks.GOLD_BLOCK.defaultBlockState());
        for (int side = -1; side <= 1; side += 2) {
            ctx.set(cx + side * 2, 3, z - 1, top(Blocks.STONE_BRICK_SLAB));
            BuildingKit.hangLantern(ctx, cx + side * 2, 2, z - 1);
        }
    }

    /** Lanterns hung under the ceiling plate at {@code yPlate}. */
    private static void lanterns(BuildingKit.BuildCtx ctx, int x0, int x1, int z, int yPlate) {
        for (int x = x0; x <= x1; x += 5) BuildingKit.hangLantern(ctx, x, yPlate - 1, z);
    }

    /** Floors of a stone house from {@code z0} back, with stairs along the back wall, under a slate hip roof. */
    private static int house(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int storeys, int h, Facade f, int stairX) {
        for (int s = 0; s < storeys; s++) {
            storey(ctx, x0, z0, x1, z1, s * h, h, f, s == 0 ? TRIM : Blocks.SPRUCE_PLANKS.defaultBlockState(), false);
            if (s > 0) stairFlight(ctx, stairX, z1 - 1, (s - 1) * h, h, Blocks.STONE_BRICK_STAIRS);
        }
        int roof = storeys * h;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            ctx.set(x, roof, z, x == x0 || x == x1 || z == z0 || z == z1 ? TRIM : Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        tiledHipRoof(ctx, x0, z0, x1, z1, roof, ModStreetscape.SLATE_ROOF);
        for (int s = 0; s < storeys; s++) lanterns(ctx, x0 + 4, x1 - 4, (z0 + z1) / 2, s * h + h);
        return roof;
    }

    /** Rows of dark oak benches facing the back, with an aisle down the middle. */
    private static void benches(BuildingKit.BuildCtx ctx, int x0, int x1, int z0, int z1, int cx) {
        for (int z = z0; z <= z1; z += 2) for (int x = x0; x <= x1; x++) {
            if (Math.abs(x - cx) > 1) {
                ctx.set(x, 1, z, BuildingKit.stair(Blocks.DARK_OAK_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
            }
        }
    }

    // ------------------------------------------------------------------ royal palace (KEEP)

    /**
     * The royal palace: three stone storeys between four round towers, the king's tower over the gate, a throne hall
     * with a double row of columns, state rooms above and the royal bedrooms on the top floor.
     */
    static void royalPalace(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int r = 4, h = 6, storeys = 3, cx = w / 2;
        int x0 = r, x1 = w - 1 - r, z0 = 1, z1 = d - 1 - r;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, ctx.lot.type().heightAbove());
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) ctx.set(x, 0, z, STONE);
        int roof = house(ctx, x0, z0, x1, z1, storeys, h, facade(Blocks.STONE_BRICKS, 4), x0 + 8);

        int[][] towers = {{r, z0 + r}, {w - 1 - r, z0 + r}, {r, z1}, {w - 1 - r, z1}};
        for (int[] t : towers) {
            Direction in = t[0] < cx ? Direction.EAST : Direction.WEST;
            roundTower(ctx, t[0], t[1], r, roof + 6, h, in);
            towerDoor(ctx, t[0], t[1], r, storeys, h, in);
        }
        frontTower(ctx, cx, z0, 4, roof, roof + 11, false);
        portal(ctx, cx, z0);

        // Throne hall: a blue runner between two rows of columns to the dais; the gallery floor stays closed above.
        for (int z = z0 + 1; z <= z1 - 5; z++) for (int x = cx - 1; x <= cx + 1; x++) {
            ctx.set(x, 1, z, (x == cx ? Blocks.BLUE_CARPET : Blocks.YELLOW_CARPET).defaultBlockState());
        }
        for (int z = z0 + 4; z <= z1 - 7; z += 4) for (int side = -1; side <= 1; side += 2) {
            for (int y = 1; y < h; y++) ctx.set(cx + side * 4, y, z, y == 1 || y == h - 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : TRIM);
            ctx.set(cx + side * 4, 3, z - 1, Blocks.BLUE_WALL_BANNER.defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(Direction.NORTH)));
        }
        for (int x = cx - 3; x <= cx + 3; x++) for (int z = z1 - 4; z <= z1 - 2; z++) {
            ctx.set(x, 1, z, z == z1 - 4 ? BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(Direction.SOUTH), Half.BOTTOM) : TRIM);
        }
        BuildingKit.placeArmchair(ctx, cx, 2, z1 - 2, Direction.NORTH);
        ctx.set(cx - 2, 2, z1 - 2, Blocks.GOLD_BLOCK.defaultBlockState());
        ctx.set(cx + 2, 2, z1 - 2, Blocks.GOLD_BLOCK.defaultBlockState());
        BuildingKit.placeWaypointStone(ctx, cx + 7, 1, z0 + 2);

        // State rooms: long tables. Top floor: the royal beds, three to a side, heads to the wall.
        for (int x = cx - 8; x <= cx + 8; x += 4) BuildingKit.placeTable(ctx, x, h + 1, z0 + 8);
        for (int i = 0; i < 6; i++) {
            int bx = cx + (i < 3 ? -4 - i * 3 : 4 + (i - 3) * 3);
            BuildingKit.placeBed(ctx, bx, 2 * h + 1, z0 + 11, Direction.SOUTH, i % 2 == 0 ? Blocks.BLUE_BED : Blocks.WHITE_BED);
        }
        for (int x = cx - 9; x <= cx + 9; x += 6) if (Math.abs(x - cx) > 2) banner(ctx, x, h + 4, z0 - 1, Direction.NORTH);
        ctx.markers.workSpot = ctx.world(cx, 1, z1 - 6);
    }

    // ------------------------------------------------------------------ ducal palace (CITY_HALL)

    /** The duke's palace: two storeys with a round tower at each front corner, a clock tower over the door and a court room. */
    static void ducalPalace(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int r = 3, h = 6, storeys = 2, cx = w / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, storeys * h + 24);
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) ctx.set(x, 0, z, STONE);
        int x0 = r, x1 = w - 1 - r, z0 = 1, z1 = d - 1;
        int roof = house(ctx, x0, z0, x1, z1, storeys, h, facade(Blocks.STONE_BRICKS, 3), x0 + 1);
        for (int tx : new int[]{r, w - 1 - r}) {
            Direction in = tx < cx ? Direction.EAST : Direction.WEST;
            roundTower(ctx, tx, z0 + r, r, roof + 3, h, in);
            towerDoor(ctx, tx, z0 + r, r, storeys, h, in);
        }
        frontTower(ctx, cx, z0, 3, roof, roof + 9, true);
        portal(ctx, cx, z0);
        // Court room: benches facing the duke's bench at the back.
        for (int x = cx - 4; x <= cx + 4; x++) for (int z = z1 - 4; z <= z1 - 3; z++) ctx.set(x, 1, z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        ctx.set(cx, 2, z1 - 4, Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(Direction.NORTH)));
        benches(ctx, cx - 7, cx + 7, z0 + 8, z1 - 7, cx);
        for (int x = cx - 6; x <= cx + 6; x += 4) BuildingKit.placeDeskWithChair(ctx, x, h + 1, z1 - 6, Direction.NORTH);
        for (int side = -1; side <= 1; side += 2) banner(ctx, cx + side * 5, 9, z0 - 1, Direction.NORTH);
        ctx.markers.workSpot = ctx.world(cx, 2, z1 - 3);
    }

    // ------------------------------------------------------------------ Association hall (GRAND_HQ)

    /**
     * The Hunter's Association in the royal capital: a fortress of a guild hall. A square stone block round one great
     * tower that carries the Association's blue light, four corner turrets, and the officers' hall on the ground floor.
     */
    static void associationHall(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int r = 3, h = 7, storeys = 3, cx = w / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, storeys * h + 46);
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) ctx.set(x, 0, z, STONE);
        int x0 = r, x1 = w - 1 - r, z0 = 1, z1 = d - 1 - r;
        int roof = house(ctx, x0, z0, x1, z1, storeys, h, facade(Blocks.STONE_BRICKS, 4), x0 + 7);
        for (int tx : new int[]{r, w - 1 - r}) for (int tz : new int[]{z0 + r, z1}) {
            Direction in = tx < cx ? Direction.EAST : Direction.WEST;
            roundTower(ctx, tx, tz, r, roof + 4, h, in);
            towerDoor(ctx, tx, tz, r, storeys, h, in);
        }
        // The great tower stands on the middle of the house, clear of the front.
        int cz = (z0 + z1) / 2, half = 4, tall = roof + 26;
        frontTower(ctx, cx, cz - half, half, roof, tall, true);
        for (int y = roof + 12; y <= roof + 16; y++) for (int u = -2; u <= 2; u += 2) {
            for (int side = -1; side <= 1; side += 2) {
                ctx.set(cx + u, y, cz + side * half, pane(ctx, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Direction.Axis.X));
                ctx.set(cx + side * half, y, cz + u, pane(ctx, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Direction.Axis.Z));
            }
        }
        ctx.set(cx, roof + 13, cz, Blocks.SEA_LANTERN.defaultBlockState());
        ctx.set(cx, roof + 12, cz, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        ctx.set(cx, roof + 15, cz, Blocks.SEA_LANTERN.defaultBlockState());
        ctx.set(cx, roof + 14, cz, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        portal(ctx, cx, z0);
        // Officers' hall: the Association emblem in the floor and a long counter in front of the back wall.
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {
            int d2 = u * u + v * v;
            if (d2 <= 9 && d2 >= 6) ctx.set(cx + u, 0, cz + v, Blocks.GOLD_BLOCK.defaultBlockState());
            else if (d2 <= 1) ctx.set(cx + u, 0, cz + v, Blocks.LAPIS_BLOCK.defaultBlockState());
        }
        for (int x = cx - 5; x <= cx + 5; x++) ctx.set(x, 1, z1 - 4, top(Blocks.DARK_OAK_SLAB));
        BuildingKit.placeWaypointStone(ctx, cx - 5, 1, z0 + 2);
        BuildingKit.placeWaypointStone(ctx, cx + 5, 1, z0 + 2);
        for (int s = 1; s < storeys; s++) for (int x = cx - 6; x <= cx + 6; x += 4) {
            BuildingKit.placeDeskWithChair(ctx, x, s * h + 1, z0 + 4, Direction.NORTH);
        }
        for (int side = -1; side <= 1; side += 2) for (int k = 4; k <= 6; k += 2) banner(ctx, cx + side * k, 11, z0 - 1, Direction.NORTH);
        ctx.markers.workSpot = ctx.world(cx, 1, z1 - 3);
    }

    // ------------------------------------------------------------------ royal academy (RESEARCH_INSTITUTE)

    /** The royal academy: two brick storeys of libraries and laboratories under a copper observatory dome. */
    static void royalAcademy(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int h = 6, storeys = 2, cx = w / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, storeys * h + 20);
        Facade f = facade(Blocks.BRICKS, 4);
        for (int s = 0; s < storeys; s++) {
            storey(ctx, 0, 1, w - 1, d - 1, s * h, h, f, s == 0 ? TRIM : Blocks.SPRUCE_PLANKS.defaultBlockState(), false);
            lanterns(ctx, 4, w - 5, d / 2, s * h + h);
        }
        stairFlight(ctx, 1, d - 2, 0, h, Blocks.STONE_BRICK_STAIRS);
        int roof = storeys * h;
        flatRoof(ctx, 0, 1, w - 1, d - 1, roof, f);
        BuildingKit.buildDome(ctx, cx, (d + 1) / 2, roof + 1, Math.min(6, (d - 1) / 2 - 2), true);
        for (int x : new int[]{0, w - 1}) for (int z : new int[]{1, d - 1}) {
            for (int y = roof + 1; y <= roof + 3; y++) ctx.set(x, y, z, TRIM);
            ctx.set(x, roof + 4, z, Blocks.LANTERN.defaultBlockState());
        }
        portal(ctx, cx, 1);
        // Library shelves in rows on the ground floor, benches with stills and an enchanting table above.
        for (int x = 3; x <= w - 4; x += 3) {
            if (Math.abs(x - cx) <= 1) continue;
            for (int z = 5; z <= d - 6; z++) for (int y = 1; y <= 3; y++) ctx.set(x, y, z, Blocks.BOOKSHELF.defaultBlockState());
        }
        for (int z = 4; z <= d - 5; z += 3) {
            ctx.set(2, h + 1, z, top(Blocks.DARK_OAK_SLAB));
            ctx.set(2, h + 2, z, Blocks.BREWING_STAND.defaultBlockState());
            ctx.set(w - 3, h + 1, z, Blocks.LECTERN.defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(Direction.WEST)));
        }
        ctx.set(cx, h + 1, d / 2, Blocks.ENCHANTING_TABLE.defaultBlockState());
        ctx.markers.workSpot = ctx.world(cx, 1, d / 2 + 1);
    }

    // ------------------------------------------------------------------ merchants' exchange (AUCTION_HOUSE)

    /** The merchants' exchange: one tall stone sale hall under a slate roof, with the auctioneer's stage at the back. */
    static void merchantsExchange(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int h = 9, cx = w / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, h + 16);
        house(ctx, 0, 1, w - 1, d - 1, 1, h, facade(Blocks.STONE_BRICKS, 4), 1);
        portal(ctx, cx, 1);
        for (int x = 3; x <= w - 4; x++) for (int z = d - 5; z <= d - 2; z++) ctx.set(x, 1, z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        ctx.set(cx, 2, d - 4, Blocks.LECTERN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(Direction.NORTH)));
        ctx.set(cx - 3, 2, d - 3, Blocks.DECORATED_POT.defaultBlockState());
        ctx.set(cx + 3, 2, d - 3, Blocks.CHEST.defaultBlockState());
        benches(ctx, 3, w - 4, 5, d - 8, cx);
        for (int side = -1; side <= 1; side += 2) banner(ctx, cx + side * 4, 6, 0, Direction.NORTH);
        ctx.markers.workSpot = ctx.world(cx, 2, d - 3);
    }

    // ------------------------------------------------------------------ covered market (DEPARTMENT_STORE)

    /** Covered market: an open timber hall on stone footings, a slate roof and rows of stalls inside. */
    static void coveredMarket(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int h = 6;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, h + 14);
        BlockState beam = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        for (int x = 0; x < w; x++) for (int z = 1; z < d; z++) {
            boolean alongX = z == 1 || z == d - 1, edge = alongX || x == 0 || x == w - 1;
            ctx.set(x, 0, z, edge ? STONE : TRIM);
            int p = alongX ? x : z - 1, last = alongX ? w - 1 : d - 2;
            boolean post = edge && (p % 4 == 0 || p == last) && !(z == 1 && x == w / 2);
            for (int y = 1; y < h; y++) ctx.set(x, y, z, post ? (y == 1 ? STONE : Blocks.DARK_OAK_LOG.defaultBlockState()) : AIR);
            ctx.set(x, h, z, edge ? BuildingKit.logAxis(beam, ctx.worldAxis(alongX ? Direction.Axis.X : Direction.Axis.Z))
                    : Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        tiledHipRoof(ctx, 0, 1, w - 1, d - 1, h, ModStreetscape.SLATE_ROOF);
        Block[] wool = {Blocks.BLUE_WOOL, Blocks.WHITE_WOOL, Blocks.YELLOW_WOOL};
        Block[] goods = {Blocks.BARREL, Blocks.HAY_BLOCK, Blocks.MELON, Blocks.PUMPKIN, Blocks.COMPOSTER};
        int i = 0;
        for (int z = 4; z <= d - 4; z += 5) for (int x = 3; x <= w - 5; x += 5, i++) {
            for (int k = 0; k < 3; k++) {
                if (x + k == w / 2) continue; // the aisle from the front stays open
                ctx.set(x + k, 1, z, k == 1 ? goods[i % goods.length].defaultBlockState() : top(Blocks.SPRUCE_SLAB));
                ctx.set(x + k, 4, z, wool[i % wool.length].defaultBlockState());
            }
        }
        lanterns(ctx, 3, w - 4, d / 2, h);
        ctx.markers.workSpot = ctx.world(w / 2, 1, d / 2);
    }

    // ------------------------------------------------------------------ infirmary (CLINIC)

    /** Infirmary of the healers' order: brick and plaster, two wards of beds over a dispensary. */
    static void infirmary(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int h = 5, storeys = 3, cx = w / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, storeys * h + 10);
        house(ctx, 0, 1, w - 1, d - 1, storeys, h, facade(Blocks.WHITE_TERRACOTTA, 3), 1);
        for (int s = 1; s < storeys; s++) for (int x = 2; x <= w - 3; x += 3) {
            BuildingKit.placeBed(ctx, x, s * h + 1, 3, Direction.NORTH, Blocks.WHITE_BED);
        }
        portal(ctx, cx, 1);
        ctx.set(cx - 3, 1, 3, top(Blocks.DARK_OAK_SLAB));
        ctx.set(cx + 3, 1, 3, Blocks.BREWING_STAND.defaultBlockState());
        ctx.set(cx + 4, 1, 3, Blocks.CAULDRON.defaultBlockState());
        banner(ctx, cx, h + 4, 0, Direction.NORTH);
        ctx.markers.workSpot = ctx.world(cx, 1, 5);
    }
}
