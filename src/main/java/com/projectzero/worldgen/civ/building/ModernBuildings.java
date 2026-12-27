package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModNature;
import com.projectzero.registry.ModStreetscape;
import com.projectzero.city.PromenadeLampPostBlock;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.city.FacingPropBlock;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

/**
 * Tier 3 mid-century city buildings (DESIGN-DOCUMENT §16j): flat-roofed blocks with floor bands, ribbon
 * windows, piers, real stairwells and lit interiors. Lot space as everywhere: x 0..w-1, the building on
 * z 1..d-1, z = 0 the front apron, the main door at (w/2, 1) to match {@link BuildingType#doorOutsideLocal}.
 */
public final class ModernBuildings {
    private ModernBuildings() {}

    /** How a facade is drawn: materials, bay rhythm and glass. */
    record Facade(BlockState wall, BlockState band, BlockState pier, Block glass, int bay, boolean ribbon) {}

    // ------------------------------------------------------------------ shared shell

    /** Glass pane (or iron bars) joined along the facade's local axis; worldgen does not update pane shapes. */
    static BlockState pane(BuildingKit.BuildCtx ctx, Block paneBlock, Direction.Axis localAxis) {
        Direction.Axis a = ctx.worldAxis(localAxis);
        BlockState s = paneBlock.defaultBlockState();
        if (a == Direction.Axis.X) {
            return s.setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true);
        }
        return s.setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true);
    }

    /**
     * One storey of a flat-roofed block: floor plate at {@code yb}, perimeter walls up to {@code yb + h - 1},
     * piers every {@code bay} blocks, a solid sill row and glass above it. The interior is cleared.
     */
    static void storey(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int yb, int h, Facade f,
                       BlockState floor, boolean shopfront) {
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                ctx.set(x, yb, z, edge ? f.band() : floor);
                for (int y = yb + 1; y < yb + h; y++) {
                    if (!edge) {
                        ctx.set(x, y, z, Blocks.AIR.defaultBlockState());
                        continue;
                    }
                    boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                    boolean alongX = z == z0 || z == z1;
                    int p = alongX ? x - x0 : z - z0;
                    boolean pier = corner || p % f.bay() == 0;
                    BlockState st;
                    if (pier) {
                        st = f.pier();
                    } else if (shopfront) {
                        st = y == yb + h - 1 ? f.band() : pane(ctx, f.glass(), alongX ? Direction.Axis.X : Direction.Axis.Z);
                    } else if (y == yb + 1 || (!f.ribbon() && y == yb + h - 1)) {
                        st = f.wall();
                    } else {
                        st = pane(ctx, f.glass(), alongX ? Direction.Axis.X : Direction.Axis.Z);
                    }
                    ctx.set(x, y, z, st);
                }
            }
        }
    }

    /** Floor levels of a block whose storeys are all {@code h} high. */
    static int[] floors(int storeys, int h) {
        int[] f = new int[storeys];
        for (int s = 0; s < storeys; s++) f[s] = s * h;
        return f;
    }

    /** Flat roof with a parapet, laid at {@code yRoof}. */
    static void flatRoof(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int yRoof, Facade f) {
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                ctx.set(x, yRoof, z, edge ? f.band() : Blocks.SMOOTH_STONE.defaultBlockState());
                ctx.set(x, yRoof + 1, z, edge ? f.band() : Blocks.AIR.defaultBlockState());
                for (int y = yRoof + 2; y <= yRoof + 4; y++) ctx.set(x, y, z, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** Straight stair flight up one storey along the back wall from x = sx (stairs climb toward +x). */
    static void stairFlight(BuildingKit.BuildCtx ctx, int sx, int zs, int yb, int h, Block stairBlock) {
        Direction up = ctx.worldDir(Direction.EAST);
        for (int k = 0; k < h - 1; k++) {
            ctx.set(sx + k, yb + 1 + k, zs, BuildingKit.stair(stairBlock, up, Half.BOTTOM));
        }
        for (int k = 0; k < h - 1; k++) {
            ctx.set(sx + k, yb + h, zs, Blocks.AIR.defaultBlockState()); // stairwell opening above the flight
        }
    }

    /** Warm ceiling light set flush into the plate above a storey. */
    static void ceilingLight(BuildingKit.BuildCtx ctx, int x, int yPlate, int z) {
        ctx.set(x, yPlate, z, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
    }

    /** Door of a modern block: a glazed birch door, a step and a flat canopy over it. */
    static void entrance(BuildingKit.BuildCtx ctx, int lx, int lz, int yFloor, Block door, BlockState canopy) {
        Direction out = ctx.worldDir(Direction.NORTH);
        BlockState lower = door.defaultBlockState().setValue(DoorBlock.FACING, out.getOpposite())
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        ctx.set(lx, yFloor + 1, lz, lower);
        ctx.set(lx, yFloor + 2, lz, lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        ctx.set(lx, yFloor, lz - 1, ModCity.PAVING_SLABS.get().defaultBlockState());
        for (int x = lx - 1; x <= lx + 1; x++) {
            ctx.set(x, yFloor + 3, lz - 1, canopy);
        }
    }

    // ------------------------------------------------------------------ waterfront street details (§34)

    /** Hangs a fitting (awning, flower box, air conditioner) so it faces the given local direction. */
    private static void hang(BuildingKit.BuildCtx ctx, int lx, int y, int lz, Block fitting, Direction localOut) {
        ctx.set(lx, y, lz, fitting.defaultBlockState().setValue(FacingPropBlock.FACING, ctx.worldDir(localOut)));
    }

    /** Four-sided tiled roof with a one-block eave; {@code y} is the first course, level with the wall tops. */
    static void tiledHipRoof(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int y, ModStreetscape.Roof roof) {
        Block stairs = roof.stairs().get();
        int ax = x0 - 1, bx = x1 + 1, az = z0 - 1, bz = z1 + 1;
        for (; ax <= bx && az <= bz; ax++, bx--, az++, bz--, y++) {
            if (ax == bx || az == bz) {
                for (int z = az; z <= bz; z++) for (int x = ax; x <= bx; x++) ctx.set(x, y, z, roof.slab().get().defaultBlockState());
                return;
            }
            for (int x = ax + 1; x < bx; x++) {
                ctx.set(x, y, az, BuildingKit.stair(stairs, ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
                ctx.set(x, y, bz, BuildingKit.stair(stairs, ctx.worldDir(Direction.NORTH), Half.BOTTOM));
            }
            for (int z = az + 1; z < bz; z++) {
                ctx.set(ax, y, z, BuildingKit.stair(stairs, ctx.worldDir(Direction.EAST), Half.BOTTOM));
                ctx.set(bx, y, z, BuildingKit.stair(stairs, ctx.worldDir(Direction.WEST), Half.BOTTOM));
            }
            // Worldgen runs no shape updates, so the hips are turned here.
            hip(ctx, ax, y, az, stairs, Direction.EAST);
            hip(ctx, bx, y, az, stairs, Direction.SOUTH);
            hip(ctx, bx, y, bz, stairs, Direction.WEST);
            hip(ctx, ax, y, bz, stairs, Direction.NORTH);
        }
    }

    private static void hip(BuildingKit.BuildCtx ctx, int x, int y, int z, Block stairs, Direction localUp) {
        ctx.set(x, y, z, BuildingKit.stair(stairs, ctx.worldDir(localUp), Half.BOTTOM)
                .setValue(StairBlock.SHAPE, StairsShape.OUTER_RIGHT));
    }

    /** Tiled gable roof, ridge along the street, with the end walls filled in {@code gable}. */
    static void tiledGableRoof(BuildingKit.BuildCtx ctx, int x0, int z0, int x1, int z1, int y, ModStreetscape.Roof roof, BlockState gable) {
        for (int az = z0 - 1, bz = z1 + 1; az <= bz; az++, bz--, y++) {
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                if (az == bz) {
                    ctx.set(x, y, az, roof.slab().get().defaultBlockState());
                } else {
                    ctx.set(x, y, az, BuildingKit.stair(roof.stairs().get(), ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
                    ctx.set(x, y, bz, BuildingKit.stair(roof.stairs().get(), ctx.worldDir(Direction.NORTH), Half.BOTTOM));
                }
            }
            for (int z = az + 1; z < bz; z++) {
                ctx.set(x0, y, z, gable);
                ctx.set(x1, y, z, gable);
                for (int x = x0 + 1; x < x1; x++) ctx.set(x, y, z, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /**
     * A choice that comes out the same in every chunk piece of a lot. {@code ctx.rng} does not: laying the foundation
     * draws from it once per block inside the piece, so later picks differ (one roof came out in two colours).
     */
    static int pick(BuildingKit.BuildCtx ctx, int salt, int bound) {
        return RandomSource.create(ctx.lot.variantSeed() ^ (salt * 0x9E3779B97F4A7C15L)).nextInt(bound);
    }

    private static ModStreetscape.Roof randomRoof(BuildingKit.BuildCtx ctx) {
        return ModStreetscape.ROOFS.get(pick(ctx, 1, ModStreetscape.ROOFS.size()));
    }

    /** Café terrace on a flat roof: a railing in place of the parapet, parasol tables, and a stair up from below. */
    private static void roofTerrace(BuildingKit.BuildCtx ctx, int w, int d, int yRoof, int h) {
        Block rail = ModStreetscape.PROMENADE_RAILING.get();
        for (int z = 1; z <= d - 1; z++) for (int x = 0; x < w; x++) {
            if (x == 0 || x == w - 1 || z == 1 || z == d - 1) ctx.set(x, yRoof + 1, z, rail.defaultBlockState());
            else ctx.set(x, yRoof, z, ModCity.PAVING_SLABS.get().defaultBlockState());
        }
        stairFlight(ctx, 1, d - 2, yRoof - h, h, Blocks.SPRUCE_STAIRS);
        for (int x = 1; x <= h - 1; x++) ctx.set(x, yRoof + 1, d - 3, rail.defaultBlockState()); // guards the stairwell
        Block parasol = (pick(ctx, 2, 2) == 0 ? ModStreetscape.GREEN_PARASOL : ModStreetscape.OCHRE_PARASOL).get();
        for (int x = 3; x <= w - 4; x += 5) {
            ctx.set(x, yRoof + 1, 3, ModStreetscape.CAFE_TABLE.get().defaultBlockState());
            ctx.set(x, yRoof + 2, 3, parasol.defaultBlockState());
            cafeChair(ctx, x - 1, yRoof + 1, 3, Direction.EAST);
            cafeChair(ctx, x + 1, yRoof + 1, 3, Direction.WEST);
        }
    }

    private static void cafeChair(BuildingKit.BuildCtx ctx, int x, int y, int z, Direction localFacing) {
        ctx.set(x, y, z, ModStreetscape.CAFE_CHAIR.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(localFacing)));
    }

    /** Narrow lots get a three-storey townhome instead of a tower of flats. */
    private static boolean isTownhome(SettlementPlan.BuildingLot lot) {
        return lot.width() <= 12;
    }

    /** Storeys with two beds each above the ground floor of an apartment lot; the NPC homes read this too. */
    public static int bedStoreys(SettlementPlan.BuildingLot lot) {
        return isTownhome(lot) ? 2 : 4;
    }

    private static BlockState topSlab(Block slab) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    // ------------------------------------------------------------------ buildings

    /**
     * Apartment block: 5-6 storeys of brick, board-formed concrete or stucco flats with balconies. Stucco blocks carry
     * a tiled hip roof, the others a flat one with a water tank. A narrow lot becomes a three-storey stucco townhome
     * under a tiled gable, so a street mixes roof colours and heights (§34).
     */
    static void apartmentBlock(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        boolean townhome = isTownhome(ctx.lot);
        int storeys = townhome ? 3 : 5 + ctx.rng.nextInt(2);
        int h = 4;
        boolean brick = ctx.rng.nextBoolean();
        boolean stucco = townhome || ctx.rng.nextInt(5) < 3;
        BlockState wall = stucco ? ModStreetscape.STUCCO.get().defaultBlockState() : brick ? Blocks.BRICKS.defaultBlockState() : ModCity.CAST_CONCRETE.get().defaultBlockState();
        Facade f = new Facade(wall, Blocks.SMOOTH_STONE.defaultBlockState(), wall, Blocks.GLASS_PANE, 3, true);
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, storeys * h + 8);
        for (int s = 0; s < storeys; s++) {
            int yb = s * h;
            storey(ctx, 0, 1, w - 1, d - 1, yb, h, f,
                    s == 0 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState(), false);
            if (s < storeys - 1) stairFlight(ctx, 1, d - 2, yb, h, Blocks.STONE_BRICK_STAIRS);
            ceilingLight(ctx, w / 2, yb + h, d / 2);
            if (s >= 1) {
                // Two flats a floor: beds on the side walls, a table between.
                BuildingKit.placeBed(ctx, 1, yb + 1, 2, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
                BuildingKit.placeBed(ctx, w - 2, yb + 1, 2, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
                BuildingKit.placeTable(ctx, w / 2, yb + 1, 3);
                BuildingKit.placeTable(ctx, w / 2 + 1, yb + 1, 3);
                BuildingKit.placeChair(ctx, w / 2 - 1, yb + 1, 3, Direction.EAST);
                BuildingKit.placeChair(ctx, w / 2 + 2, yb + 1, 3, Direction.WEST);
                ctx.set(w - 2, yb + 1, d - 3, Blocks.BOOKSHELF.defaultBlockState());
                BuildingKit.placeDeskWithChair(ctx, w - 3, yb + 1, d - 2, Direction.NORTH);
                // Front balconies on every other bay.
                for (int x = 2; x <= w - 3; x += 6) {
                    for (int bx = x; bx <= x + 1 && bx <= w - 2; bx++) {
                        ctx.set(bx, yb, 0, topSlab(Blocks.SMOOTH_STONE_SLAB));
                        ctx.set(bx, yb + 1, 0, pane(ctx, ModStreetscape.PROMENADE_RAILING.get(), Direction.Axis.X));
                    }
                }
                // Flower boxes under the windows between balconies, and an air conditioner on a side wall.
                for (int x = 5; x <= w - 3; x += 6) {
                    if (pick(ctx, 100 + s * 40 + x, 3) > 0) hang(ctx, x, yb + 1, 0, ModStreetscape.FLOWER_BOX.get(), Direction.NORTH);
                }
                if (pick(ctx, 60 + s, 2) == 0) hang(ctx, w, yb + 1, d / 2, ModStreetscape.AIR_CONDITIONER.get(), Direction.EAST);
            }
        }
        // Ground floor lobby with letter boxes and the waypoint stone.
        entrance(ctx, w / 2, 1, 0, Blocks.BIRCH_DOOR, topSlab(Blocks.SMOOTH_STONE_SLAB));
        ctx.set(w - 2, 1, 2, Blocks.CHISELED_BOOKSHELF.defaultBlockState());
        BuildingKit.placeWaypointStone(ctx, w - 2, 1, d - 3);
        int yRoof = storeys * h;
        ctx.markers.commonRoomSpot = ctx.world(w / 2, 1, d / 2);
        if (stucco) {
            for (int z = 1; z <= d - 1; z++) for (int x = 0; x < w; x++) { // attic floor and wall plate
                ctx.set(x, yRoof, z, (x == 0 || x == w - 1 || z == 1 || z == d - 1) ? f.band() : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            ceilingLight(ctx, w / 2, yRoof, d / 2);
            if (townhome) tiledGableRoof(ctx, 0, 1, w - 1, d - 1, yRoof + 1, randomRoof(ctx), wall);
            else tiledHipRoof(ctx, 0, 1, w - 1, d - 1, yRoof + 1, randomRoof(ctx));
            return;
        }
        flatRoof(ctx, 0, 1, w - 1, d - 1, yRoof, f);
        // Water tank on legs.
        int tx = w - 4, tz = d - 4;
        for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) {
            ctx.set(tx + dx, yRoof + 1, tz + dz, Blocks.SPRUCE_FENCE.defaultBlockState());
            ctx.set(tx + dx, yRoof + 2, tz + dz, Blocks.BARREL.defaultBlockState());
        }
    }

    /** Office block: 6-8 storeys of concrete fins and blue-grey glass, a lobby and a lit roof sign. */
    static void officeBlock(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int storeys = 6 + ctx.rng.nextInt(3);
        int h = 4;
        BlockState concrete = ModCity.CAST_CONCRETE.get().defaultBlockState();
        Block glass = ctx.rng.nextBoolean() ? Blocks.LIGHT_BLUE_STAINED_GLASS_PANE : Blocks.GRAY_STAINED_GLASS_PANE;
        Facade f = new Facade(Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), concrete, concrete, glass, 2, true);
        Facade lobby = new Facade(concrete, concrete, concrete, Blocks.GLASS_PANE, 3, true);
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, storeys * h + 8);
        for (int s = 0; s < storeys; s++) {
            int yb = s * h;
            storey(ctx, 0, 1, w - 1, d - 1, yb, h, s == 0 ? lobby : f, Blocks.POLISHED_ANDESITE.defaultBlockState(), s == 0);
            if (s < storeys - 1) stairFlight(ctx, 1, d - 2, yb, h, Blocks.POLISHED_ANDESITE_STAIRS);
            ceilingLight(ctx, w / 2 - 2, yb + h, d / 2);
            ceilingLight(ctx, w / 2 + 2, yb + h, d / 2);
            if (s >= 1) {
                // Open-plan desks.
                for (int x = 3; x <= w - 3; x += 3) {
                    ctx.set(x, yb + 1, 3, topSlab(Blocks.SPRUCE_SLAB));
                    ctx.set(x, yb + 1, 5, topSlab(Blocks.SPRUCE_SLAB));
                }
            }
        }
        entrance(ctx, w / 2, 1, 0, Blocks.BIRCH_DOOR, topSlab(Blocks.SMOOTH_STONE_SLAB));
        // Lobby: reception counter and planters.
        for (int x = 2; x <= w - 7; x++) ctx.set(x, 1, d / 2, topSlab(Blocks.POLISHED_ANDESITE_SLAB));
        ctx.set(1, 1, 2, Blocks.POTTED_FERN.defaultBlockState());
        ctx.set(w - 2, 1, 2, Blocks.POTTED_FERN.defaultBlockState());
        ctx.markers.workSpot = ctx.world((w - 5) / 2, 1, d / 2 + 1);
        int yRoof = storeys * h;
        flatRoof(ctx, 0, 1, w - 1, d - 1, yRoof, f);
        TransitKit.elevator(ctx, w - 5, d - 5, Direction.NORTH, floors(storeys, h), yRoof, 0, concrete);
        TransitKit.vendingMachine(ctx, w - 6, 1, d - 4, Direction.WEST, pick(ctx, 20, 3));
        // Lit name board standing on the roof, facing the street.
        for (int x = 2; x <= w - 3; x++) {
            ctx.set(x, yRoof + 1, 2, Blocks.BLACK_CONCRETE.defaultBlockState());
            ctx.set(x, yRoof + 2, 2, (x % 2 == 0 ? Blocks.SEA_LANTERN : Blocks.WHITE_CONCRETE).defaultBlockState());
            ctx.set(x, yRoof + 3, 2, Blocks.BLACK_CONCRETE.defaultBlockState());
        }
        ctx.set(w - 3, yRoof + 1, d - 3, Blocks.LIGHTNING_ROD.defaultBlockState());
        ctx.set(w - 3, yRoof + 2, d - 3, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    /** Department store: four tall floors, a full glass ground floor, a blank stone upper front with a sign band. */
    static void departmentStore(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int storeys = 4;
        int h = 5;
        int escX = w / 2 - 1, footZ = 5; // two lanes up, two down
        BlockState stone = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        Facade ground = new Facade(stone, Blocks.CUT_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState(),
                Blocks.GLASS_PANE, 4, true);
        Facade upper = new Facade(stone, Blocks.CUT_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState(),
                Blocks.GLASS_PANE, 4, false);
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, storeys * h + 8);
        for (int s = 0; s < storeys; s++) {
            int yb = s * h;
            storey(ctx, 0, 1, w - 1, d - 1, yb, h, s == 0 ? ground : upper,
                    s == 0 ? ModCity.PAVING_SLABS.get().defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState(), s == 0);
            if (s < storeys - 1) stairFlight(ctx, 1, d - 2, yb, h, Blocks.SMOOTH_SANDSTONE_STAIRS);
            for (int x = 4; x <= w - 5; x += 5) ceilingLight(ctx, x, yb + h, d / 2);
            // Display counters and shelving on each sales floor.
            for (int x = 4; x <= w - 5; x += 4) {
                if (x + 1 >= escX - 1 && x <= escX + 4) continue; // the escalators run through the middle
                ctx.set(x, yb + 1, d / 2 - 2, topSlab(Blocks.SMOOTH_QUARTZ_SLAB));
                ctx.set(x + 1, yb + 1, d / 2 - 2, Blocks.BARREL.defaultBlockState());
            }
            for (int x = 3; x <= w - 4; x++) ctx.set(x, yb + 1, d - 3, Blocks.BOOKSHELF.defaultBlockState());
        }
        entrance(ctx, w / 2, 1, 0, Blocks.BIRCH_DOOR, topSlab(Blocks.SMOOTH_SANDSTONE_SLAB));
        // Continuous canopy over the shop windows and a red sign band above the ground floor.
        for (int x = 0; x < w; x++) {
            ctx.set(x, h - 1, 0, topSlab(Blocks.SMOOTH_STONE_SLAB));
            ctx.set(x, h + 2, 1, (x == 0 || x == w - 1 ? Blocks.CUT_SANDSTONE : Blocks.RED_TERRACOTTA).defaultBlockState());
        }
        for (int x = 3; x <= w - 4; x += 2) ctx.set(x, h + 2, 0, Blocks.SEA_LANTERN.defaultBlockState());
        ctx.markers.workSpot = ctx.world(5, 1, d / 2);
        flatRoof(ctx, 0, 1, w - 1, d - 1, storeys * h, upper);
        // Escalators floor over floor, with a glass balustrade round each opening, and an elevator in the back corner.
        for (int s = 0; s < storeys - 1; s++) {
            TransitKit.escalator(ctx, escX, escX + 1, footZ, 1, s * h, h, true, null);
            TransitKit.escalator(ctx, escX + 2, escX + 3, footZ, 1, s * h, h, false, null);
        }
        for (int s = 1; s < storeys; s++) {
            for (int z = footZ + 1; z <= footZ + h; z++) {
                ctx.set(escX - 1, s * h + 1, z, pane(ctx, Blocks.GLASS_PANE, Direction.Axis.Z));
                ctx.set(escX + 4, s * h + 1, z, pane(ctx, Blocks.GLASS_PANE, Direction.Axis.Z));
            }
            if (s == storeys - 1) {
                for (int x = escX - 1; x <= escX + 4; x++) ctx.set(x, s * h + 1, footZ, pane(ctx, Blocks.GLASS_PANE, Direction.Axis.X));
            }
        }
        TransitKit.elevator(ctx, w - 5, d - 5, Direction.NORTH, floors(storeys, h), storeys * h, 0, stone);
        TransitKit.vendingMachine(ctx, w - 6, 1, d - 4, Direction.WEST, 0);
        TransitKit.vendingMachine(ctx, w - 6, 1, d - 5, Direction.WEST, 2);
    }

    /**
     * Shop row: three shop fronts under sloped striped awnings, flats with flower boxes above, and one of three tops: a
     * café terrace you can walk up to, a tiled gable roof, or a plain flat roof (§34).
     */
    static void shopRow(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int h = 4;
        BlockState brick = ctx.rng.nextBoolean() ? Blocks.BRICKS.defaultBlockState() : Blocks.MUD_BRICKS.defaultBlockState();
        Facade shops = new Facade(brick, ModCity.CAST_CONCRETE.get().defaultBlockState(), brick, Blocks.GLASS_PANE, 4, true);
        Facade flats = new Facade(brick, ModCity.CAST_CONCRETE.get().defaultBlockState(), brick, Blocks.GLASS_PANE, 2, false);
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 2 * h + 8);
        storey(ctx, 0, 1, w - 1, d - 1, 0, h, shops, Blocks.POLISHED_ANDESITE.defaultBlockState(), true);
        storey(ctx, 0, 1, w - 1, d - 1, h, h, flats, Blocks.SPRUCE_PLANKS.defaultBlockState(), false);
        stairFlight(ctx, 1, d - 2, 0, h, Blocks.SPRUCE_STAIRS);
        // Three units, the middle door at w/2; awnings in three colours.
        int unit = w / 3;
        for (int u = 0; u < 3; u++) {
            int ux0 = u * unit, ux1 = u == 2 ? w - 1 : (u + 1) * unit - 1;
            int door = u == 1 ? w / 2 : (ux0 + ux1) / 2;
            entrance(ctx, door, 1, 0, Blocks.SPRUCE_DOOR, topSlab(Blocks.SMOOTH_STONE_SLAB));
            Block a = ModStreetscape.AWNINGS.get(pick(ctx, 10 + u, ModStreetscape.AWNINGS.size())).get();
            for (int x = ux0; x <= ux1; x++) hang(ctx, x, h - 1, 0, a, Direction.NORTH);
            ctx.set((ux0 + ux1) / 2 + 1, 1, d - 3, Blocks.BARREL.defaultBlockState());
            ctx.set((ux0 + ux1) / 2 - 1, 1, 3, topSlab(Blocks.SPRUCE_SLAB));
            if (u < 2) {
                for (int z = 2; z < d - 1; z++) for (int y = 1; y < h; y++) ctx.set(ux1, y, z, brick); // party wall
            }
            BuildingKit.placeBed(ctx, ux0 + 1, h + 1, 2, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
        }
        ceilingLight(ctx, w / 2, h, d / 2);
        ceilingLight(ctx, w / 2, 2 * h, d / 2);
        ctx.markers.workSpot = ctx.world(w / 2, 1, 3);
        for (int x = 1; x < w - 1; x += 2) {
            if (pick(ctx, 100 + x, 3) == 0) hang(ctx, x, h + 1, 0, ModStreetscape.FLOWER_BOX.get(), Direction.NORTH);
        }
        hang(ctx, w, h + 1, d / 2, ModStreetscape.AIR_CONDITIONER.get(), Direction.EAST);
        if (pick(ctx, 3, 2) == 0) {
            ctx.set(w - 1, 0, 0, ModCity.PAVING_SLABS.get().defaultBlockState());
            TransitKit.vendingMachine(ctx, w - 1, 1, 0, Direction.NORTH, pick(ctx, 20, 3));
        }
        int top = pick(ctx, 4, 5);
        flatRoof(ctx, 0, 1, w - 1, d - 1, 2 * h, flats);
        if (top < 2) roofTerrace(ctx, w, d, 2 * h, h);
        else if (top < 4) tiledGableRoof(ctx, 0, 1, w - 1, d - 1, 2 * h + 1, randomRoof(ctx), brick);
    }

    /** Clinic: three white storeys with ribbon windows, an entrance canopy and a green cross sign. */
    static void clinic(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int storeys = 3;
        int h = 4;
        Facade f = new Facade(Blocks.WHITE_CONCRETE.defaultBlockState(), Blocks.SMOOTH_QUARTZ.defaultBlockState(),
                Blocks.WHITE_CONCRETE.defaultBlockState(), Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, 3, true);
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, storeys * h + 8);
        for (int s = 0; s < storeys; s++) {
            int yb = s * h;
            storey(ctx, 0, 1, w - 1, d - 1, yb, h, f, Blocks.SMOOTH_QUARTZ.defaultBlockState(), false);
            if (s < storeys - 1) stairFlight(ctx, 1, d - 2, yb, h, Blocks.QUARTZ_STAIRS);
            ceilingLight(ctx, w / 2, yb + h, d / 2);
            if (s >= 1) {
                for (int x = 2; x <= w - 3; x += 3) {
                    BuildingKit.placeBed(ctx, x, yb + 1, 2, Direction.SOUTH, Blocks.WHITE_BED);
                }
            }
        }
        entrance(ctx, w / 2, 1, 0, Blocks.BIRCH_DOOR, topSlab(Blocks.SMOOTH_QUARTZ_SLAB));
        ctx.set(w / 2 - 2, 1, 3, topSlab(Blocks.SMOOTH_QUARTZ_SLAB));
        ctx.set(w / 2 + 2, 1, 3, Blocks.BREWING_STAND.defaultBlockState());
        ctx.markers.workSpot = ctx.world(w / 2, 1, 4);
        // Green cross on the front at the top storey.
        int cy = (storeys - 1) * h + 2, cx = w / 2;
        BlockState g = Blocks.LIME_CONCRETE.defaultBlockState();
        ctx.set(cx, cy, 0, g);
        ctx.set(cx - 1, cy, 0, g);
        ctx.set(cx + 1, cy, 0, g);
        ctx.set(cx, cy + 1, 0, g);
        ctx.set(cx, cy - 1, 0, g);
        ctx.set(cx, cy, 1, Blocks.SEA_LANTERN.defaultBlockState());
        flatRoof(ctx, 0, 1, w - 1, d - 1, storeys * h, f);
    }

    /** A watertight walled pond, island pavilion, guarded boardwalk, bank trees and paved loop (§34g). */
    static void lotusPark(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth(), cx = w / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 10);
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState paving = ModCity.PAVING_SLABS.get().defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState stoneSlab = Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState board = ModStreetscape.BOARDWALK_PLANKS.get().defaultBlockState();
        BlockState boardSlab = ModStreetscape.BOARDWALK_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState postLog = Blocks.DARK_OAK_LOG.defaultBlockState();

        // Park lawn base across the whole lot.
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) ctx.set(x, 0, z, grass);

        // Paved entry apron (meets doorOutsideLocal flush) and perimeter loop path round the pond.
        for (int x = cx - 2; x <= cx + 2; x++) for (int z = 0; z <= 4; z++) ctx.set(x, 0, z, paving);
        for (int x = 3; x <= w - 4; x++) {
            for (int z = 3; z <= 4; z++) ctx.set(x, 0, z, paving);
            for (int z = d - 4; z <= d - 3; z++) ctx.set(x, 0, z, paving);
        }
        for (int z = 3; z <= d - 3; z++) {
            for (int x = 3; x <= 4; x++) ctx.set(x, 0, z, paving);
            for (int x = w - 5; x <= w - 4; x++) ctx.set(x, 0, z, paving);
        }

        // Watertight pond: continuous stone bed at y=-2..-1, stone rim at y=0 all the way round (keeping water in).
        int pondX0 = 5, pondX1 = w - 6, pondZ0 = 6, pondZ1 = d - 5;
        for (int x = pondX0; x <= pondX1; x++) for (int z = pondZ0; z <= pondZ1; z++) {
            ctx.set(x, -2, z, stone);
            ctx.set(x, -1, z, stone);
            boolean rim = x == pondX0 || x == pondX1 || z == pondZ0 || z == pondZ1;
            if (rim) {
                ctx.set(x, 0, z, stone);
                // Keep the rim open where the boardwalk and its curbs cross at z = pondZ0.
                boolean atCrossing = z == pondZ0 && x >= cx - 2 && x <= cx + 2;
                if (!atCrossing) ctx.set(x, 1, z, stoneSlab);
            } else {
                ctx.set(x, 0, z, Blocks.WATER.defaultBlockState());
                ctx.set(x, 1, z, Blocks.AIR.defaultBlockState());
                ctx.set(x, 2, z, Blocks.AIR.defaultBlockState());
            }
        }

        // Half-step rise from the paved path (y=0 -> top 1.0) onto the boardwalk (y=1 -> top 2.0).
        for (int x = cx - 1; x <= cx + 1; x++) {
            ctx.set(x, 0, 5, paving);
            ctx.set(x, 1, 5, boardSlab);
        }
        // Three-wide boardwalk crossing the open rim (z=6) and water (z=7..9) to the island pavilion (z=10).
        for (int z = 6; z <= 9; z++) {
            for (int x = cx - 2; x <= cx + 2; x++) {
                ctx.set(x, 1, z, board);
            }
        }

        // 7x7 island pavilion deck, corner posts grounded into the pond floor, and jade hip roof.
        int px0 = cx - 3, px1 = cx + 3, pz0 = 10, pz1 = 16;
        for (int x = px0; x <= px1; x++) for (int z = pz0; z <= pz1; z++) ctx.set(x, 1, z, board);
        for (int x : new int[]{px0, px1}) for (int z : new int[]{pz0, pz1}) {
            for (int y = -1; y <= 5; y++) ctx.set(x, y, z, postLog);
        }
        tiledHipRoof(ctx, px0, pz0, px1, pz1, 5, ModStreetscape.JADE_ROOF);

        // Deterministic railings on both sides of the boardwalk over water and round the pavilion (except entrance).
        java.util.Set<Long> railSet = new java.util.HashSet<>();
        java.util.Set<Long> postSet = new java.util.HashSet<>();
        for (int z = 6; z <= 9; z++) {
            railSet.add(packXZ(cx - 2, z));
            railSet.add(packXZ(cx + 2, z));
        }
        for (int x : new int[]{px0, px1}) for (int z : new int[]{pz0, pz1}) postSet.add(packXZ(x, z));
        for (int x = px0; x <= px1; x++) {
            if (!(x >= cx - 1 && x <= cx + 1) && !postSet.contains(packXZ(x, pz0))) railSet.add(packXZ(x, pz0));
            if (!postSet.contains(packXZ(x, pz1))) railSet.add(packXZ(x, pz1));
        }
        for (int z = pz0 + 1; z < pz1; z++) {
            railSet.add(packXZ(px0, z));
            railSet.add(packXZ(px1, z));
        }
        BlockState railBase = ModStreetscape.BOARDWALK_RAILING.get().defaultBlockState();
        for (long key : railSet) {
            int rx = (int) (key >> 32), rz = (int) key;
            BlockState rail = railBase;
            for (Direction localDir : Direction.Plane.HORIZONTAL) {
                long nk = packXZ(rx + localDir.getStepX(), rz + localDir.getStepZ());
                if (railSet.contains(nk) || postSet.contains(nk)) {
                    rail = rail.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(ctx.worldDir(localDir)), true);
                }
            }
            ctx.set(rx, 2, rz, rail);
        }

        // Mod lotus pads and flowering lotuses floating over open pond water.
        for (int x = pondX0 + 1; x <= pondX1 - 1; x += 2) {
            for (int z = pondZ0 + 1; z <= pondZ1 - 1; z += 2) {
                if (x >= cx - 2 && x <= cx + 2 && z <= 9) continue;
                if (x >= px0 && x <= px1 && z >= pz0 && z <= pz1) continue;
                int roll = pick(ctx, 34 + x * 13 + z * 7, 5);
                if (roll == 0) ctx.set(x, 1, z, ModNature.LOTUS_PAD.get().defaultBlockState());
                else if (roll == 1 && pick(ctx, 97 + x * 5 + z * 11, 3) == 0) {
                    ctx.set(x, 1, z, ModNature.FLOWERING_LOTUS.get().defaultBlockState());
                }
            }
        }

        // Koi in the open water (§46), each put in by the one piece of the park that holds its spot.
        if (ctx.level instanceof net.minecraft.world.level.ServerLevelAccessor level) {
            for (int i = 0; i < 6; i++) {
                int side = pick(ctx, 611 + i * 17, 2) == 0 ? pondX0 + 1 : px1 + 1, room = px0 - pondX0 - 1;
                net.minecraft.core.BlockPos p = ctx.world(side + pick(ctx, 823 + i * 29, room), 0, pondZ0 + 1 + pick(ctx, 941 + i * 31, pondZ1 - pondZ0 - 1));
                if (ctx.clip == null || ctx.clip.isInside(p)) {
                    com.projectzero.koi.KoiPondFeature.stock(level, p, net.minecraft.util.RandomSource.create(ctx.lot.variantSeed() + i));
                }
            }
        }

        // Keep the two existing leisure perches on the boardwalk (center column cx stays clear to walk through).
        cafeChair(ctx, cx - 1, 2, 8, Direction.NORTH);
        cafeChair(ctx, cx + 1, 2, 8, Direction.NORTH);
        // Two café chairs on the paved loop path round the pond, facing the water.
        cafeChair(ctx, 3, 1, 12, Direction.EAST);
        cafeChair(ctx, w - 4, 1, 12, Direction.WEST);

        // Four-high promenade lamps with lanterns on the bank.
        parkLamp(ctx, cx - 4, 2);
        parkLamp(ctx, cx + 4, 2);
        parkLamp(ctx, cx - 6, d - 2);
        parkLamp(ctx, cx + 6, d - 2);

        // Four bank trees strictly outside the pond and paved loop path.
        parkTree(ctx, 2, 2);
        parkTree(ctx, w - 3, 2);
        parkTree(ctx, 2, d - 2);
        parkTree(ctx, w - 3, d - 2);
    }

    private static long packXZ(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    private static void parkLamp(BuildingKit.BuildCtx ctx, int x, int z) {
        BlockState post = ModStreetscape.PROMENADE_LAMP_POST.get().defaultBlockState();
        for (int i = 0; i < 4; i++) {
            ctx.set(x, 1 + i, z, post.setValue(PromenadeLampPostBlock.BASE, i == 0));
        }
        ctx.set(x, 5, z, ModStreetscape.PROMENADE_LANTERN.get().defaultBlockState());
    }

    /** Small hand-built specimens use this town's palette species, keeping the park tree line local. */
    private static void parkTree(BuildingKit.BuildCtx ctx, int x, int z) {
        BlockState log = ctx.pal.treeLog();
        BlockState leaves = ctx.pal.treeLeaves();
        if (leaves.hasProperty(LeavesBlock.PERSISTENT)) leaves = leaves.setValue(LeavesBlock.PERSISTENT, true);
        for (int y = 1; y <= 4; y++) ctx.set(x, y, z, log);
        for (int y = 3; y <= 5; y++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.abs(dx) + Math.abs(dz) <= (y == 5 ? 2 : 3) && (dx != 0 || dz != 0 || y >= 5)) {
                ctx.set(x + dx, y, z + dz, leaves);
            }
        }
    }
}
