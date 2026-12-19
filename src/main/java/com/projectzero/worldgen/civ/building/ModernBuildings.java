package com.projectzero.worldgen.civ.building;

import com.projectzero.registry.ModCity;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Tier 3 mid-century city buildings (DESIGN-DOCUMENT §16j): flat-roofed blocks with floor bands, ribbon
 * windows, piers, real stairwells and lit interiors. Lot space as everywhere: x 0..w-1, the building on
 * z 1..d-1, z = 0 the front apron, the main door at (w/2, 1) to match {@link BuildingType#doorOutsideLocal}.
 */
final class ModernBuildings {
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

    private static BlockState topSlab(Block slab) {
        return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
    }

    // ------------------------------------------------------------------ buildings

    /** Apartment block: 5-6 storeys of brick or board-formed concrete flats, balconies, a roof water tank. */
    static void apartmentBlock(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int storeys = 5 + ctx.rng.nextInt(2);
        int h = 4;
        boolean brick = ctx.rng.nextBoolean();
        BlockState wall = brick ? Blocks.BRICKS.defaultBlockState() : ModCity.CAST_CONCRETE.get().defaultBlockState();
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
                        ctx.set(bx, yb + 1, 0, pane(ctx, Blocks.IRON_BARS, Direction.Axis.X));
                    }
                }
            }
        }
        // Ground floor lobby with letter boxes and the waypoint stone.
        entrance(ctx, w / 2, 1, 0, Blocks.BIRCH_DOOR, topSlab(Blocks.SMOOTH_STONE_SLAB));
        ctx.set(w - 2, 1, 2, Blocks.CHISELED_BOOKSHELF.defaultBlockState());
        BuildingKit.placeWaypointStone(ctx, w - 2, 1, d - 3);
        int yRoof = storeys * h;
        flatRoof(ctx, 0, 1, w - 1, d - 1, yRoof, f);
        // Water tank on legs.
        int tx = w - 4, tz = d - 4;
        for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) {
            ctx.set(tx + dx, yRoof + 1, tz + dz, Blocks.SPRUCE_FENCE.defaultBlockState());
            ctx.set(tx + dx, yRoof + 2, tz + dz, Blocks.BARREL.defaultBlockState());
        }
        ctx.markers.commonRoomSpot = ctx.world(w / 2, 1, d / 2);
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
        for (int x = w / 2 - 2; x <= w / 2 + 2; x++) ctx.set(x, 1, d / 2, topSlab(Blocks.POLISHED_ANDESITE_SLAB));
        ctx.set(1, 1, 2, Blocks.POTTED_FERN.defaultBlockState());
        ctx.set(w - 2, 1, 2, Blocks.POTTED_FERN.defaultBlockState());
        ctx.markers.workSpot = ctx.world(w / 2, 1, d / 2 + 1);
        int yRoof = storeys * h;
        flatRoof(ctx, 0, 1, w - 1, d - 1, yRoof, f);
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
        ctx.markers.workSpot = ctx.world(w / 2, 1, d / 2);
        flatRoof(ctx, 0, 1, w - 1, d - 1, storeys * h, upper);
    }

    /** Shop row: three shop fronts under striped awnings, flats above, one flat roof. */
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
        Block[] awnings = {Blocks.RED_WOOL, Blocks.GREEN_WOOL, Blocks.YELLOW_WOOL, Blocks.ORANGE_WOOL};
        int unit = w / 3;
        for (int u = 0; u < 3; u++) {
            int ux0 = u * unit, ux1 = u == 2 ? w - 1 : (u + 1) * unit - 1;
            int door = u == 1 ? w / 2 : (ux0 + ux1) / 2;
            entrance(ctx, door, 1, 0, Blocks.SPRUCE_DOOR, topSlab(Blocks.SMOOTH_STONE_SLAB));
            Block a = awnings[ctx.rng.nextInt(awnings.length)];
            for (int x = ux0; x <= ux1; x++) {
                ctx.set(x, h - 1, 0, ((x - ux0) % 2 == 0 ? a : Blocks.WHITE_WOOL).defaultBlockState());
            }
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
        flatRoof(ctx, 0, 1, w - 1, d - 1, 2 * h, flats);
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
}
