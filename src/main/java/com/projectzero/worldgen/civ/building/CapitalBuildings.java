package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModSkyline;
import com.projectzero.city.ScreenBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import static com.projectzero.worldgen.civ.building.ModernBuildings.*;

/**
 * Tier 4 modern capital (DESIGN-DOCUMENT §16j): glass and steel towers, the Association's Grand HQ, the grand
 * cathedral and the mana research institute. Lot space as in {@link ModernBuildings}.
 */
final class CapitalBuildings {
    private CapitalBuildings() {}

    private static BlockState top(Block slab) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    /** Most storeys of {@code h} blocks that fit under the build limit with room for a crown and a mast. */
    private static int fitStoreys(BuildingKit.BuildCtx ctx, int wanted, int h, int crown) {
        int floorY = ctx.world(0, 0, 0).getY();
        int room = ctx.level.getMaxBuildHeight() - 2 - floorY - crown;
        int cap = Math.max(1, (ctx.lot.type().heightAbove() - crown) / h);
        return Math.max(4, Math.min(wanted, Math.min(cap, room / h)));
    }

    private static BlockState screen(BuildingKit.BuildCtx ctx, Direction localFacing) {
        return ModSkyline.LED_SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, ctx.worldDir(localFacing));
    }

    // ------------------------------------------------------------------ skyscraper

    /** Tower look: glass, the steel between panes and the floor band. */
    private record TowerStyle(Block glass, BlockState pier, BlockState band, int neon) {}

    private static TowerStyle style(BuildingKit.BuildCtx ctx) {
        return switch (ctx.rng.nextInt(4)) {
            case 0 -> new TowerStyle(ModSkyline.CURTAIN_GLASS_PANE.get(), ModSkyline.BRUSHED_STEEL.get().defaultBlockState(),
                    ModSkyline.BRUSHED_STEEL.get().defaultBlockState(), 2);
            case 1 -> new TowerStyle(Blocks.GRAY_STAINED_GLASS_PANE, Blocks.BLACK_CONCRETE.defaultBlockState(),
                    Blocks.GRAY_CONCRETE.defaultBlockState(), 0);
            case 2 -> new TowerStyle(Blocks.BROWN_STAINED_GLASS_PANE, Blocks.POLISHED_DEEPSLATE.defaultBlockState(),
                    Blocks.WAXED_CUT_COPPER.defaultBlockState(), 3);
            default -> new TowerStyle(Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Blocks.WHITE_CONCRETE.defaultBlockState(),
                    ModSkyline.BRUSHED_STEEL.get().defaultBlockState(), 1);
        };
    }

    /**
     * Glass and steel office tower, 14 to 30 storeys: a double-height lobby, curtain-wall floors, setbacks near the
     * top, a lit crown and a steel mast. Towers by the square carry LED screens over the street.
     */
    static void skyscraper(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        TowerStyle st = style(ctx);
        int h = 4, lobbyH = 6;
        int storeys = fitStoreys(ctx, 14 + ctx.rng.nextInt(17), h, lobbyH + 16);
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, Math.min(ctx.lot.type().heightAbove(), lobbyH + storeys * h + 16));
        Facade floor = new Facade(st.band(), st.band(), st.pier(), st.glass(), 3, true);
        Facade lobby = new Facade(st.pier(), st.band(), st.pier(), Blocks.GLASS_PANE, 4, true);

        // Lobby: terrazzo floor, glass shopfront, reception desk, waypoint stone and planters.
        storey(ctx, 0, 1, w - 1, d - 1, 0, lobbyH, lobby, ModSkyline.TERRAZZO.get().defaultBlockState(), true);
        entrance(ctx, w / 2, 1, 0, Blocks.IRON_DOOR, st.band());
        // The desk stands left of the elevator core, which has to fit inside the top setback as well.
        int liftX = w - 9, liftZ = d - 10, deskZ = d / 2 - 2;
        for (int x = 3; x <= w - 11; x++) ctx.set(x, 1, deskZ, top(ModSkyline.TERRAZZO_SLAB.get()));
        ctx.set(2, 1, 3, Blocks.POTTED_BAMBOO.defaultBlockState());
        ctx.set(w - 3, 1, 3, Blocks.POTTED_BAMBOO.defaultBlockState());
        BuildingKit.placeWaypointStone(ctx, w - 3, 1, d - 3);
        stairFlight(ctx, 1, d - 2, 0, lobbyH, Blocks.POLISHED_ANDESITE_STAIRS);
        for (int x = 3; x <= w - 4; x += 4) ceilingLight(ctx, x, lobbyH, d / 2 - 2);
        ctx.markers.workSpot = ctx.world((w - 8) / 2, 1, deskZ + 1);

        int setback1 = (int) (storeys * 0.62), setback2 = (int) (storeys * 0.86);
        int yb = lobbyH;
        int x0 = 0, x1 = w - 1, z0 = 1, z1 = d - 1;
        for (int s = 0; s < storeys; s++) {
            if (s == setback1 || s == setback2) {
                // Terrace round the setback: a glass balustrade on the step below.
                for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                    boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                    ctx.set(x, yb, z, edge ? st.band() : Blocks.SMOOTH_STONE.defaultBlockState());
                    if (edge) ctx.set(x, yb + 1, z, Blocks.GLASS_PANE.defaultBlockState());
                }
                x0 += 2; x1 -= 2; z0 += 2; z1 -= 2;
                if (x1 - x0 < 6 || z1 - z0 < 6) { x0 -= 2; x1 += 2; z0 -= 2; z1 += 2; }
            }
            storey(ctx, x0, z0, x1, z1, yb, h, floor, Blocks.SMOOTH_STONE.defaultBlockState(), false);
            if (s < storeys - 1) stairFlight(ctx, x0 + 1, z1 - 1, yb, h, Blocks.POLISHED_ANDESITE_STAIRS);
            ceilingLight(ctx, (x0 + x1) / 2 - 2, yb + h, (z0 + z1) / 2);
            ceilingLight(ctx, (x0 + x1) / 2 + 2, yb + h, (z0 + z1) / 2);
            if (s % 3 == 1) {
                for (int x = x0 + 3; x <= x1 - 3; x += 3) ctx.set(x, yb + 1, z0 + 2, top(Blocks.SPRUCE_SLAB));
            }
            yb += h;
        }
        // Flat roof, lit crown band and a steel mast.
        flatRoof(ctx, x0, z0, x1, z1, yb, floor);
        TransitKit.elevator(ctx, liftX, liftZ, Direction.NORTH, floors(storeys, lobbyH, h), yb, 0, st.pier());
        TransitKit.vendingMachine(ctx, liftX - 1, 1, liftZ + 1, Direction.WEST, pick(ctx, 20, 3));
        TransitKit.vendingMachine(ctx, liftX - 1, 1, liftZ + 2, Direction.WEST, pick(ctx, 20, 3) + 1);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            if (!edge) continue;
            ctx.set(x, yb + 1, z, ((x + z) % 2 == 0) ? Blocks.SEA_LANTERN.defaultBlockState() : st.pier());
            ctx.set(x, yb + 2, z, st.band());
        }
        int mx = (x0 + x1) / 2, mz = (z0 + z1) / 2;
        int mast = 8 + ctx.rng.nextInt(6);
        for (int y = yb + 1; y <= yb + mast; y++) {
            ctx.set(mx, y, mz, ModSkyline.STEEL_BEAM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        }
        ctx.set(mx, yb + mast + 1, mz, Blocks.LIGHTNING_ROD.defaultBlockState());
        ctx.set(mx, yb + mast - 1, mz + 1, Blocks.RED_STAINED_GLASS.defaultBlockState());
        // A wide LED screen across the front over the lobby, and neon tubes up the front corners.
        if (ctx.rng.nextInt(3) == 0) {
            for (int x = 2; x <= w - 3; x++) for (int y = lobbyH + 1; y <= lobbyH + 6; y++) {
                ctx.set(x, y, 0, screen(ctx, Direction.NORTH));
            }
        }
        Block neon = ModSkyline.neon(st.neon());
        for (int y = 1; y < lobbyH + setback1 * h; y++) {
            ctx.set(0, y, 0, neon.defaultBlockState());
            ctx.set(w - 1, y, 0, neon.defaultBlockState());
        }
    }

    /** Floor levels of a tower: the lobby, then every storey above it. */
    private static int[] floors(int storeys, int lobbyH, int h) {
        int[] f = new int[storeys + 1];
        for (int s = 0; s < storeys; s++) f[s + 1] = lobbyH + s * h;
        return f;
    }

    // ------------------------------------------------------------------ Grand HQ

    /**
     * The Association's Grand HQ: the tallest tower in the capital. Dark blue glass between steel fins, three
     * setbacks, a ring of LED screens at the crown and a spire with a beacon-blue light. The S-rank officers' hall
     * is the lobby.
     */
    static void grandHq(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int h = 4, lobbyH = 8;
        int storeys = fitStoreys(ctx, 40, h, lobbyH + 30);
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, Math.min(ctx.lot.type().heightAbove(), lobbyH + storeys * h + 30));
        BlockState steel = ModSkyline.BRUSHED_STEEL.get().defaultBlockState();
        Facade floor = new Facade(Blocks.BLUE_CONCRETE.defaultBlockState(), steel, steel, Blocks.BLUE_STAINED_GLASS_PANE, 2, true);
        Facade lobby = new Facade(steel, steel, steel, ModSkyline.CURTAIN_GLASS_PANE.get(), 3, true);

        storey(ctx, 0, 1, w - 1, d - 1, 0, lobbyH, lobby, ModSkyline.TERRAZZO.get().defaultBlockState(), true);
        entrance(ctx, w / 2, 1, 0, Blocks.IRON_DOOR, steel);
        // Lobby: the Association emblem in the floor, a long counter and two waypoint stones.
        int cx = w / 2, cz = 7;
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) {
            int r2 = u * u + v * v;
            if (r2 <= 9 && r2 >= 6) ctx.set(cx + u, 0, cz + v, Blocks.GOLD_BLOCK.defaultBlockState());
            else if (r2 <= 1) ctx.set(cx + u, 0, cz + v, Blocks.LAPIS_BLOCK.defaultBlockState());
        }
        for (int x = cx - 5; x <= cx + 5; x++) ctx.set(x, 1, d - 5, top(Blocks.POLISHED_BLACKSTONE_SLAB));
        BuildingKit.placeWaypointStone(ctx, 2, 1, d - 3);
        BuildingKit.placeWaypointStone(ctx, w - 3, 1, d - 3);
        stairFlight(ctx, 1, d - 2, 0, lobbyH, Blocks.POLISHED_BLACKSTONE_STAIRS);
        for (int x = 3; x <= w - 4; x += 4) for (int z = 4; z <= d - 4; z += 6) ceilingLight(ctx, x, lobbyH, z);
        ctx.markers.workSpot = ctx.world(cx, 1, d - 6);

        int[] steps = {(int) (storeys * 0.35), (int) (storeys * 0.65), (int) (storeys * 0.88)};
        int yb = lobbyH;
        int x0 = 0, x1 = w - 1, z0 = 1, z1 = d - 1;
        for (int s = 0; s < storeys; s++) {
            for (int step : steps) {
                if (s == step && x1 - x0 > 10) {
                    for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                        ctx.set(x, yb, z, steel);
                    }
                    x0 += 3; x1 -= 3; z0 += 3; z1 -= 3;
                }
            }
            storey(ctx, x0, z0, x1, z1, yb, h, floor, Blocks.SMOOTH_STONE.defaultBlockState(), false);
            if (s < storeys - 1) stairFlight(ctx, x0 + 1, z1 - 1, yb, h, Blocks.POLISHED_BLACKSTONE_STAIRS);
            ceilingLight(ctx, (x0 + x1) / 2, yb + h, (z0 + z1) / 2);
            yb += h;
        }
        TransitKit.elevator(ctx, w - 14, d - 15, Direction.NORTH, floors(storeys, lobbyH, h), yb, 0, steel);
        for (int i = 0; i < 3; i++) TransitKit.vendingMachine(ctx, w - 10, 1, d - 14 + i, Direction.EAST, i);
        TransitKit.bin(ctx, w - 10, 1, d - 15, Direction.EAST);
        // Crown: a ring of screens facing out, then a tapering spire with a blue light.
        for (int y = yb; y <= yb + 4; y++) {
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                if (!edge) { ctx.set(x, y, z, y == yb ? steel : Blocks.AIR.defaultBlockState()); continue; }
                Direction face = z == z0 ? Direction.NORTH : z == z1 ? Direction.SOUTH : x == x0 ? Direction.WEST : Direction.EAST;
                ctx.set(x, y, z, (y == yb || y == yb + 4) ? steel : screen(ctx, face));
            }
        }
        int mx = (x0 + x1) / 2, mz = (z0 + z1) / 2;
        int spire = Math.min(24, ctx.level.getMaxBuildHeight() - 4 - ctx.world(0, yb + 5, 0).getY());
        for (int y = yb + 5; y < yb + 5 + spire; y++) {
            ctx.set(mx, y, mz, ModSkyline.STEEL_BEAM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
            if (y < yb + 9) {
                for (Direction dd : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
                    ctx.set(mx + dd.getStepX(), y, mz + dd.getStepZ(), steel);
                }
            }
        }
        if (spire > 2) {
            ctx.set(mx, yb + 5 + spire - 2, mz, Blocks.SEA_LANTERN.defaultBlockState());
            ctx.set(mx, yb + 5 + spire - 1, mz, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
        }
        // Name band over the entrance.
        for (int x = cx - 6; x <= cx + 6; x++) {
            ctx.set(x, lobbyH - 1, 0, x % 2 == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.BLUE_CONCRETE.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------ cathedral

    /**
     * The grand cathedral: a stone nave with lancet windows of stained glass between buttresses, a steep slate roof,
     * two west towers with spires, a rose window over the great door, pews, an altar and hanging lights.
     */
    static void cathedral(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int nx0 = 6, nx1 = w - 7, nz0 = 8, nz1 = d - 2;
        int wallH = 18, towerH = 34;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, Math.min(ctx.lot.type().heightAbove(), 70));
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState dressed = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        Block[] glass = {Blocks.BLUE_STAINED_GLASS_PANE, Blocks.RED_STAINED_GLASS_PANE, Blocks.YELLOW_STAINED_GLASS_PANE,
                Blocks.PURPLE_STAINED_GLASS_PANE};

        // Nave walls: lancet windows every 4 blocks, buttresses between them.
        for (int z = nz0; z <= nz1; z++) for (int x = nx0; x <= nx1; x++) {
            boolean side = x == nx0 || x == nx1, end = z == nz0 || z == nz1;
            ctx.set(x, 0, z, (side || end) ? stone : ((x + z) % 2 == 0 ? floor : Blocks.POLISHED_DIORITE.defaultBlockState()));
            for (int y = 1; y <= wallH; y++) {
                if (!(side || end)) { ctx.set(x, y, z, Blocks.AIR.defaultBlockState()); continue; }
                BlockState s = stone;
                if (side && (z - nz0) % 4 == 2 && y >= 4 && y <= wallH - 4) {
                    s = Blocks.AIR.defaultBlockState();
                    s = pane(ctx, glass[((z - nz0) / 4 + y / 4) % glass.length], Direction.Axis.Z);
                }
                if (side && (z - nz0) % 4 == 2 && y == wallH - 3) s = dressed; // pointed head
                ctx.set(x, y, z, s);
            }
        }
        for (int z = nz0 + 4; z < nz1; z += 4) {
            for (int side = 0; side < 2; side++) {
                int wx = side == 0 ? nx0 : nx1, dir = side == 0 ? -1 : 1;
                for (int k = 1; k <= 4; k++) {
                    int top = wallH - 2 - (k - 1) * 3;
                    for (int y = 1; y <= top; y++) ctx.set(wx + dir * k, y, z, stone);
                    ctx.set(wx + dir * k, top + 1, z, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS,
                            ctx.worldDir(side == 0 ? Direction.EAST : Direction.WEST), Half.BOTTOM));
                }
                ctx.set(wx + dir * 4, wallH - 9 + 2, z, Blocks.STONE_BRICK_WALL.defaultBlockState()); // pinnacle
            }
        }
        // Steep slate roof, ridge running down the nave.
        int span = nx1 - nx0 + 2;
        for (int k = 0; k <= span / 2; k++) {
            int y = wallH + 1 + k;
            for (int z = nz0 - 1; z <= nz1 + 1; z++) {
                ctx.set(nx0 - 1 + k, y, z, BuildingKit.stair(Blocks.DEEPSLATE_TILE_STAIRS, ctx.worldDir(Direction.EAST), Half.BOTTOM));
                ctx.set(nx1 + 1 - k, y, z, BuildingKit.stair(Blocks.DEEPSLATE_TILE_STAIRS, ctx.worldDir(Direction.WEST), Half.BOTTOM));
                for (int x = nx0 + k; x <= nx1 - k; x++) {
                    if (z == nz0 - 1 || z == nz1 + 1) continue;
                    if (z == nz0 || z == nz1) ctx.set(x, y, z, stone); // gable ends
                }
            }
            if (nx0 - 1 + k >= nx1 + 1 - k) break;
        }
        // West front: two towers, the great door and a rose window.
        int tw = nx0 + 1;
        for (int t = 0; t < 2; t++) {
            int tx0 = t == 0 ? 0 : w - tw, tx1 = tx0 + tw - 1;
            int tz0 = 1, tz1 = nz0 + 2;
            for (int y = 0; y <= towerH; y++) for (int x = tx0; x <= tx1; x++) for (int z = tz0; z <= tz1; z++) {
                boolean edge = x == tx0 || x == tx1 || z == tz0 || z == tz1;
                boolean corner = (x == tx0 || x == tx1) && (z == tz0 || z == tz1);
                if (y == 0) { ctx.set(x, 0, z, floor); continue; }
                if (!edge) { ctx.set(x, y, z, y % 8 == 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState()); continue; }
                boolean belfry = y >= towerH - 6 && y <= towerH - 2 && !corner && (x == (tx0 + tx1) / 2 || z == (tz0 + tz1) / 2);
                boolean slit = !corner && y % 8 == 4 && (x == (tx0 + tx1) / 2 || z == (tz0 + tz1) / 2);
                ctx.set(x, y, z, belfry ? Blocks.AIR.defaultBlockState() : slit ? pane(ctx, Blocks.GLASS_PANE,
                        (z == tz0 || z == tz1) ? Direction.Axis.X : Direction.Axis.Z) : (corner ? dressed : stone));
            }
            // Spire.
            int y = towerH + 1, sx0 = tx0, sx1 = tx1, sz0 = tz0, sz1 = tz1;
            while (sx0 <= sx1 && sz0 <= sz1) {
                for (int rep = 0; rep < 3; rep++) {
                    for (int x = sx0; x <= sx1; x++) for (int z = sz0; z <= sz1; z++) {
                        if (x == sx0 || x == sx1 || z == sz0 || z == sz1) ctx.set(x, y, z, Blocks.DEEPSLATE_TILES.defaultBlockState());
                    }
                    y++;
                }
                sx0++; sx1--; sz0++; sz1--;
            }
            ctx.set((tx0 + tx1) / 2, y, (tz0 + tz1) / 2, Blocks.LIGHTNING_ROD.defaultBlockState());
            ctx.set((tx0 + tx1) / 2, towerH - 4, (tz0 + tz1) / 2, Blocks.BELL.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT,
                            net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
            ctx.set((tx0 + tx1) / 2, towerH - 3, (tz0 + tz1) / 2, Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        // Front wall between the towers (the narthex), the great door and the rose window above it.
        int cx = w / 2;
        for (int x = tw; x < w - tw; x++) for (int z = 1; z < nz0; z++) {
            ctx.set(x, 0, z, floor);
            for (int y = 1; y <= wallH + 4; y++) {
                boolean front = z == 1;
                ctx.set(x, y, z, front ? stone : (y <= wallH ? Blocks.AIR.defaultBlockState() : stone));
            }
        }
        for (int y = 1; y <= 6; y++) for (int x = cx - 1; x <= cx + 1; x++) {
            ctx.set(x, y, 1, Blocks.AIR.defaultBlockState());
        }
        for (int z = 1; z <= nz0; z++) for (int y = 1; y <= 6; y++) for (int x = cx - 1; x <= cx + 1; x++) {
            ctx.set(x, y, z, Blocks.AIR.defaultBlockState());
        }
        ctx.set(cx - 1, 6, 1, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(Direction.EAST), Half.TOP));
        ctx.set(cx + 1, 6, 1, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(Direction.WEST), Half.TOP));
        BuildingKit.placeDoor(ctx, cx, 0, 1, Direction.NORTH);
        int ry = 13;
        for (int v = -4; v <= 4; v++) for (int u = -4; u <= 4; u++) {
            int r2 = u * u + v * v;
            if (r2 > 18) continue;
            BlockState s = r2 >= 14 ? dressed
                    : pane(ctx, (r2 <= 2 ? Blocks.YELLOW_STAINED_GLASS_PANE : (Math.abs(u) == Math.abs(v) || u == 0 || v == 0)
                    ? Blocks.RED_STAINED_GLASS_PANE : Blocks.BLUE_STAINED_GLASS_PANE), Direction.Axis.X);
            ctx.set(cx + u, ry + v, 1, s);
        }
        // Interior: pews either side of the aisle, an altar on a raised sanctuary, hanging chandeliers.
        for (int z = nz0 + 3; z <= nz1 - 7; z += 2) {
            for (int x = nx0 + 2; x <= nx1 - 2; x++) {
                if (Math.abs(x - cx) <= 1) continue;
                ctx.set(x, 1, z, BuildingKit.stair(Blocks.DARK_OAK_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
            }
        }
        for (int z = nz1 - 5; z <= nz1 - 1; z++) for (int x = nx0 + 1; x <= nx1 - 1; x++) {
            ctx.set(x, 1, z, z == nz1 - 5 ? BuildingKit.stair(Blocks.QUARTZ_STAIRS, ctx.worldDir(Direction.NORTH), Half.BOTTOM)
                    : Blocks.SMOOTH_QUARTZ.defaultBlockState());
        }
        for (int x = cx - 2; x <= cx + 2; x++) ctx.set(x, 2, nz1 - 3, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        ctx.set(cx - 2, 3, nz1 - 3, Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.LIT, true)
                .setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3));
        ctx.set(cx + 2, 3, nz1 - 3, Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.LIT, true)
                .setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3));
        ctx.set(cx, 3, nz1 - 3, Blocks.GOLD_BLOCK.defaultBlockState());
        for (int y = 2; y <= wallH - 2; y++) ctx.set(cx, y, nz1, pane(ctx, glass[y % glass.length], Direction.Axis.X));
        for (int z = nz0 + 4; z <= nz1 - 4; z += 6) {
            for (int y = wallH - 3; y <= wallH; y++) ctx.set(cx, y, z, Blocks.CHAIN.defaultBlockState());
            ctx.set(cx, wallH - 4, z, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
            for (int x = nx0 + 1; x <= nx1 - 1; x++) ctx.set(x, wallH, z, BuildingKit.logAxis(Blocks.DARK_OAK_LOG.defaultBlockState(),
                    ctx.worldAxis(Direction.Axis.X)));
        }
        ctx.set(cx, 1, nz1 - 3, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        ctx.markers.workSpot = ctx.world(cx, 2, nz1 - 4);
    }

    // ------------------------------------------------------------------ research institute

    /**
     * Mana research institute: three white floors with ribbon glazing round a courtyard-facing lab wing, crowned
     * by a glass observatory dome over an amethyst mana core. Labs with brewing stands, an enchanting table and
     * lecterns.
     */
    static void researchInstitute(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int storeys = 3, h = 5;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, storeys * h + 16);
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState();
        Facade f = new Facade(white, ModSkyline.BRUSHED_STEEL.get().defaultBlockState(), white,
                ModSkyline.CURTAIN_GLASS_PANE.get(), 4, true);
        for (int s = 0; s < storeys; s++) {
            int yb = s * h;
            storey(ctx, 0, 1, w - 1, d - 1, yb, h, f, ModSkyline.TERRAZZO.get().defaultBlockState(), s == 0);
            if (s < storeys - 1) stairFlight(ctx, 1, d - 2, yb, h, Blocks.QUARTZ_STAIRS);
            for (int x = 4; x <= w - 5; x += 5) ceilingLight(ctx, x, yb + h, d / 2);
            // Lab benches along the side walls.
            for (int z = 3; z <= d - 4; z += 3) {
                ctx.set(2, yb + 1, z, top(Blocks.SMOOTH_QUARTZ_SLAB));
                ctx.set(w - 3, yb + 1, z, top(Blocks.SMOOTH_QUARTZ_SLAB));
                ctx.set(2, yb + 2, z, (z / 3) % 2 == 0 ? Blocks.BREWING_STAND.defaultBlockState() : Blocks.AIR.defaultBlockState());
                ctx.set(w - 3, yb + 2, z, (z / 3) % 2 == 1 ? Blocks.LECTERN.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
        }
        entrance(ctx, w / 2, 1, 0, Blocks.IRON_DOOR, ModSkyline.BRUSHED_STEEL.get().defaultBlockState());
        ctx.set(w / 2, 1, d / 2 + 2, Blocks.ENCHANTING_TABLE.defaultBlockState());
        ctx.markers.workSpot = ctx.world(w / 2, 1, d / 2 + 1);
        int yRoof = storeys * h;
        flatRoof(ctx, 0, 1, w - 1, d - 1, yRoof, f);
        // Observatory dome of curtain glass, an amethyst core inside it.
        int cx = w / 2, cz = (d + 1) / 2, r = Math.min(6, Math.min(w, d - 1) / 2 - 2);
        for (int dy = 0; dy <= r; dy++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist <= r + 0.5 && dist > r - 0.6) {
                ctx.set(cx + dx, yRoof + 1 + dy, cz + dz, ModSkyline.CURTAIN_GLASS.get().defaultBlockState());
            }
        }
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            ctx.set(cx + dx, yRoof + 1, cz + dz, Blocks.AMETHYST_BLOCK.defaultBlockState());
        }
        ctx.set(cx, yRoof + 2, cz, Blocks.BUDDING_AMETHYST.defaultBlockState());
        ctx.set(cx, yRoof + 3, cz, Blocks.AMETHYST_CLUSTER.defaultBlockState());
        ctx.set(cx, yRoof + r, cz, Blocks.SEA_LANTERN.defaultBlockState());
        // A ladder hatch from the top floor into the dome.
        BuildingKit.placeInteriorLadder(ctx, w - 5, d - 2, (storeys - 1) * h + 1, yRoof, Direction.NORTH);
        ctx.set(w - 5, yRoof + 1, d - 2, Blocks.AIR.defaultBlockState());
        // Sign band.
        for (int x = cx - 5; x <= cx + 5; x++) {
            ctx.set(x, h - 1, 0, x % 2 == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.PURPLE_CONCRETE.defaultBlockState());
        }
    }
}
