package com.projectzero.worldgen.civ.building;

import com.projectzero.worldgen.civ.BiomeCivPalette;
import com.projectzero.worldgen.civ.SettlementPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Per-building architectural recipes composed over {@link BuildingKit} (DESIGN-DOCUMENT.md §16a).
 *
 * <p>Every building type varies roof style, wall infill, colours, chimneys, dormers, porches, and
 * interiors from {@link SettlementPlan.BuildingLot#variantSeed()} so no two houses look stamped.
 * Each recipe carries a {@code TODO(claude-art)} marker so Claude can polish aesthetics building by building.
 */
public final class BuildingRecipes {
    private BuildingRecipes() {}

    /** Builds the lot's structure clipped to {@code clip} and returns collected beds/waypoints/work spots. */
    public static BuildingKit.LotMarkers build(LevelAccessor level, SettlementPlan.BuildingLot lot,
                                               BiomeCivPalette pal, @Nullable BoundingBox clip) {
        RandomSource rng = RandomSource.create(lot.variantSeed());
        BuildingKit.BuildCtx ctx = new BuildingKit.BuildCtx(level, lot, pal, clip, rng);

        switch (lot.type()) {
            case ASSOCIATION_OFFICE -> buildAssociationPad(ctx);
            case INN_TAVERN -> buildInnTavern(ctx);
            case MARKET_STALL -> buildMarketStall(ctx);
            case TOWNHOUSE -> buildTownhouse(ctx);
            case SHOP_HOUSE -> buildShopHouse(ctx);
            case SMITHY -> buildSmithy(ctx);
            case BAKERY -> buildBakery(ctx);
            case CARPENTER -> buildCarpenter(ctx);
            case TANNERY -> buildTannery(ctx);
            case GRANARY -> buildGranary(ctx);
            case STABLES -> buildStables(ctx);
            case SHRINE -> buildShrine(ctx);
            case WATCHTOWER -> buildWatchtower(ctx);
            case COTTAGE -> buildCottage(ctx);
            case TWO_STOREY_HOUSE -> buildTwoStoreyHouse(ctx);
            case FARMHOUSE_BARN -> buildFarmhouseBarn(ctx);
            case WATERMILL -> buildWatermill(ctx);
            case YSOLDE_COTTAGE -> buildYsoldeCottage(ctx);
            case SHABBY_SHED -> buildShabbyShed(ctx);
            case GATE_TOWER -> buildGateTower(ctx);
            case GUILD_HALL -> buildGuildHallLot(ctx);
            case TEMPLE -> buildTemple(ctx);
            case WAREHOUSE -> buildWarehouse(ctx);
            case QUAY -> buildQuay(ctx);
            case KEEP -> buildKeep(ctx);
            case CIVIC_HALL -> buildCivicHall(ctx);
            case TENEMENT -> buildTenement(ctx);
            case FISH_MARKET -> buildFishMarket(ctx);
            case TRAIN_HALT -> buildTrainHaltLot(ctx);
            case TRAIN_STATION -> buildTrainStationLot(ctx);
            case SUBWAY_ENTRANCE -> SubwayStation.build(ctx);
            case AIRPORT -> buildAirportLot(ctx);
            case APARTMENT_BLOCK -> ModernBuildings.apartmentBlock(ctx);
            case OFFICE_BLOCK -> ModernBuildings.officeBlock(ctx);
            case DEPARTMENT_STORE -> ModernBuildings.departmentStore(ctx);
            case SHOP_ROW -> ModernBuildings.shopRow(ctx);
            case CLINIC -> ModernBuildings.clinic(ctx);
        }
        ctx.finish();
        return ctx.markers;
    }

    /**
     * Prepares a stepped stone foundation pad underneath the Association Frontier Office so
     * {@link com.projectzero.association.building.AssociationBuilder} sits flush on sloped ground.
     * TODO(claude-art): polish Association entrance steps & plaza apron blending.
     */
    private static void buildAssociationPad(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 18);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, ctx.pal.foundationAlt());
    }

    /**
     * Grand Frontier Inn &amp; Tavern: 2-storey timber hall with stone hearth, bar counter, dining tables,
     * 4 upstairs bedrooms (Tavernkeep + travelers/staff), balcony overhang, and attached side stable wing.
     * TODO(claude-art): restyle inn signage, hearth stonework, gable dormer, and tavern bar trim.
     */
    private static void buildInnTavern(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        int hallW = w - 5; // East 5 blocks = attached stable lean-to
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 16);
        BuildingKit.buildFloor(ctx, 0, 1, hallW - 1, d - 1, 0, ctx.pal.floorPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, hallW - 1, d - 1, 0, 4, true, ctx.pal.wallPrimary());

        // Covered front porch
        BuildingKit.addPorch(ctx, 2, hallW - 3, 0, 0);
        BuildingKit.placeDoor(ctx, hallW / 2, 0, 1, Direction.SOUTH);

        // Windows with shutters & flower boxes
        BuildingKit.placeWindow(ctx, 2, 2, 1, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, hallW - 3, 2, 1, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, 0, 2, d / 2, Direction.WEST, true, false);
        BuildingKit.placeWindow(ctx, hallW / 2, 2, d - 1, Direction.SOUTH, true, false);

        // Jettied second storey with 4 bedrooms!
        BuildingKit.buildFloor(ctx, 0, 1, hallW - 1, d - 1, 5, ctx.pal.upperPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, hallW - 1, d - 1, 5, 4, false, ctx.pal.wallPlaster());
        BuildingKit.placeWindow(ctx, 2, 7, 1, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, hallW - 3, 7, 1, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, 0, 7, d / 2, Direction.WEST, true, false);
        BuildingKit.placeWindow(ctx, hallW - 1, 7, d / 2, Direction.EAST, true, false);

        // Pitched gable roof + dormer + brick chimney
        BuildingKit.buildGableRoof(ctx, 0, 1, hallW - 1, d - 1, 9, true, false, ctx.pal.wallPlaster());
        BuildingKit.addDormer(ctx, hallW / 2, 10, 1);
        BuildingKit.addChimney(ctx, hallW - 2, d - 2, 1, 14);

        // Ground floor interior: bar counter (west), hearth (back-east), dining tables, ladder up
        for (int lz = 3; lz <= 7; lz++) {
            ctx.set(3, 1, lz, ctx.pal.roofSlabA().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        ctx.set(1, 1, 4, Blocks.BARREL.defaultBlockState());
        ctx.set(1, 2, 4, Blocks.BARREL.defaultBlockState());
        ctx.set(1, 1, 6, Blocks.BARREL.defaultBlockState());
        ctx.markers.workSpot = ctx.world(2, 1, 5); // Tavernkeep behind the bar!

        BuildingKit.placeHearth(ctx, hallW - 2, 1, d - 2, Direction.NORTH);
        BuildingKit.placeTable(ctx, 6, 1, 5);
        BuildingKit.placeChair(ctx, 5, 1, 5, Direction.EAST);
        BuildingKit.placeChair(ctx, 7, 1, 5, Direction.WEST);
        BuildingKit.placeTable(ctx, 6, 1, 9);
        BuildingKit.placeChair(ctx, 5, 1, 9, Direction.EAST);
        BuildingKit.placeChair(ctx, 7, 1, 9, Direction.WEST);
        BuildingKit.hangLantern(ctx, hallW / 2, 4, d / 2);
        BuildingKit.hangLantern(ctx, 3, 4, 5);
        ctx.markers.commonRoomSpot = ctx.world(hallW / 2, 1, d / 2 + 1);

        // Stair/ladder to upper bedrooms
        // Against the back wall. The ladder runs up through the floor hole: a ladder that stops under the floor
        // leaves the player stuck under it.
        BuildingKit.placeInteriorLadder(ctx, 1, d - 2, 1, 5, Direction.NORTH);

        // 4 real beds upstairs (room 0 = Tavernkeep, rooms 1-3 = staff/travelers)
        BuildingKit.placeBed(ctx, 2, 6, 3, Direction.NORTH, Blocks.RED_BED);
        BuildingKit.placeBed(ctx, hallW - 3, 6, 3, Direction.NORTH, Blocks.BLUE_BED);
        BuildingKit.placeBed(ctx, 2, 6, d - 4, Direction.SOUTH, Blocks.GREEN_BED);
        BuildingKit.placeBed(ctx, hallW - 3, 6, d - 4, Direction.SOUTH, Blocks.BROWN_BED);
        BuildingKit.hangLantern(ctx, hallW / 2, 8, d / 2);
        BuildingKit.placeWaypointStone(ctx, hallW - 2, 1, 2);

        // Attached side stable wing (east side)
        int sx0 = hallW;
        int sx1 = w - 1;
        BuildingKit.buildFloor(ctx, sx0, 2, sx1, d - 2, 0, Blocks.COARSE_DIRT.defaultBlockState());
        for (int lz = 2; lz <= d - 2; lz++) {
            ctx.set(sx1, 1, lz, ctx.pal.fenceBlock().defaultBlockState());
            if (lz == 2 || lz == d - 2 || lz == d / 2) {
                for (int ly = 1; ly <= 3; ly++) ctx.set(sx1, ly, lz, ctx.pal.frameLog());
            }
        }
        for (int lx = sx0; lx <= sx1; lx++) {
            for (int lz = 2; lz <= d - 2; lz++) {
                ctx.set(lx, 4, lz, ctx.pal.roofSlabB().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            }
        }
        ctx.set(sx1 - 1, 1, d - 3, Blocks.HAY_BLOCK.defaultBlockState());
        ctx.set(sx1 - 1, 1, d - 4, Blocks.CAULDRON.defaultBlockState());
    }

    /**
     * Colourful market square stall with wool canopy, crates, barrels, and counter.
     * TODO(claude-art): restyle market stall fabric patterns and hanging wares.
     */
    private static void buildMarketStall(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 5);
        Block woolA = switch (ctx.rng.nextInt(4)) {
            case 0 -> Blocks.RED_WOOL;
            case 1 -> Blocks.BLUE_WOOL;
            case 2 -> Blocks.YELLOW_WOOL;
            default -> Blocks.GREEN_WOOL;
        };
        Block woolB = Blocks.WHITE_WOOL;

        for (int lx = 0; lx < w; lx++) {
            ctx.set(lx, 1, 1, ctx.pal.roofSlabA().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            for (int lz = 0; lz < d; lz++) {
                ctx.set(lx, 3, lz, ((lx + lz) % 2 == 0 ? woolA : woolB).defaultBlockState());
            }
        }
        for (int ly = 1; ly <= 2; ly++) {
            ctx.set(0, ly, 0, ctx.pal.fenceBlock().defaultBlockState());
            ctx.set(w - 1, ly, 0, ctx.pal.fenceBlock().defaultBlockState());
            ctx.set(0, ly, d - 1, ctx.pal.fenceBlock().defaultBlockState());
            ctx.set(w - 1, ly, d - 1, ctx.pal.fenceBlock().defaultBlockState());
        }
        ctx.set(1, 1, d - 1, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 2, 1, d - 1, Blocks.CHEST.defaultBlockState());
        ctx.set(w / 2, 2, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        ctx.markers.workSpot = ctx.world(w / 2, 1, 2);
    }

    /**
     * Prosperous two-storey townhouse framing the Market Square, with stone ground floor,
     * jettied timber-framed upper storey, steep gable roof, 2 bedrooms, and waypoint stone.
     * TODO(claude-art): restyle townhouse facade trim and roof cornice.
     */
    private static void buildTownhouse(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        boolean altRoof = ctx.rng.nextBoolean();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 15);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, ctx.pal.floorPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 0, w - 1, d - 1, 0, 4, true, ctx.pal.foundationAlt());
        BuildingKit.placeDoor(ctx, w / 2, 0, 0, Direction.SOUTH);
        BuildingKit.placeWindow(ctx, 2, 2, 0, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, w - 3, 2, 0, Direction.NORTH, true, true);

        // Upper storey with plaster + corbels
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 5, ctx.pal.upperPlanks());
        BuildingKit.buildJettyCorbels(ctx, 0, -1, w - 1, -1, 4);
        BuildingKit.buildTimberFramedStorey(ctx, 0, 0, w - 1, d - 1, 5, 4, false, ctx.pal.wallPlaster());
        BuildingKit.placeWindow(ctx, w / 2, 7, 0, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, w / 2, 7, d - 1, Direction.SOUTH, true, false);

        BuildingKit.buildGableRoof(ctx, 0, 0, w - 1, d - 1, 9, false, altRoof, ctx.pal.wallPlaster());
        BuildingKit.addChimney(ctx, w - 2, d - 2, 1, 13);

        // Interior: dining room + bookshelf + waypoint stone downstairs, 2 beds upstairs
        BuildingKit.placeTable(ctx, w / 2, 1, d / 2);
        BuildingKit.placeChair(ctx, w / 2 - 1, 1, d / 2, Direction.EAST);
        ctx.set(1, 1, d - 2, Blocks.BOOKSHELF.defaultBlockState());
        ctx.set(1, 2, d - 2, Blocks.BOOKSHELF.defaultBlockState());
        // A writing desk by the bookshelves, its chair turned to it.
        BuildingKit.placeDeskWithChair(ctx, w - 3, 1, d - 2, Direction.NORTH);
        BuildingKit.placeWaypointStone(ctx, w - 2, 1, 2);
        BuildingKit.hangLantern(ctx, w / 2, 4, d / 2);

        BuildingKit.placeInteriorLadder(ctx, 1, 2, 1, 5, Direction.EAST);
        BuildingKit.placeBed(ctx, 2, 6, d - 3, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
        BuildingKit.placeBed(ctx, w - 3, 6, d - 3, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
        BuildingKit.hangLantern(ctx, w / 2, 8, d / 2);
    }

    /**
     * Shop with an awning, display counter, hanging signboard downstairs, and living quarters above.
     * TODO(claude-art): restyle shop awning, hanging signboard, and counter wares.
     */
    private static void buildShopHouse(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 15);
        BuildingKit.buildFloor(ctx, 0, 1, w - 1, d - 1, 0, ctx.pal.floorPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, w - 1, d - 1, 0, 4, true, ctx.pal.wallPrimary());
        BuildingKit.placeDoor(ctx, 2, 0, 1, Direction.SOUTH);

        // Wide shop display window + striped wool awning
        for (int lx = 4; lx <= w - 3; lx++) {
            ctx.set(lx, 2, 1, Blocks.GLASS_PANE.defaultBlockState());
            ctx.set(lx, 1, 2, ctx.pal.roofSlabA().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        Block awning = ctx.rng.nextBoolean() ? Blocks.RED_WOOL : Blocks.BLUE_WOOL;
        for (int lx = 1; lx <= w - 2; lx++) {
            ctx.set(lx, 4, 0, (lx % 2 == 0 ? awning : Blocks.WHITE_WOOL).defaultBlockState());
        }
        ctx.set(w - 2, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Living quarters above
        BuildingKit.buildFloor(ctx, 0, 1, w - 1, d - 1, 5, ctx.pal.upperPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, w - 1, d - 1, 5, 4, false, ctx.pal.wallPlaster());
        BuildingKit.placeWindow(ctx, 3, 7, 1, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, w - 3, 7, 1, Direction.NORTH, true, true);
        BuildingKit.buildGableRoof(ctx, 0, 1, w - 1, d - 1, 9, true, ctx.rng.nextBoolean(), ctx.pal.wallPlaster());

        // Shop interior & upstairs beds
        ctx.set(w - 2, 1, d - 2, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 3, 1, d - 2, Blocks.CHEST.defaultBlockState());
        ctx.markers.workSpot = ctx.world(w / 2, 1, 3);
        BuildingKit.placeWaypointStone(ctx, 1, 1, d - 2);
        BuildingKit.hangLantern(ctx, w / 2, 4, d / 2);

        BuildingKit.placeInteriorLadder(ctx, 1, d - 3, 1, 5, Direction.EAST);
        BuildingKit.placeBed(ctx, 2, 6, 3, Direction.NORTH, BuildingKit.randomBedColor(ctx.rng));
        BuildingKit.placeBed(ctx, w - 3, 6, d - 3, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
        BuildingKit.hangLantern(ctx, w / 2, 8, d / 2);
    }

    /**
     * Frontier Smithy: open stone forge porch with blast furnace, anvil, quenching cauldron,
     * tall stone chimney, and attached smith's quarters.
     * TODO(claude-art): restyle stone forge hood, weapon rack, and smithy roof.
     */
    private static void buildSmithy(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 13);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, ctx.pal.foundationMain());

        int split = w / 2;
        // Enclosed quarters (west half)
        BuildingKit.buildTimberFramedStorey(ctx, 0, 0, split, d - 1, 0, 4, true, ctx.pal.wallPrimary());
        BuildingKit.placeDoor(ctx, split / 2, 0, 0, Direction.SOUTH);
        BuildingKit.placeWindow(ctx, 0, 2, d / 2, Direction.WEST, true, false);
        BuildingKit.placeBed(ctx, 1, 1, d - 3, Direction.SOUTH, Blocks.BROWN_BED);
        BuildingKit.hangLantern(ctx, split / 2, 4, d / 2);

        // Open forge shed (east half)
        for (int ly = 1; ly <= 4; ly++) {
            ctx.set(w - 1, ly, 0, ctx.pal.frameLog());
            ctx.set(w - 1, ly, d - 1, ctx.pal.frameLog());
        }
        for (int lx = split + 1; lx < w; lx++) {
            ctx.set(lx, 1, d - 1, ctx.pal.foundationAlt());
            ctx.set(lx, 2, d - 1, ctx.pal.foundationAlt());
            ctx.set(lx, 3, d - 1, ctx.pal.foundationAlt());
        }
        ctx.set(w - 2, 1, d - 2, Blocks.BLAST_FURNACE.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(Direction.NORTH)));
        ctx.set(w - 3, 1, d - 2, Blocks.FURNACE.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(Direction.NORTH)));
        ctx.set(split + 2, 1, d / 2, Blocks.ANVIL.defaultBlockState());
        ctx.set(w - 2, 1, 2, Blocks.WATER_CAULDRON.defaultBlockState());
        ctx.set(split + 1, 1, 2, Blocks.GRINDSTONE.defaultBlockState());
        ctx.markers.workSpot = ctx.world(split + 2, 1, d / 2 - 1);

        BuildingKit.buildGableRoof(ctx, 0, 0, w - 1, d - 1, 5, true, false, ctx.pal.foundationAlt());
        BuildingKit.addChimney(ctx, w - 2, d - 2, 2, 11);
    }

    /**
     * Frontier Bakery: warm plaster house with brick bread oven, chimney, flour barrels, and counter.
     * TODO(claude-art): restyle bakery oven dome, bread display, and warm signage.
     */
    private static void buildBakery(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 12);
        BuildingKit.buildFloor(ctx, 0, 1, w - 1, d - 1, 0, ctx.pal.floorPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, w - 1, d - 1, 0, 4, true, ctx.pal.wallPlaster());
        BuildingKit.addPorch(ctx, 2, w - 3, 0, 0);
        BuildingKit.placeDoor(ctx, w / 2, 0, 1, Direction.SOUTH);
        BuildingKit.placeWindow(ctx, 2, 2, 1, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, w - 3, 2, 1, Direction.NORTH, true, true);
        BuildingKit.buildGableRoof(ctx, 0, 1, w - 1, d - 1, 5, true, true, ctx.pal.wallPlaster());
        BuildingKit.addChimney(ctx, w - 2, d - 2, 1, 10);

        // Oven, flour barrels, display counter, baker's bed
        ctx.set(w - 2, 1, d - 2, Blocks.SMOKER.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(Direction.NORTH)));
        ctx.set(w - 3, 1, d - 2, Blocks.BRICKS.defaultBlockState());
        ctx.set(w - 3, 2, d - 2, Blocks.BRICKS.defaultBlockState());
        ctx.set(2, 1, 3, ctx.pal.roofSlabB().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        ctx.set(3, 1, 3, ctx.pal.roofSlabB().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        ctx.set(1, 1, d - 2, Blocks.HAY_BLOCK.defaultBlockState());
        ctx.set(2, 1, d - 2, Blocks.BARREL.defaultBlockState());
        BuildingKit.placeBed(ctx, 1, 1, 4, Direction.SOUTH, Blocks.WHITE_BED);
        BuildingKit.hangLantern(ctx, w / 2, 4, d / 2);
        ctx.markers.workSpot = ctx.world(w / 2, 1, 4);
    }

    /**
     * Frontier Carpenter: timber workshop with covered lumber yard, stacked logs, crafting bench, and quarters.
     * TODO(claude-art): restyle sawbench, lumber racks, and timber shed.
     */
    private static void buildCarpenter(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        int shopW = w - 4;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 11);
        BuildingKit.buildFloor(ctx, 0, 0, shopW - 1, d - 1, 0, ctx.pal.floorPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 0, shopW - 1, d - 1, 0, 4, true, ctx.pal.wallPrimary());
        BuildingKit.placeDoor(ctx, shopW / 2, 0, 0, Direction.SOUTH);
        BuildingKit.placeWindow(ctx, 2, 2, 0, Direction.NORTH, false, false);
        BuildingKit.buildGableRoof(ctx, 0, 0, shopW - 1, d - 1, 5, false, true, ctx.pal.wallPrimary());

        ctx.set(2, 1, 3, Blocks.CRAFTING_TABLE.defaultBlockState());
        ctx.set(3, 1, 3, Blocks.STONECUTTER.defaultBlockState());
        BuildingKit.placeBed(ctx, 1, 1, d - 3, Direction.SOUTH, Blocks.BROWN_BED);
        BuildingKit.hangLantern(ctx, shopW / 2, 4, d / 2);

        // Open timber yard with stacked logs & awning
        BuildingKit.buildFloor(ctx, shopW, 1, w - 1, d - 1, 0, Blocks.COARSE_DIRT.defaultBlockState());
        BlockState horizLog = BuildingKit.logAxis(ctx.pal.frameLog(), ctx.worldAxis(Direction.Axis.Z));
        for (int lz = 2; lz <= d - 2; lz++) {
            ctx.set(w - 2, 1, lz, horizLog);
            ctx.set(w - 1, 1, lz, horizLog);
            ctx.set(w - 2, 2, lz, horizLog);
        }
        ctx.markers.workSpot = ctx.world(shopW, 1, d / 2);
    }

    /**
     * Frontier Tannery: waterlogged tanning cauldrons, drying racks (fences + carpets), and workshop.
     * TODO(claude-art): restyle tanning vats and hide drying racks.
     */
    private static void buildTannery(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        int hutW = w - 4;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 10);
        BuildingKit.buildFloor(ctx, 0, 0, hutW - 1, d - 1, 0, ctx.pal.floorPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 0, hutW - 1, d - 1, 0, 4, true, ctx.pal.wallPrimary());
        BuildingKit.placeDoor(ctx, hutW / 2, 0, 0, Direction.SOUTH);
        BuildingKit.buildGableRoof(ctx, 0, 0, hutW - 1, d - 1, 5, true, false, ctx.pal.wallPrimary());
        BuildingKit.placeBed(ctx, 1, 1, d - 3, Direction.SOUTH, Blocks.BROWN_BED);
        ctx.set(hutW - 2, 1, 2, Blocks.BARREL.defaultBlockState());
        BuildingKit.hangLantern(ctx, hutW / 2, 4, d / 2);

        // Outdoor tanning yard with cauldrons & leather drying rack
        BuildingKit.buildFloor(ctx, hutW, 0, w - 1, d - 1, 0, ctx.pal.foundationMain());
        ctx.set(hutW + 1, 1, 2, Blocks.WATER_CAULDRON.defaultBlockState());
        ctx.set(hutW + 2, 1, 2, Blocks.WATER_CAULDRON.defaultBlockState());
        ctx.set(hutW + 1, 1, 5, ctx.pal.fenceBlock().defaultBlockState());
        ctx.set(hutW + 2, 1, 5, ctx.pal.fenceBlock().defaultBlockState());
        ctx.set(hutW + 1, 2, 5, Blocks.BROWN_CARPET.defaultBlockState());
        ctx.set(hutW + 2, 2, 5, Blocks.BROWN_CARPET.defaultBlockState());
        ctx.markers.workSpot = ctx.world(hutW + 1, 1, 3);
    }

    /**
     * Timber Granary &amp; Warehouse raised slightly on stone piers, packed with hay bales, barrels, and crates.
     * TODO(claude-art): restyle loading pulley beam and granary vents.
     */
    private static void buildGranary(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 13);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, ctx.pal.foundationAlt());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 0, w - 1, d - 1, 0, 5, true, ctx.pal.wallPrimary());
        BuildingKit.placeDoor(ctx, w / 2, 0, 0, Direction.SOUTH);
        BuildingKit.buildGableRoof(ctx, 0, 0, w - 1, d - 1, 6, true, true, ctx.pal.wallPrimary());

        for (int lx = 1; lx <= 3; lx++) {
            for (int lz = d - 3; lz <= d - 2; lz++) {
                ctx.set(lx, 1, lz, Blocks.HAY_BLOCK.defaultBlockState());
                if (lx < 3) ctx.set(lx, 2, lz, Blocks.HAY_BLOCK.defaultBlockState());
            }
        }
        ctx.set(w - 2, 1, 2, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 2, 2, 2, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 2, 1, 3, Blocks.CHEST.defaultBlockState());
        BuildingKit.hangLantern(ctx, w / 2, 5, d / 2);
        ctx.markers.workSpot = ctx.world(w / 2, 1, 2);
    }

    /**
     * Frontier Stables by the cart yard: 3 horse stalls, hay loft, water trough, and stablehand's bunk room.
     * TODO(claude-art): restyle stable arches, hayloft doors, and cart yard hitching rails.
     */
    private static void buildStables(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 11);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, Blocks.COARSE_DIRT.defaultBlockState());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 0, w - 1, d - 1, 0, 4, false, ctx.pal.wallPrimary());

        // Wide open front archway into stable aisle
        for (int lx = 2; lx <= w - 3; lx++) {
            ctx.set(lx, 1, 0, Blocks.AIR.defaultBlockState());
            ctx.set(lx, 2, 0, Blocks.AIR.defaultBlockState());
            ctx.set(lx, 3, 0, Blocks.AIR.defaultBlockState());
        }
        // Stall dividers along back wall
        for (int sx = 4; sx < w - 2; sx += 4) {
            for (int lz = d - 4; lz <= d - 2; lz++) {
                ctx.set(sx, 1, lz, ctx.pal.fenceBlock().defaultBlockState());
            }
        }
        ctx.set(2, 1, d - 2, Blocks.HAY_BLOCK.defaultBlockState());
        ctx.set(6, 1, d - 2, Blocks.HAY_BLOCK.defaultBlockState());
        ctx.set(w - 3, 1, 2, Blocks.WATER_CAULDRON.defaultBlockState());
        BuildingKit.placeBed(ctx, w - 2, 1, d - 3, Direction.SOUTH, Blocks.BROWN_BED);
        BuildingKit.buildGableRoof(ctx, 0, 0, w - 1, d - 1, 5, true, true, ctx.pal.wallPrimary());
        BuildingKit.hangLantern(ctx, w / 2, 4, 2);
        ctx.markers.workSpot = ctx.world(w / 2, 1, 1);
    }

    /**
     * Small Frontier Shrine set on a local rise: stepped stone plinth, open timber colonnade,
     * central lantern altar, flower beds, and a quiet alcove bed for the shrine keeper.
     * TODO(claude-art): restyle shrine sanctuary carvings, bell/lantern altar, and roofline.
     */
    private static void buildShrine(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 14);
        // Raised stone dais
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, ctx.pal.foundationAlt());
        BuildingKit.buildFloor(ctx, 1, 1, w - 2, d - 2, 1, Blocks.SMOOTH_STONE.defaultBlockState());
        // Front approach stairs
        for (int lx = w / 2 - 2; lx <= w / 2 + 2; lx++) {
            ctx.set(lx, 1, 0, BuildingKit.stair(ctx.pal.stairStepBlock(), ctx.worldDir(Direction.SOUTH), Half.BOTTOM));
        }

        // Open timber colonnade around the sanctuary + solid stone back apse
        for (int ly = 2; ly <= 6; ly++) {
            ctx.set(2, ly, 2, ctx.pal.frameLog());
            ctx.set(w - 3, ly, 2, ctx.pal.frameLog());
            ctx.set(2, ly, d - 3, ctx.pal.frameLog());
            ctx.set(w - 3, ly, d - 3, ctx.pal.frameLog());
        }
        for (int lx = 3; lx <= w - 4; lx++) {
            for (int ly = 2; ly <= 5; ly++) {
                ctx.set(lx, ly, d - 3, ctx.pal.foundationAlt());
            }
        }
        // Central altar & hanging lanterns
        int cx = w / 2, cz = d / 2;
        ctx.set(cx, 2, cz, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        ctx.set(cx, 3, cz, Blocks.LANTERN.defaultBlockState());
        // Flowers can't root in the stone dais: they stand in pots either side of the altar.
        ctx.set(cx - 1, 2, cz, BuildingKit.pottedFlower(ctx.pal.flowerA(), ctx.rng));
        ctx.set(cx + 1, 2, cz, BuildingKit.pottedFlower(ctx.pal.flowerB(), ctx.rng));
        BuildingKit.buildHipRoof(ctx, 2, 2, w - 3, d - 3, 7, false);
        // Hung right under the roof's front eave.
        BuildingKit.hangLantern(ctx, 2, 6, 1);
        BuildingKit.hangLantern(ctx, w - 3, 6, 1);
        // Quiet keeper bed tucked behind apse
        BuildingKit.placeBed(ctx, 2, 2, d - 2, Direction.EAST, Blocks.WHITE_BED);
        ctx.markers.workSpot = ctx.world(cx, 2, cz - 2);
    }

    /**
     * Timber &amp; stone Watchtower at the town's approaches: stone base, ladder shaft, crenellated
     * lookout gallery with lanterns and roof overhang.
     * TODO(claude-art): restyle watchtower battlements, banner flags, and lookout posts.
     */
    private static void buildWatchtower(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 18);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, ctx.pal.foundationAlt());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 0, w - 1, d - 1, 0, 4, true, ctx.pal.foundationMain());
        BuildingKit.placeDoor(ctx, w / 2, 0, 0, Direction.SOUTH);
        BuildingKit.placeBed(ctx, 1, 1, d - 3, Direction.SOUTH, Blocks.BLUE_BED);

        // Mid shaft (narrower by 1 on each side)
        BuildingKit.buildFloor(ctx, 1, 1, w - 2, d - 2, 5, ctx.pal.floorPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 1, 1, w - 2, d - 2, 5, 4, false, ctx.pal.wallPrimary());

        // Overhanging lookout deck at y=10
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 10, ctx.pal.upperPlanks());
        for (int lx = 0; lx < w; lx++) {
            for (int lz = 0; lz < d; lz++) {
                boolean rim = lx == 0 || lx == w - 1 || lz == 0 || lz == d - 1;
                if (!rim) continue;
                boolean corner = (lx == 0 || lx == w - 1) && (lz == 0 || lz == d - 1);
                ctx.set(lx, 11, lz, corner ? ctx.pal.frameLog() : ctx.pal.fenceBlock().defaultBlockState());
                if (corner) {
                    ctx.set(lx, 12, lz, ctx.pal.frameLog());
                    ctx.set(lx, 13, lz, ctx.pal.frameLog());
                }
            }
        }
        BuildingKit.buildHipRoof(ctx, 0, 0, w - 1, d - 1, 14, false);
        BuildingKit.hangLantern(ctx, w / 2, 13, 0);
        // The ladder climbs the inside corner of the narrower mid shaft, so its back is the shaft wall the whole way
        // up; on the ground floor a timber post stands behind it. It used to replace the shaft's corner post and
        // hang on nothing above the first floor.
        for (int ly = 1; ly <= 4; ly++) ctx.set(w - 3, ly, d - 2, ctx.pal.frameLog());
        BuildingKit.placeInteriorLadder(ctx, w - 3, d - 3, 1, 10, Direction.NORTH);
        ctx.markers.workSpot = ctx.world(w / 2, 1, -1);
    }

    /**
     * Cozy Frontier Cottage: single-storey timber-and-plaster home with varied gable/hip roof,
     * porch, shutters, flower boxes, chimney, fenced garden, 2 beds, and waypoint stone.
     * TODO(claude-art): restyle cottage gables, garden fencing, and porch trim.
     */
    private static void buildCottage(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        boolean hip = ctx.rng.nextInt(3) == 0;
        boolean altRoof = ctx.rng.nextBoolean();
        BlockState infill = ctx.rng.nextBoolean() ? ctx.pal.wallPlaster() : ctx.pal.wallPrimary();

        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 11);
        BuildingKit.buildFloor(ctx, 0, 1, w - 1, d - 1, 0, ctx.pal.floorPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, w - 1, d - 1, 0, 4, true, infill);

        BuildingKit.addPorch(ctx, 1, Math.min(w - 2, 4), 0, 0);
        BuildingKit.placeDoor(ctx, 2, 0, 1, Direction.SOUTH);
        BuildingKit.placeWindow(ctx, w - 3, 2, 1, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, 0, 2, d / 2, Direction.WEST, true, false);
        BuildingKit.placeWindow(ctx, w - 1, 2, d / 2, Direction.EAST, true, true);

        if (hip) {
            BuildingKit.buildHipRoof(ctx, 0, 1, w - 1, d - 1, 5, altRoof);
        } else {
            BuildingKit.buildGableRoof(ctx, 0, 1, w - 1, d - 1, 5, ctx.rng.nextBoolean(), altRoof, infill);
        }
        if (ctx.rng.nextInt(3) != 0) {
            BuildingKit.addChimney(ctx, w - 2, d - 2, 1, 9);
        }

        // Interior: 2 beds, table, shelves, waypoint stone, lantern
        BuildingKit.placeBed(ctx, 1, 1, d - 3, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
        if (w >= 8) {
            BuildingKit.placeBed(ctx, w - 3, 1, d - 3, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
        }
        BuildingKit.placeTable(ctx, w / 2, 1, d / 2);
        BuildingKit.placeChair(ctx, w / 2 - 1, 1, d / 2, Direction.EAST);
        ctx.set(1, 1, 2, Blocks.BARREL.defaultBlockState());
        BuildingKit.placeWaypointStone(ctx, w - 2, 1, 2);
        BuildingKit.hangLantern(ctx, w / 2, 4, d / 2);
    }

    /**
     * Prosperous Two-Storey Residential House: stone plinth downstairs, optional jettied upper
     * timber floor, dormer, chimney, side garden, 3 beds, and waypoint stone.
     * TODO(claude-art): restyle upper-floor jetty brackets, dormers, and garden beds.
     */
    private static void buildTwoStoreyHouse(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        boolean altRoof = ctx.rng.nextBoolean();
        boolean ridgeX = ctx.rng.nextBoolean();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 16);
        BuildingKit.buildFloor(ctx, 0, 1, w - 1, d - 1, 0, ctx.pal.floorPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, w - 1, d - 1, 0, 4, true, ctx.pal.wallPrimary());

        BuildingKit.addPorch(ctx, 1, w - 2, 0, 0);
        BuildingKit.placeDoor(ctx, w / 2, 0, 1, Direction.SOUTH);
        BuildingKit.placeWindow(ctx, 2, 2, 1, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, w - 3, 2, 1, Direction.NORTH, true, true);

        BuildingKit.buildFloor(ctx, 0, 1, w - 1, d - 1, 5, ctx.pal.upperPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, w - 1, d - 1, 5, 4, false, ctx.pal.wallPlaster());
        BuildingKit.placeWindow(ctx, 2, 7, 1, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, w - 3, 7, 1, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, 0, 7, d / 2, Direction.WEST, true, false);
        BuildingKit.placeWindow(ctx, w - 1, 7, d / 2, Direction.EAST, true, false);

        BuildingKit.buildGableRoof(ctx, 0, 1, w - 1, d - 1, 9, ridgeX, altRoof, ctx.pal.wallPlaster());
        if (ridgeX && w >= 9) {
            BuildingKit.addDormer(ctx, w / 2, 10, 1);
        }
        BuildingKit.addChimney(ctx, w - 2, d - 2, 1, 14);

        // Downstairs: hearth, table, shelves, 1 bed, waypoint stone
        BuildingKit.placeHearth(ctx, w - 2, 1, d - 2, Direction.NORTH);
        BuildingKit.placeTable(ctx, w / 2, 1, d / 2);
        BuildingKit.placeChair(ctx, w / 2 - 1, 1, d / 2, Direction.EAST);
        BuildingKit.placeChair(ctx, w / 2 + 1, 1, d / 2, Direction.WEST);
        ctx.set(1, 1, d - 2, Blocks.BOOKSHELF.defaultBlockState());
        BuildingKit.placeWaypointStone(ctx, 1, 1, 2);
        BuildingKit.hangLantern(ctx, w / 2, 4, d / 2);

        // Upstairs: 2-3 beds
        BuildingKit.placeInteriorLadder(ctx, 1, 3, 1, 5, Direction.EAST);
        BuildingKit.placeBed(ctx, 2, 6, d - 3, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
        BuildingKit.placeBed(ctx, w - 3, 6, d - 3, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
        if (w >= 10) {
            BuildingKit.placeBed(ctx, w - 3, 6, 3, Direction.NORTH, BuildingKit.randomBedColor(ctx.rng));
        }
        // A writing desk against the back wall between the beds.
        if (d >= 8) BuildingKit.placeDeskWithChair(ctx, w / 2, 6, d - 2, Direction.NORTH);
        BuildingKit.hangLantern(ctx, w / 2, 8, d / 2);
    }

    /**
     * Farmhouse with attached Timber Barn: living wing with beds &amp; waypoint stone + barn wing with hay &amp; tools.
     * TODO(claude-art): restyle barn double doors and hayloft gable.
     */
    private static void buildFarmhouseBarn(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        int houseW = 7;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 13);

        // Farmhouse wing (west)
        BuildingKit.buildFloor(ctx, 0, 1, houseW - 1, d - 1, 0, ctx.pal.floorPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, houseW - 1, d - 1, 0, 4, true, ctx.pal.wallPlaster());
        BuildingKit.addPorch(ctx, 1, houseW - 2, 0, 0);
        BuildingKit.placeDoor(ctx, houseW / 2, 0, 1, Direction.SOUTH);
        BuildingKit.placeWindow(ctx, 1, 2, 1, Direction.NORTH, true, true);
        BuildingKit.buildGableRoof(ctx, 0, 1, houseW - 1, d - 1, 5, true, false, ctx.pal.wallPlaster());
        BuildingKit.addChimney(ctx, 1, d - 2, 1, 10);
        BuildingKit.placeBed(ctx, 1, 1, d - 3, Direction.SOUTH, Blocks.GREEN_BED);
        BuildingKit.placeBed(ctx, houseW - 2, 1, d - 3, Direction.SOUTH, Blocks.BROWN_BED);
        BuildingKit.placeWaypointStone(ctx, houseW - 2, 1, 2);
        BuildingKit.hangLantern(ctx, houseW / 2, 4, d / 2);

        // Attached Barn wing (east)
        BuildingKit.buildFloor(ctx, houseW, 0, w - 1, d - 1, 0, Blocks.COARSE_DIRT.defaultBlockState());
        BuildingKit.buildTimberFramedStorey(ctx, houseW, 0, w - 1, d - 1, 0, 5, false, ctx.pal.wallPrimary());
        // Wide barn doorway
        for (int lx = houseW + 2; lx <= w - 3; lx++) {
            ctx.set(lx, 1, 0, Blocks.AIR.defaultBlockState());
            ctx.set(lx, 2, 0, Blocks.AIR.defaultBlockState());
            ctx.set(lx, 3, 0, Blocks.AIR.defaultBlockState());
        }
        BuildingKit.buildGableRoof(ctx, houseW, 0, w - 1, d - 1, 6, false, true, ctx.pal.wallPrimary());
        ctx.set(w - 2, 1, d - 2, Blocks.HAY_BLOCK.defaultBlockState());
        ctx.set(w - 2, 2, d - 2, Blocks.HAY_BLOCK.defaultBlockState());
        ctx.set(w - 3, 1, d - 2, Blocks.HAY_BLOCK.defaultBlockState());
        ctx.set(houseW + 1, 1, d - 2, Blocks.COMPOSTER.defaultBlockState());
        ctx.markers.workSpot = ctx.world(houseW + 2, 1, -1);
    }

    /**
     * Riverside Watermill with stone mill-race foundation, wooden paddle waterwheel on the front/water side,
     * grindstone interior, and miller's bed.
     * TODO(claude-art): restyle waterwheel spokes, millrace chute, and roof dormer.
     */
    private static void buildWatermill(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 14);
        BuildingKit.buildFloor(ctx, 0, 1, w - 1, d - 1, 0, ctx.pal.foundationAlt());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, w - 1, d - 1, 0, 4, true, ctx.pal.wallPrimary());
        BuildingKit.buildFloor(ctx, 0, 1, w - 1, d - 1, 5, ctx.pal.upperPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, w - 1, d - 1, 5, 3, false, ctx.pal.wallPlaster());
        BuildingKit.buildGableRoof(ctx, 0, 1, w - 1, d - 1, 8, true, false, ctx.pal.wallPlaster());

        BuildingKit.placeDoor(ctx, w / 2, 0, d - 1, Direction.NORTH);
        BuildingKit.placeWindow(ctx, 2, 2, d - 1, Direction.SOUTH, true, false);
        BuildingKit.placeBed(ctx, 1, 6, d - 3, Direction.SOUTH, Blocks.WHITE_BED);
        BuildingKit.placeInteriorLadder(ctx, w - 2, d - 2, 1, 5, Direction.NORTH);
        ctx.set(w / 2, 1, d / 2, Blocks.GRINDSTONE.defaultBlockState());
        ctx.set(2, 1, 2, Blocks.HAY_BLOCK.defaultBlockState());
        ctx.set(3, 1, 2, Blocks.BARREL.defaultBlockState());
        BuildingKit.hangLantern(ctx, w / 2, 4, d / 2);

        // Wooden waterwheel mounted on the front (water-facing) wall (lz = 0)
        int wx = w / 2;
        int wy = 2;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                int r2 = dx * dx + dy * dy;
                if (r2 == 0) {
                    ctx.set(wx, wy, 0, ctx.pal.frameLog());
                } else if (r2 >= 3 && r2 <= 5) {
                    ctx.set(wx + dx, wy + dy, 0, ctx.pal.fenceBlock().defaultBlockState());
                }
            }
        }
        ctx.markers.workSpot = ctx.world(w / 2, 1, d);
    }

    /**
     * Mentor Ysolde Varn's cozy weathered cottage right beside the starter sheds: front porch seat,
     * warm hearth, herb pots, bed, waypoint stone, and space for her Act III dawn drill yard.
     * TODO(claude-art): restyle Ysolde's cottage herbs, porch bench, and weathered shingles.
     */
    private static void buildYsoldeCottage(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 11);
        BuildingKit.buildFloor(ctx, 0, 1, w - 1, d - 1, 0, ctx.pal.floorPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, w - 1, d - 1, 0, 4, true, ctx.pal.wallPrimary());
        BuildingKit.addPorch(ctx, 1, w - 2, 0, 0);
        // Porch bench where Ysolde sits by day
        BuildingKit.placeChair(ctx, w / 2 - 1, 1, 0, Direction.NORTH);
        ctx.markers.porchSpot = ctx.world(w / 2, 1, 0);

        BuildingKit.placeDoor(ctx, w / 2 + 1, 0, 1, Direction.SOUTH);
        BuildingKit.placeWindow(ctx, 2, 2, 1, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, 0, 2, d / 2, Direction.WEST, true, true);
        BuildingKit.buildGableRoof(ctx, 0, 1, w - 1, d - 1, 5, true, false, ctx.pal.wallPrimary());
        BuildingKit.addChimney(ctx, w - 2, d - 2, 1, 9);

        BuildingKit.placeHearth(ctx, w - 2, 1, d - 2, Direction.NORTH);
        BuildingKit.placeBed(ctx, 1, 1, d - 3, Direction.SOUTH, Blocks.BLUE_BED);
        BuildingKit.placeTable(ctx, w / 2, 1, d / 2);
        BuildingKit.placeArmchair(ctx, w / 2 - 1, 1, d / 2, Direction.EAST);
        ctx.set(1, 1, 2, Blocks.BOOKSHELF.defaultBlockState());
        ctx.set(1, 2, 2, Blocks.POTTED_FERN.defaultBlockState());
        // Her writing desk under the front window, chair pulled up to it.
        BuildingKit.placeDeskWithChair(ctx, 2, 1, 2, Direction.SOUTH);
        BuildingKit.placeWaypointStone(ctx, w - 2, 1, 2);
        BuildingKit.hangLantern(ctx, w / 2, 4, d / 2);
    }

    /**
     * The ONLY shabby building in town: patched rough planks &amp; weathered logs, sagging uneven roof,
     * straw bed (hay bales + bed), crate, lantern, and the player's starter Waypoint Stone.
     * TODO(claude-art): restyle shabby starter shed patches, leaky roof slats, and straw bedding.
     */
    private static void buildShabbyShed(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 7);
        // Dirt + patched plank floor
        for (int lz = 0; lz < d; lz++) {
            for (int lx = 0; lx < w; lx++) {
                ctx.set(lx, 0, lz, ctx.rng.nextInt(3) == 0
                        ? Blocks.COARSE_DIRT.defaultBlockState()
                        : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        // Patched walls (mix of oak planks, spruce planks, stripped logs)
        for (int ly = 1; ly <= 3; ly++) {
            for (int lz = 0; lz < d; lz++) {
                for (int lx = 0; lx < w; lx++) {
                    boolean edge = lx == 0 || lx == w - 1 || lz == 0 || lz == d - 1;
                    if (!edge) {
                        ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                        continue;
                    }
                    boolean corner = (lx == 0 || lx == w - 1) && (lz == 0 || lz == d - 1);
                    if (corner) {
                        ctx.set(lx, ly, lz, Blocks.OAK_LOG.defaultBlockState());
                    } else {
                        int patch = ctx.rng.nextInt(4);
                        BlockState st = patch == 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState()
                                : patch == 1 ? Blocks.OAK_PLANKS.defaultBlockState()
                                : patch == 2 ? Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState()
                                : Blocks.COBBLESTONE.defaultBlockState();
                        ctx.set(lx, ly, lz, st);
                    }
                }
            }
        }
        // Door on front face + one small unglazed shutter gap
        BuildingKit.placeDoor(ctx, w / 2, 0, 0, Direction.SOUTH);
        ctx.set(0, 2, d / 2, Blocks.OAK_FENCE.defaultBlockState());

        // Sagging uneven roof (slabs dipping in the middle with a tiny weathered gap)
        for (int lz = -1; lz <= d; lz++) {
            for (int lx = -1; lx <= w; lx++) {
                boolean midSag = lx >= 1 && lx <= w - 2 && lz >= 1 && lz <= d - 2;
                int ry = midSag ? 4 : 4;
                if (lx == w - 2 && lz == d - 2) {
                    // Slight sag / patch in roof
                    ctx.set(lx, 4, lz, Blocks.OAK_TRAPDOOR.defaultBlockState());
                } else {
                    SlabType type = midSag ? SlabType.BOTTOM : SlabType.TOP;
                    Block roofB = (lx + lz) % 3 == 0 ? Blocks.OAK_SLAB : Blocks.SPRUCE_SLAB;
                    ctx.set(lx, ry, lz, roofB.defaultBlockState().setValue(SlabBlock.TYPE, type));
                }
            }
        }

        // Shabby interior: straw bed (hay + brown bed), barrel, crate, candle/lantern, starter Waypoint Stone!
        ctx.set(1, 1, d - 2, Blocks.HAY_BLOCK.defaultBlockState());
        BuildingKit.placeBed(ctx, 2, 1, d - 3, Direction.SOUTH, Blocks.BROWN_BED);
        ctx.set(w - 2, 1, d - 2, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 2, 1, 1, Blocks.CHEST.defaultBlockState());
        BuildingKit.placeWaypointStone(ctx, 1, 1, 1);
        ctx.set(w / 2, 3, d / 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    // ------------------------------------------------------------------ Tiers 2-4 Buildings (§16a)

    /**
     * Stone gatehouse straddling an entry road with an arched carriage passage, twin flanking turrets,
     * battlemented walkway, and hanging lanterns.
     * TODO(claude-art): restyle gatehouse portcullis, banners, and carved arch stonework.
     */
    private static void buildGateTower(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 16);
        int passMin = w / 2 - 2;
        int passMax = w / 2 + 2;

        // Road floor through the arch + stone bases for twin side towers
        for (int lz = 0; lz < d; lz++) {
            for (int lx = 0; lx < w; lx++) {
                boolean inPassage = lx >= passMin && lx <= passMax;
                ctx.set(lx, 0, lz, inPassage ? ctx.pal.plazaStone(ctx.rng) : ctx.pal.foundationAlt());
            }
        }
        // Flanking twin stone towers (height 11) + overhead bridge (y = 6..9)
        for (int ly = 1; ly <= 11; ly++) {
            for (int lz = 0; lz < d; lz++) {
                for (int lx = 0; lx < w; lx++) {
                    boolean inPassage = lx >= passMin && lx <= passMax;
                    if (inPassage) {
                        if (ly <= 4 || (ly == 5 && lx > passMin && lx < passMax)) {
                            ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                        } else if (ly == 5 || ly == 6) {
                            ctx.set(lx, ly, lz, ctx.pal.foundationAlt());
                        } else if (ly <= 8 && (lz == 0 || lz == d - 1)) {
                            ctx.set(lx, ly, lz, (ly == 8 && (lx & 1) == 0) ? Blocks.AIR.defaultBlockState() : ctx.pal.foundation(ctx.rng));
                        } else {
                            ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                        }
                    } else {
                        boolean wall = lx == 0 || lx == w - 1 || lz == 0 || lz == d - 1
                                || lx == passMin - 1 || lx == passMax + 1;
                        if (ly == 11) {
                            ctx.set(lx, ly, lz, (wall && ((lx + lz) & 1) == 0) ? ctx.pal.foundationAlt() : Blocks.AIR.defaultBlockState());
                        } else if (ly == 10 || ly == 6) {
                            ctx.set(lx, ly, lz, wall ? ctx.pal.foundationAlt() : ctx.pal.floorPlanks());
                        } else if (wall) {
                            boolean slit = (ly == 3 || ly == 8) && (lz == d / 2 || lx == 1 || lx == w - 2);
                            ctx.set(lx, ly, lz, slit ? Blocks.IRON_BARS.defaultBlockState() : ctx.pal.foundation(ctx.rng));
                        } else {
                            ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }
        ctx.set(w / 2, 5, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        ctx.set(w / 2, 5, d - 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        ctx.markers.workSpot = ctx.world(w / 2, 1, d / 2);
    }

    /**
     * Reserved Guild Hall lot for Tier 2+ towns: stone-curbed foundation apron, corner timber marker posts,
     * low stone border wall with wide front entrance, and a sign naming it.
     * TODO(guilds): build full Guild Hall structure once guild halls are integrated into town lots.
     * TODO(claude-art): restyle guild lot boundary markers and notice sign.
     */
    private static void buildGuildHallLot(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 8);
        for (int lz = 0; lz < d; lz++) {
            for (int lx = 0; lx < w; lx++) {
                boolean rim = lx == 0 || lx == w - 1 || lz == 0 || lz == d - 1;
                boolean gate = lz == 0 && Math.abs(lx - w / 2) <= 2;
                ctx.set(lx, 0, lz, rim ? ctx.pal.foundationAlt() : Blocks.COARSE_DIRT.defaultBlockState());
                if (rim && !gate) {
                    boolean corner = (lx == 0 || lx == w - 1) && (lz == 0 || lz == d - 1);
                    ctx.set(lx, 1, lz, corner ? ctx.pal.frameLog() : ctx.pal.chimneyWall());
                    if (corner) {
                        ctx.set(lx, 2, lz, ctx.pal.frameLog());
                        ctx.set(lx, 3, lz, Blocks.LANTERN.defaultBlockState());
                    }
                }
            }
        }
        BuildingKit.placeLabelSign(ctx, w / 2 + 3, 1, 0, Direction.NORTH, "Guild Hall Lot", "(coming soon)");
    }

    /**
     * Tier 2+ stone &amp; timber Temple on a local rise: stepped front portico with stone columns,
     * tall nave with clerestory glass windows, gable roof, altar dais, pews, and a rear bell tower.
     * TODO(claude-art): restyle temple stonework, stained glass, altar, and belfry crown.
     */
    private static void buildTemple(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 22);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, ctx.pal.foundationAlt());

        // Front portico pillars (lz = 0..3)
        for (int lx = 2; lx <= w - 3; lx += 4) {
            for (int ly = 1; ly <= 6; ly++) {
                ctx.set(lx, ly, 1, ctx.pal.foundationAlt());
            }
        }
        // Main nave walls (lz = 3..d-1, height 7)
        for (int ly = 1; ly <= 7; ly++) {
            for (int lz = 3; lz < d; lz++) {
                for (int lx = 1; lx < w - 1; lx++) {
                    boolean wallX = lx == 1 || lx == w - 2;
                    boolean wallZ = lz == 3 || lz == d - 1;
                    if (!wallX && !wallZ) {
                        ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                        continue;
                    }
                    boolean corner = wallX && wallZ;
                    boolean pilaster = (wallX && (lz - 3) % 4 == 0) || (wallZ && (lx - 1) % 4 == 0);
                    boolean window = !corner && !pilaster && ly >= 3 && ly <= 5 && ((wallX && lz % 2 == 0) || (wallZ && Math.abs(lx - w / 2) > 2));
                    if (corner || pilaster) {
                        ctx.set(lx, ly, lz, ctx.pal.foundationAlt());
                    } else if (window) {
                        ctx.set(lx, ly, lz, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE.defaultBlockState());
                    } else {
                        ctx.set(lx, ly, lz, ly <= 2 ? ctx.pal.foundation(ctx.rng) : ctx.pal.wallPlaster());
                    }
                }
            }
        }
        // Grand double entrance door
        BuildingKit.placeDoor(ctx, w / 2 - 1, 0, 3, Direction.SOUTH);
        BuildingKit.placeDoor(ctx, w / 2 + 1, 0, 3, Direction.SOUTH);
        for (int ly = 1; ly <= 3; ly++) ctx.set(w / 2, ly, 3, Blocks.AIR.defaultBlockState());

        // Pitched nave gable roof
        BuildingKit.buildGableRoof(ctx, 1, 1, w - 2, d - 1, 8, false, false, ctx.pal.wallPlaster());

        // Rear bell tower rising above the sanctum
        int tx0 = w / 2 - 2, tx1 = w / 2 + 2;
        int tz0 = d - 6, tz1 = d - 2;
        for (int ly = 8; ly <= 17; ly++) {
            for (int lz = tz0; lz <= tz1; lz++) {
                for (int lx = tx0; lx <= tx1; lx++) {
                    boolean wall = lx == tx0 || lx == tx1 || lz == tz0 || lz == tz1;
                    boolean belfryOpen = ly >= 13 && ly <= 15 && (lx == w / 2 || lz == (tz0 + tz1) / 2);
                    if (wall && !belfryOpen) {
                        ctx.set(lx, ly, lz, ctx.pal.foundationAlt());
                    } else if (!wall) {
                        ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        BuildingKit.buildHipRoof(ctx, tx0, tz0, tx1, tz1, 18, true);
        // The bell hangs from a timber headstock across the belfry instead of standing on air.
        int bz = (tz0 + tz1) / 2;
        for (int lx = tx0 + 1; lx <= tx1 - 1; lx++) {
            ctx.set(lx, 16, bz, BuildingKit.logAxis(ctx.pal.trimLog(), ctx.worldAxis(Direction.Axis.X)));
        }
        ctx.set(w / 2, 15, bz, Blocks.BELL.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT,
                        net.minecraft.world.level.block.state.properties.BellAttachType.CEILING)
                .setValue(net.minecraft.world.level.block.BellBlock.FACING, ctx.worldDir(Direction.NORTH)));

        // Interior aisle, pews & sanctum altar
        for (int lz = 5; lz <= d - 5; lz++) {
            ctx.set(w / 2, 0, lz, Blocks.CYAN_CARPET.defaultBlockState());
            if (lz % 3 == 0 && lz < d - 7) {
                for (int dx = 3; dx <= w / 2 - 2; dx++) {
                    // Rows of chairs facing the altar at the back.
                    BuildingKit.placeChair(ctx, dx, 1, lz, Direction.SOUTH);
                    BuildingKit.placeChair(ctx, w - 1 - dx, 1, lz, Direction.SOUTH);
                }
            }
        }
        for (int lx = w / 2 - 2; lx <= w / 2 + 2; lx++) {
            ctx.set(lx, 1, d - 4, ctx.pal.foundationAlt());
        }
        ctx.set(w / 2, 2, d - 4, Blocks.CANDLE.defaultBlockState());
        BuildingKit.hangLantern(ctx, w / 2, 6, d / 2);
        BuildingKit.placeBed(ctx, 3, 1, d - 3, Direction.SOUTH, Blocks.WHITE_BED);
        ctx.markers.workSpot = ctx.world(w / 2, 1, d - 6);
    }

    /**
     * Port &amp; merchant Warehouse: wide timber-and-stone storage hall with wide loading doors,
     * stacked barrels/crates/hay, loft beam, and gable roof.
     * TODO(claude-art): restyle warehouse crane beam, cargo stacks, and dockside siding.
     */
    private static void buildWarehouse(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 13);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, ctx.pal.foundationMain());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 0, w - 1, d - 1, 0, 5, true, ctx.pal.wallPrimary());
        BuildingKit.buildGableRoof(ctx, 0, 0, w - 1, d - 1, 6, true, true, ctx.pal.wallPrimary());

        // Wide 3-block loading bay doorway on front face
        for (int dx = -1; dx <= 1; dx++) {
            for (int ly = 1; ly <= 3; ly++) {
                ctx.set(w / 2 + dx, ly, 0, Blocks.AIR.defaultBlockState());
            }
        }
        BuildingKit.placeWindow(ctx, 2, 3, 0, Direction.NORTH, true, false);
        BuildingKit.placeWindow(ctx, w - 3, 3, 0, Direction.NORTH, true, false);

        // Interior cargo crates, barrels, hay & hanging lanterns
        for (int lx = 2; lx <= w - 3; lx += 3) {
            ctx.set(lx, 1, d - 2, Blocks.BARREL.defaultBlockState());
            ctx.set(lx + 1, 1, d - 2, Blocks.HAY_BLOCK.defaultBlockState());
            if (ctx.rng.nextBoolean()) ctx.set(lx, 2, d - 2, Blocks.BARREL.defaultBlockState());
        }
        ctx.set(2, 1, 2, Blocks.CHEST.defaultBlockState());
        BuildingKit.hangLantern(ctx, w / 2, 5, d / 2);
        ctx.markers.workSpot = ctx.world(w / 2, 1, 1);
    }

    /**
     * River/coastal Quay dock: stone waterfront apron stepping out onto timber pilings over water,
     * mooring bollards, cargo crates, and dockside lanterns.
     * TODO(claude-art): restyle quay stonework, mooring ropes, and crane derrick.
     */
    /**
     * Tier 3-4 Harbour Quarter Quay (DESIGN-DOCUMENT §15b): stone waterfront bulkhead grounded to seabed,
     * projecting timber pier on heavy pilings, timber-and-chain dock crane with suspended crate,
     * mooring bollards, stacked crates and barrels, and dockside lanterns.
     * TODO(claude-art): restyle quay stonework, mooring ropes, dock crane derrick, and stacked cargo models.
     */
    private static void buildQuay(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        int pierEndZ = Math.max(4, d / 2); // lz 0..pierEndZ-1 = projecting timber pier over water; lz pierEndZ..d-1 = stone quay

        // 1. Stone quay bulkhead (land half) + projecting timber pier deck (water half)
        for (int lz = 0; lz < d; lz++) {
            for (int lx = 0; lx < w; lx++) {
                for (int ly = 1; ly <= 12; ly++) {
                    ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                }
                boolean waterHalf = lz < pierEndZ;
                boolean onPier = waterHalf && lx >= 3 && lx <= w - 4;
                if (waterHalf) {
                    if (!onPier) continue;
                    boolean pierRim = lx == 3 || lx == w - 4 || lz == 0;
                    ctx.set(lx, 0, lz, pierRim ? ctx.pal.trimLog() : ctx.pal.bridgePlanks());
                    // Heavy timber pilings grounded to the seafloor every 4 blocks
                    if ((lx == 3 || lx == w - 4 || lx == w / 2) && (lz == 0 || lz == pierEndZ / 2 || lz == pierEndZ - 1)) {
                        for (int dy = -1; dy >= -14; dy--) {
                            BlockPos p = ctx.world(lx, dy, lz);
                            if (ctx.clip != null && !ctx.clip.isInside(p)) break;
                            BlockState cur = ctx.level.getBlockState(p);
                            if (!cur.canBeReplaced() && cur.getFluidState().isEmpty() && cur.isSolid()) break;
                            ctx.setWorld(p, ctx.pal.frameLog());
                        }
                    }
                } else {
                    // Coursed stone quay apron & retaining bulkhead
                    boolean seawall = lz == pierEndZ;
                    ctx.set(lx, 0, lz, seawall ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                            : ((lx + lz) % 3 == 0 ? ctx.pal.foundationAlt() : ctx.pal.foundationMain()));
                    for (int dy = -1; dy >= -10; dy--) {
                        BlockPos p = ctx.world(lx, dy, lz);
                        if (ctx.clip != null && !ctx.clip.isInside(p)) break;
                        BlockState cur = ctx.level.getBlockState(p);
                        if (!cur.canBeReplaced() && cur.getFluidState().isEmpty() && cur.isSolid()) break;
                        ctx.setWorld(p, seawall ? Blocks.STONE_BRICKS.defaultBlockState() : ctx.pal.foundationMain());
                    }
                }
            }
        }

        // 2. Mooring bollards & lanterns along pier and seawall
        ctx.set(3, 1, 0, ctx.pal.frameLog());
        ctx.set(3, 2, 0, Blocks.LANTERN.defaultBlockState());
        ctx.set(w - 4, 1, 0, ctx.pal.frameLog());
        ctx.set(w - 4, 2, 0, Blocks.LANTERN.defaultBlockState());
        for (int lx = 1; lx < w - 1; lx += 5) {
            ctx.set(lx, 1, pierEndZ, Blocks.POLISHED_ANDESITE.defaultBlockState());
            if (lx == 1 || lx >= w - 3) {
                ctx.set(lx, 2, pierEndZ, ctx.pal.fenceBlock().defaultBlockState());
                ctx.set(lx, 3, pierEndZ, Blocks.LANTERN.defaultBlockState());
            }
        }

        // 3. Timber-frame dock crane with hanging chain and suspended cargo crate (TODO(claude-art))
        int cx = 5;
        int cz = pierEndZ + 1;
        // Heavy timber mast + diagonal bracing + stone counterweight
        for (int ly = 1; ly <= 8; ly++) {
            ctx.set(cx, ly, cz, ctx.pal.frameLog());
        }
        ctx.set(cx - 1, 1, cz, Blocks.COBBLESTONE_WALL.defaultBlockState());
        ctx.set(cx + 1, 1, cz, Blocks.COBBLESTONE_WALL.defaultBlockState());
        ctx.set(cx, 1, cz + 1, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        ctx.set(cx, 2, cz + 1, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        ctx.set(cx, 2, cz - 1, ctx.pal.fenceBlock().defaultBlockState());
        // Sloped timber jib boom reaching out over the pier edge
        for (int step = 1; step <= 4; step++) {
            int boomZ = cz - step;
            int boomY = 6 + (step + 1) / 2;
            ctx.set(cx, boomY, boomZ, BuildingKit.logAxis(ctx.pal.trimLog(), ctx.worldAxis(Direction.Axis.Z)));
            if (step == 2) ctx.set(cx, boomY - 1, boomZ, ctx.pal.fenceBlock().defaultBlockState());
        }
        // Hanging iron chain + suspended wooden crate
        int tipZ = cz - 4;
        ctx.set(cx, 7, tipZ, Blocks.CHAIN.defaultBlockState());
        ctx.set(cx, 6, tipZ, Blocks.CHAIN.defaultBlockState());
        ctx.set(cx, 5, tipZ, Blocks.CHAIN.defaultBlockState());
        ctx.set(cx, 4, tipZ, Blocks.BARREL.defaultBlockState());

        // 4. Stacked crates, barrels, and cargo piles on the stone quay apron
        int cargoZ = d - 2;
        ctx.set(w - 3, 1, cargoZ, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 4, 1, cargoZ, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 3, 2, cargoZ, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 5, 1, cargoZ, Blocks.OAK_PLANKS.defaultBlockState());
        ctx.set(w - 5, 2, cargoZ, Blocks.CHEST.defaultBlockState());
        ctx.set(w - 2, 1, cargoZ - 1, Blocks.HAY_BLOCK.defaultBlockState());
        ctx.set(2, 1, cargoZ, Blocks.OAK_PLANKS.defaultBlockState());
        ctx.set(2, 2, cargoZ, Blocks.OAK_PLANKS.defaultBlockState());
        ctx.set(3, 1, cargoZ, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 5, 1, 1, Blocks.BARREL.defaultBlockState());
        ctx.markers.workSpot = ctx.world(w / 2, 1, pierEndZ + 2);
    }

    /**
     * Tier 3-4 Domed Civic Hall (21x21, DESIGN-DOCUMENT §15b): colonnaded stone facade, grand arched
     * entrance portico, tall clerestory hall, weathered green copper or dark slate dome (never blue wool)
     * crowned with a glowing lantern cupola, and council chamber interior.
     * TODO(claude-art): restyle civic portico pediment, dome cornice reliefs, and council hall interior.
     */
    private static void buildCivicHall(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        boolean weatheredCopper = ctx.rng.nextBoolean();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 32);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, Blocks.POLISHED_ANDESITE.defaultBlockState());

        // 1. Stone colonnade portico across front (lz 0..2)
        for (int lx = 2; lx <= w - 3; lx += 4) {
            // No column in front of the grand doorway (w/2 - 1 .. w/2 + 1): keep the walk-in line open.
            if (Math.abs(lx - w / 2) <= 2) continue;
            for (int ly = 1; ly <= 7; ly++) {
                ctx.set(lx, ly, 1, Blocks.STONE_BRICKS.defaultBlockState());
            }
            ctx.set(lx, 1, 1, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            ctx.set(lx, 7, 1, Blocks.POLISHED_ANDESITE.defaultBlockState());
        }
        for (int lx = 1; lx <= w - 2; lx++) {
            ctx.set(lx, 8, 0, Blocks.POLISHED_ANDESITE.defaultBlockState());
            ctx.set(lx, 8, 1, Blocks.STONE_BRICKS.defaultBlockState());
            ctx.set(lx, 8, 2, Blocks.STONE_BRICKS.defaultBlockState());
            ctx.set(lx, 9, 0, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }

        // 2. Main stone hall shell (lx 1..w-2, lz 3..d-2, height 9)
        int x0 = 1, x1 = w - 2, z0 = 3, z1 = d - 2;
        for (int ly = 1; ly <= 9; ly++) {
            for (int lz = z0; lz <= z1; lz++) {
                for (int lx = x0; lx <= x1; lx++) {
                    boolean wallX = lx == x0 || lx == x1;
                    boolean wallZ = lz == z0 || lz == z1;
                    if (!wallX && !wallZ) {
                        ctx.set(lx, ly, lz, ly == 9 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                        continue;
                    }
                    boolean corner = wallX && wallZ;
                    boolean pilaster = (wallX && (lz - z0) % 4 == 0) || (wallZ && (lx - x0) % 4 == 0);
                    boolean tallWin = !corner && !pilaster && ly >= 3 && ly <= 6
                            && ((wallX && (lz - z0) % 2 == 0) || (wallZ && Math.abs(lx - w / 2) > 2));
                    if (corner || pilaster) {
                        ctx.set(lx, ly, lz, Blocks.STONE_BRICKS.defaultBlockState());
                    } else if (ly == 9 || ly == 1) {
                        ctx.set(lx, ly, lz, Blocks.POLISHED_ANDESITE.defaultBlockState());
                    } else if (tallWin) {
                        ctx.set(lx, ly, lz, Blocks.GLASS_PANE.defaultBlockState());
                    } else {
                        ctx.set(lx, ly, lz, ctx.pal.wallPlaster());
                    }
                }
            }
        }
        // Parapet rim around the hall roof
        for (int lx = x0; lx <= x1; lx++) {
            ctx.set(lx, 10, z0, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            ctx.set(lx, 10, z1, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }
        for (int lz = z0; lz <= z1; lz++) {
            ctx.set(x0, 10, lz, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            ctx.set(x1, 10, lz, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }

        // Grand entrance doorway (open arch + flanking doors; doorOutsideLocal at (w/2, -1))
        for (int dx = -1; dx <= 1; dx++) {
            for (int ly = 1; ly <= 4; ly++) {
                ctx.set(w / 2 + dx, ly, z0, Blocks.AIR.defaultBlockState());
            }
        }
        BuildingKit.placeDoor(ctx, w / 2 - 1, 0, z0, Direction.SOUTH);
        BuildingKit.placeDoor(ctx, w / 2 + 1, 0, z0, Direction.SOUTH);
        ctx.set(w / 2, 5, z0, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        ctx.set(w / 2, 7, 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // 3. Central weathered-copper or dark-slate dome + lantern cupola
        int domeCx = w / 2;
        int domeCz = (z0 + z1) / 2;
        int domeR = Math.min(10, Math.min(w, d - 3) / 2 - 2);
        BuildingKit.buildDome(ctx, domeCx, domeCz, 9, domeR, weatheredCopper);

        // Open coffered ceiling under the dome so visitors look up into the vault!
        for (int dz = -(domeR - 2); dz <= (domeR - 2); dz++) {
            for (int dx = -(domeR - 2); dx <= (domeR - 2); dx++) {
                if (dx * dx + dz * dz <= (domeR - 2) * (domeR - 2)) {
                    ctx.set(domeCx + dx, 9, domeCz + dz, Blocks.AIR.defaultBlockState());
                }
            }
        }

        // 4. Council hall interior: checkered aisle, speaker dais, lecterns, benches, chandeliers, Waypoint Stone
        for (int lz = z0 + 1; lz < z1; lz++) {
            for (int lx = x0 + 1; lx < x1; lx++) {
                if (((lx + lz) & 1) == 0) {
                    ctx.set(lx, 0, lz, Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
        }
        for (int lx = w / 2 - 3; lx <= w / 2 + 3; lx++) {
            ctx.set(lx, 1, z1 - 3, Blocks.POLISHED_ANDESITE.defaultBlockState());
            ctx.set(lx, 1, z1 - 2, Blocks.POLISHED_ANDESITE.defaultBlockState());
        }
        ctx.set(w / 2, 2, z1 - 3, Blocks.LECTERN.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, ctx.worldDir(Direction.NORTH)));
        ctx.set(x0 + 2, 1, z1 - 2, Blocks.BOOKSHELF.defaultBlockState());
        ctx.set(x0 + 2, 2, z1 - 2, Blocks.BOOKSHELF.defaultBlockState());
        ctx.set(x1 - 2, 1, z1 - 2, Blocks.BOOKSHELF.defaultBlockState());
        ctx.set(x1 - 2, 2, z1 - 2, Blocks.BOOKSHELF.defaultBlockState());
        for (int lz = z0 + 3; lz <= z1 - 6; lz += 3) {
            // Council seats along both sides, turned toward the speaker's dais at the back.
            BuildingKit.placeChair(ctx, x0 + 3, 1, lz, Direction.SOUTH);
            BuildingKit.placeChair(ctx, x0 + 4, 1, lz, Direction.SOUTH);
            BuildingKit.placeChair(ctx, x1 - 3, 1, lz, Direction.SOUTH);
            BuildingKit.placeChair(ctx, x1 - 4, 1, lz, Direction.SOUTH);
        }
        BuildingKit.hangLantern(ctx, domeCx, 8, domeCz);
        BuildingKit.hangLantern(ctx, x0 + 3, 8, z0 + 3);
        BuildingKit.hangLantern(ctx, x1 - 3, 8, z0 + 3);
        BuildingKit.hangLantern(ctx, x0 + 3, 8, z1 - 3);
        BuildingKit.hangLantern(ctx, x1 - 3, 8, z1 - 3);
        BuildingKit.placeWaypointStone(ctx, x0 + 2, 1, z0 + 2);
        ctx.markers.workSpot = ctx.world(w / 2, 1, z1 - 4);
    }

    /**
     * Tier 3-4 Tall Tenement (4-5 storeys, DESIGN-DOCUMENT §15b): ground-floor shop front with glazed
     * display window and striped awning, 3-4 residential storeys above with string-courses and framed
     * windows, steep gable roof, chimney, interior stairwell/beds, and a projecting corner turret on
     * corner lots (district {@code "tenement_corner"}).
     * TODO(claude-art): restyle tenement shopfront signs, Juliet balconies, and corner turret masonry.
     */
    private static void buildTenement(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        int storeys = 5 + (ctx.rng.nextInt(3) == 0 ? 1 : 0); // 5 or 6 storeys (owner 2026-12-19: city scale like the reference clips)
        boolean cornerTurret = "tenement_corner".equals(ctx.lot.district());
        boolean weatheredCopperTurret = ctx.rng.nextBoolean();
        int totalWallH = storeys * 4;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, totalWallH + 14);

        // Ground floor (ly 0..4): dressed stone shop front
        BuildingKit.buildFloor(ctx, 0, 1, w - 1, d - 1, 0, ctx.pal.foundationAlt());
        BuildingKit.buildTimberFramedStorey(ctx, 0, 1, w - 1, d - 1, 0, 4, true, Blocks.STONE_BRICKS.defaultBlockState());
        BuildingKit.placeDoor(ctx, 2, 0, 1, Direction.SOUTH);

        // Wide shop display window + warm old-town striped awning (never blue wool)
        for (int lx = 4; lx <= w - 3; lx++) {
            ctx.set(lx, 2, 1, Blocks.GLASS_PANE.defaultBlockState());
            ctx.set(lx, 3, 1, Blocks.GLASS_PANE.defaultBlockState());
            ctx.set(lx, 1, 2, ctx.pal.roofSlabA().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        Block awning = switch (ctx.rng.nextInt(3)) {
            case 0 -> Blocks.RED_WOOL;
            case 1 -> Blocks.GREEN_WOOL;
            default -> Blocks.BROWN_WOOL;
        };
        for (int lx = 1; lx <= w - 2; lx++) {
            ctx.set(lx, 4, 0, (lx % 2 == 0 ? awning : Blocks.WHITE_WOOL).defaultBlockState());
        }
        ctx.set(w - 2, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // Shop counter, barrels, chests, waypoint stone
        ctx.set(w - 2, 1, d - 2, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 3, 1, d - 2, Blocks.CHEST.defaultBlockState());
        ctx.set(w - 2, 2, d - 2, Blocks.BARREL.defaultBlockState());
        BuildingKit.hangLantern(ctx, w / 2, 3, d / 2);
        BuildingKit.placeWaypointStone(ctx, 1, 1, d - 2);
        ctx.markers.workSpot = ctx.world(w / 2, 1, 3);

        // Upper residential storeys (storeys 2..4/5)
        BlockState upperInfill = ctx.rng.nextInt(3) == 0 ? Blocks.BRICKS.defaultBlockState() : ctx.pal.wallPlaster();
        for (int s = 1; s < storeys; s++) {
            int yFloor = s * 4;
            BuildingKit.buildFloor(ctx, 0, 1, w - 1, d - 1, yFloor, ctx.pal.upperPlanks());
            // Stone string-course on front facade between storeys
            for (int lx = 0; lx < w; lx++) {
                ctx.set(lx, yFloor, 1, Blocks.POLISHED_ANDESITE.defaultBlockState());
            }
            BuildingKit.buildTimberFramedStorey(ctx, 0, 1, w - 1, d - 1, yFloor, 4, false, upperInfill);

            // Front & back framed windows (with flower boxes / iron-bar Juliet balcony on floor 2)
            BuildingKit.placeWindow(ctx, 2, yFloor + 2, 1, Direction.NORTH, true, s == 1);
            if (w >= 9) {
                BuildingKit.placeWindow(ctx, w / 2, yFloor + 2, 1, Direction.NORTH, false, s == 2);
                BuildingKit.placeWindow(ctx, w - 3, yFloor + 2, 1, Direction.NORTH, true, s == 1);
            }
            if (s == 1) {
                for (int lx = 3; lx <= w - 4; lx++) {
                    ctx.set(lx, yFloor + 1, 0, Blocks.IRON_BARS.defaultBlockState());
                }
            }
            BuildingKit.placeWindow(ctx, w / 2, yFloor + 2, d - 1, Direction.SOUTH, true, false);
            BuildingKit.hangLantern(ctx, w / 2, yFloor + 3, d / 2);

            // Furnish residential rooms with beds & tables on storeys 2..4
            if (s <= 3) {
                // x = 3: the chimney rises through x = 2 at the back wall and used to wall over this bed's head.
                BuildingKit.placeBed(ctx, 3, yFloor + 1, d - 3, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
                BuildingKit.placeBed(ctx, w - 3, yFloor + 1, d - 3, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
                BuildingKit.placeTable(ctx, w / 2, yFloor + 1, d / 2);
                BuildingKit.placeChair(ctx, w / 2 - 1, yFloor + 1, d / 2, Direction.EAST);
                BuildingKit.placeChair(ctx, w / 2 + 1, yFloor + 1, d / 2, Direction.WEST);
            }
        }

        // Continuous interior ladder connecting ground floor to top residential floor
        int topFloorY = (storeys - 1) * 4;
        BuildingKit.placeInteriorLadder(ctx, 1, d - 3, 1, topFloorY, Direction.EAST);

        // Steep gable roof + front dormer + chimney
        int yRoof = storeys * 4;
        BuildingKit.buildGableRoof(ctx, 0, 1, w - 1, d - 1, yRoof, true, ctx.rng.nextBoolean(), upperInfill);
        BuildingKit.addDormer(ctx, w / 2, yRoof + 1, 1);
        BuildingKit.addChimney(ctx, 2, d - 2, 1, yRoof + 5);

        // Corner buildings get a projecting 4x4 corner turret rising above the eaves
        if (cornerTurret && w >= 9) {
            BuildingKit.buildCornerTurret(ctx, w - 4, 0, 5, yRoof, weatheredCopperTurret);
        }
    }

    /**
     * Tier 3-4 Harbour Fish Market Stall (9x6, DESIGN-DOCUMENT §15b): coastal stone apron, timber canopy
     * with striped wool roof, ice-chilled stone display counter, water tub, barrels, and crates.
     * TODO(claude-art): restyle fish display counter, hanging catch sign, and stall awning.
     */
    private static void buildFishMarket(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 6);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, ctx.pal.foundationAlt());

        // Corner timber posts & striped coastal canopy
        for (int ly = 1; ly <= 3; ly++) {
            ctx.set(0, ly, 0, ctx.pal.frameLog());
            ctx.set(w - 1, ly, 0, ctx.pal.frameLog());
            ctx.set(0, ly, d - 1, ctx.pal.frameLog());
            ctx.set(w - 1, ly, d - 1, ctx.pal.frameLog());
        }
        Block stripe = ctx.rng.nextBoolean() ? Blocks.CYAN_WOOL : Blocks.LIGHT_GRAY_WOOL;
        for (int lz = 0; lz < d; lz++) {
            for (int lx = 0; lx < w; lx++) {
                ctx.set(lx, 4, lz, ((lx + lz) % 2 == 0 ? stripe : Blocks.WHITE_WOOL).defaultBlockState());
            }
        }
        // Ice-chilled stone fish counter along the front + water cauldron + barrels & crates
        for (int lx = 1; lx <= w - 2; lx++) {
            ctx.set(lx, 1, 1, lx % 3 == 0 ? Blocks.PACKED_ICE.defaultBlockState()
                    : Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        ctx.set(1, 1, d - 2, Blocks.WATER_CAULDRON.defaultBlockState());
        ctx.set(2, 1, d - 2, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 2, 1, d - 2, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 2, 2, d - 2, Blocks.BARREL.defaultBlockState());
        ctx.set(w - 3, 1, d - 2, Blocks.CHEST.defaultBlockState());
        ctx.set(w / 2, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        ctx.set(w / 2, 3, d - 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        ctx.markers.workSpot = ctx.world(w / 2, 1, 2);
    }

    /**
     * Tier 4 Kingdom Capital Keep / Palace on high ground: four crenellated corner towers, tall stone
     * great hall with arched entrance, upper gallery, throne dais, banners, hearth, and royal beds.
     * TODO(claude-art): restyle royal keep facade, towers, heraldry, and throne hall interior.
     */
    private static void buildKeep(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 26);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, ctx.pal.foundationAlt());

        // Main keep shell (inset 2 blocks inside the 4 corner towers)
        int x0 = 2, x1 = w - 3, z0 = 2, z1 = d - 3;
        for (int ly = 1; ly <= 13; ly++) {
            for (int lz = z0; lz <= z1; lz++) {
                for (int lx = x0; lx <= x1; lx++) {
                    boolean wall = lx == x0 || lx == x1 || lz == z0 || lz == z1;
                    if (ly == 13) {
                        if (wall && ((lx + lz) & 1) == 0) ctx.set(lx, ly, lz, ctx.pal.foundationAlt());
                        else ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                    } else if (ly == 12) {
                        ctx.set(lx, ly, lz, ctx.pal.foundationAlt());
                    } else if (ly == 6 && !wall) {
                        // Upper mezzanine gallery ring
                        boolean gallery = lx <= x0 + 3 || lx >= x1 - 3 || lz >= z1 - 4;
                        ctx.set(lx, ly, lz, gallery ? ctx.pal.floorPlanks() : Blocks.AIR.defaultBlockState());
                    } else if (wall) {
                        boolean tallWin = (ly >= 3 && ly <= 5 || ly >= 8 && ly <= 10)
                                && ((lx == x0 || lx == x1) && (lz - z0) % 4 == 2
                                || (lz == z0 || lz == z1) && (lx - x0) % 4 == 2 && Math.abs(lx - w / 2) > 2);
                        ctx.set(lx, ly, lz, tallWin ? Blocks.GLASS_PANE.defaultBlockState() : ctx.pal.foundation(ctx.rng));
                    } else {
                        ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        // Grand front entrance arch
        for (int dx = -2; dx <= 2; dx++) {
            for (int ly = 1; ly <= 4; ly++) {
                if (ly == 4 && Math.abs(dx) == 2) continue;
                ctx.set(w / 2 + dx, ly, z0, Blocks.AIR.defaultBlockState());
            }
        }
        // Four corner crenellated towers rising to ly = 18
        int[][] corners = {{0, 0}, {w - 6, 0}, {0, d - 6}, {w - 6, d - 6}};
        for (int[] c : corners) {
            int cx0 = c[0], cz0 = c[1], cx1 = cx0 + 5, cz1 = cz0 + 5;
            for (int ly = 1; ly <= 18; ly++) {
                for (int lz = cz0; lz <= cz1; lz++) {
                    for (int lx = cx0; lx <= cx1; lx++) {
                        boolean wall = lx == cx0 || lx == cx1 || lz == cz0 || lz == cz1;
                        if (ly == 18) {
                            ctx.set(lx, ly, lz, (wall && ((lx + lz) & 1) == 0) ? ctx.pal.foundationAlt() : Blocks.AIR.defaultBlockState());
                        } else if (ly == 17 || ly == 11 || ly == 6) {
                            ctx.set(lx, ly, lz, wall ? ctx.pal.foundationAlt() : ctx.pal.floorPlanks());
                        } else if (wall) {
                            ctx.set(lx, ly, lz, ctx.pal.foundation(ctx.rng));
                        } else {
                            ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
            BuildingKit.buildHipRoof(ctx, cx0, cz0, cx1, cz1, 18, true);
        }

        // Great Hall runner, hearth, throne dais, banners & upstairs royal beds
        for (int lz = z0 + 1; lz <= z1 - 3; lz++) {
            ctx.set(w / 2, 0, lz, Blocks.RED_CARPET.defaultBlockState());
            ctx.set(w / 2 - 1, 0, lz, Blocks.RED_CARPET.defaultBlockState());
            ctx.set(w / 2 + 1, 0, lz, Blocks.RED_CARPET.defaultBlockState());
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 0; dz++) {
                ctx.set(w / 2 + dx, 1, z1 - 3 + dz, ctx.pal.foundationAlt());
            }
        }
        // The throne looks down the hall toward the entrance.
        BuildingKit.placeArmchair(ctx, w / 2, 2, z1 - 4, Direction.NORTH);
        BuildingKit.hangLantern(ctx, w / 2, 11, d / 2);
        BuildingKit.hangLantern(ctx, w / 2 - 4, 11, d / 2);
        BuildingKit.hangLantern(ctx, w / 2 + 4, 11, d / 2);
        BuildingKit.placeWaypointStone(ctx, x0 + 2, 1, z0 + 2);
        // Royal beds on the side galleries, clear of the corner towers (they used to sit inside the tower walls).
        BuildingKit.placeBed(ctx, x0 + 2, 7, z1 - 6, Direction.NORTH, Blocks.RED_BED);
        BuildingKit.placeBed(ctx, x1 - 2, 7, z1 - 6, Direction.NORTH, Blocks.BLUE_BED);
        BuildingKit.placeBed(ctx, x0 + 2, 7, z0 + 5, Direction.SOUTH, Blocks.WHITE_BED);
        BuildingKit.placeBed(ctx, x1 - 2, 7, z0 + 5, Direction.SOUTH, Blocks.WHITE_BED);
        ctx.markers.workSpot = ctx.world(w / 2, 1, z0 + 4);
    }

    // ------------------------------------------------------------------ Reserved Transport Lots (§16f, §16i)

    /**
     * Tier 1 Train Halt (11×7): stone platform, ticket window booth, guarded iron gate in a 2-high
     * fence line separating town side from platform, short rail stretch, and a parked block-built
     * carriage with 8 window-facing seats (§16f).
     * TODO(claude-art): restyle halt shelter, carriage trim, and signage.
     */
    private static void buildTrainHaltLot(BuildingKit.BuildCtx ctx) {
        com.projectzero.transport.StationTemplate tpl =
                com.projectzero.transport.StationTemplate.forLot(false, ctx.lot.width(), ctx.lot.depth());
        if (tpl != null) {
            tpl.build(ctx);
            return;
        }
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 7);

        // 1. Town apron (lz 0..2), stone platform (lz 3), and gravel ballast (lz 4..6)
        for (int lz = 0; lz < d; lz++) {
            for (int lx = 0; lx < w; lx++) {
                BlockState floor = lz <= 2 ? ctx.pal.plazaStone(ctx.rng)
                        : (lz == 3 ? ctx.pal.foundationAlt() : Blocks.GRAVEL.defaultBlockState());
                ctx.set(lx, 0, lz, floor);
                for (int ly = 1; ly <= 5; ly++) {
                    ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                }
            }
        }

        // 2. Ticket booth on left (lx 1..3, lz 1..2; Ticket Master stands at (2, 1, 2))
        for (int ly = 1; ly <= 3; ly++) {
            ctx.set(1, ly, 1, ctx.pal.frameLog());
            ctx.set(3, ly, 1, ctx.pal.frameLog());
            ctx.set(1, ly, 2, ctx.pal.wallPrimary());
            ctx.set(3, ly, 2, ctx.pal.wallPrimary());
        }
        ctx.set(2, 1, 1, ctx.pal.roofSlabB().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        ctx.set(2, 3, 1, ctx.pal.trimLog());
        ctx.set(2, 3, 2, ctx.pal.trimLog());

        // 3. Fence/bar barrier along lz = 2 separating town side from platform, with guarded IRON_DOOR at (5, 1..2, 2)
        for (int lx = 0; lx < w; lx++) {
            if (lx >= 1 && lx <= 3) continue; // ticket booth
            if (lx == 5) {
                Direction doorFace = ctx.worldDir(Direction.SOUTH);
                ctx.set(lx, 1, 2, Blocks.IRON_DOOR.defaultBlockState()
                        .setValue(DoorBlock.FACING, doorFace)
                        .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                        .setValue(DoorBlock.OPEN, false));
                ctx.set(lx, 2, 2, Blocks.IRON_DOOR.defaultBlockState()
                        .setValue(DoorBlock.FACING, doorFace)
                        .setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER)
                        .setValue(DoorBlock.OPEN, false));
                ctx.set(lx, 3, 2, ctx.pal.trimLog());
                continue;
            }
            ctx.set(lx, 1, 2, ctx.pal.fenceBlock().defaultBlockState());
            ctx.set(lx, 2, 2, Blocks.IRON_BARS.defaultBlockState());
            ctx.set(lx, 3, 2, Blocks.IRON_BARS.defaultBlockState());
        }

        // 4. Platform canopy overhead (lz 1..3, ly 4) + lanterns
        for (int lx = 0; lx < w; lx++) {
            if (lx == 0 || lx == w - 1) {
                for (int ly = 1; ly <= 3; ly++) ctx.set(lx, ly, 3, ctx.pal.frameLog());
            }
            for (int lz = 1; lz <= 3; lz++) {
                ctx.set(lx, 4, lz, ctx.pal.roofSlabA().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            }
        }
        ctx.set(5, 3, 3, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        ctx.set(2, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        BuildingKit.placeLabelSign(ctx, 4, 1, 0, Direction.NORTH, "Train Halt", "Tickets");

        // 5. Short track along lz = 5 + parked block-built carriage (lx 1..9, lz 4..6) with 8 seats
        net.minecraft.world.level.block.state.properties.RailShape railShape =
                ctx.worldAxis(Direction.Axis.X) == Direction.Axis.X
                        ? net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST
                        : net.minecraft.world.level.block.state.properties.RailShape.NORTH_SOUTH;
        ctx.set(0, 1, 5, Blocks.RAIL.defaultBlockState().setValue(net.minecraft.world.level.block.RailBlock.SHAPE, railShape));
        ctx.set(w - 1, 1, 5, Blocks.RAIL.defaultBlockState().setValue(net.minecraft.world.level.block.RailBlock.SHAPE, railShape));

        BlockState body = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState wheel = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState roof = Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState glass = Blocks.GLASS_PANE.defaultBlockState();

        for (int lx = 1; lx <= w - 2; lx++) {
            // Carriage floor at ly = 0; wheels on ends
            for (int lz = 4; lz <= 6; lz++) {
                boolean isWheel = (lx == 1 || lx == w - 2) && (lz == 4 || lz == 6);
                ctx.set(lx, 0, lz, isWheel ? wheel : body);
            }
            // Platform-side wall (lz = 4) with open doorway at lx = 5
            if (lx != 5) {
                ctx.set(lx, 1, 4, body);
                ctx.set(lx, 2, 4, glass);
            }
            ctx.set(lx, 3, 4, body);

            // Outer window wall (lz = 6)
            ctx.set(lx, 1, 6, body);
            ctx.set(lx, 2, 6, glass);
            ctx.set(lx, 3, 6, body);

            // Roof at ly = 4
            for (int lz = 4; lz <= 6; lz++) {
                ctx.set(lx, 4, lz, roof);
            }
        }
        // End bulkheads at lx = 0 and lx = w - 1 above the rails (ly 2..3)
        for (int lz = 4; lz <= 6; lz++) {
            for (int ly = 2; ly <= 3; ly++) {
                ctx.set(0, ly, lz, body);
                ctx.set(w - 1, ly, lz, body);
            }
        }
        ctx.set(5, 3, 5, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // 8 window-facing seats (TrainStationLayout.HALT_SEAT_XS) along lz = 5 facing SOUTH toward lz = 6 windows
        BlockState haltSeat = Blocks.SPRUCE_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, ctx.worldDir(Direction.NORTH))
                .setValue(StairBlock.HALF, Half.BOTTOM);
        for (int sx : com.projectzero.transport.TrainStationLayout.HALT_SEAT_XS) {
            ctx.set(sx, 1, 5, haltSeat);
        }
    }

    /**
     * Tier 2–4 Train Station (21×13): town concourse, ticket office, guarded iron gate in a barrier
     * wall separating concourse from covered platform, rail track, and a full parked block-built
     * carriage with 16 window-facing seats (§16f).
     * Legacy layout, kept for 21x13 lots generated before the station rework.
     */
    private static void buildTrainStationLot(BuildingKit.BuildCtx ctx) {
        com.projectzero.transport.StationTemplate tpl =
                com.projectzero.transport.StationTemplate.forLot(true, ctx.lot.width(), ctx.lot.depth());
        if (tpl != null) {
            tpl.build(ctx);   // old film-era (Tier 2) or modern (Tier 3-4) look, tools/worldgen/stations.py
            return;
        }
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 9);

        // 1. Concourse (lz 0..4), platform (lz 5..7), gravel ballast (lz 8..12)
        for (int lz = 0; lz < d; lz++) {
            for (int lx = 0; lx < w; lx++) {
                BlockState floor = lz <= 4 ? ctx.pal.plazaStone(ctx.rng)
                        : (lz <= 7 ? ctx.pal.foundationAlt() : Blocks.GRAVEL.defaultBlockState());
                ctx.set(lx, 0, lz, floor);
                for (int ly = 1; ly <= 6; ly++) {
                    ctx.set(lx, ly, lz, Blocks.AIR.defaultBlockState());
                }
            }
        }

        // 2. Low perimeter walls on concourse sides (open entrance archway lx 8..12 on lz = 0)
        for (int lx = 0; lx < w; lx++) {
            if (lx < 8 || lx > 12) {
                ctx.set(lx, 1, 0, ctx.pal.chimneyWall());
            }
        }
        for (int lz = 0; lz <= 7; lz++) {
            ctx.set(0, 1, lz, ctx.pal.foundationAlt());
            ctx.set(0, 2, lz, Blocks.IRON_BARS.defaultBlockState());
            ctx.set(0, 3, lz, Blocks.IRON_BARS.defaultBlockState());
            ctx.set(w - 1, 1, lz, ctx.pal.foundationAlt());
            ctx.set(w - 1, 2, lz, Blocks.IRON_BARS.defaultBlockState());
            ctx.set(w - 1, 3, lz, Blocks.IRON_BARS.defaultBlockState());
        }

        // 3. Ticket office booth (lx 2..6, lz 2..4; Ticket Master stands at (4, 1, 3))
        for (int ly = 1; ly <= 4; ly++) {
            ctx.set(2, ly, 2, ctx.pal.frameLog());
            ctx.set(6, ly, 2, ctx.pal.frameLog());
            ctx.set(2, ly, 3, ctx.pal.wallPrimary());
            ctx.set(6, ly, 3, ctx.pal.wallPrimary());
        }
        for (int lx = 3; lx <= 5; lx++) {
            ctx.set(lx, 1, 2, ctx.pal.roofSlabB().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            if (lx != 4) ctx.set(lx, 2, 2, Blocks.GLASS_PANE.defaultBlockState());
            ctx.set(lx, 3, 2, ctx.pal.trimLog());
            ctx.set(lx, 4, 2, ctx.pal.wallPrimary());
        }

        // 4. Barrier wall along lz = 4 separating concourse from platform, with guarded IRON_DOOR at (10, 1..2, 4)
        for (int lx = 1; lx < w - 1; lx++) {
            if (lx == 10) {
                Direction doorFace = ctx.worldDir(Direction.SOUTH);
                ctx.set(lx, 1, 4, Blocks.IRON_DOOR.defaultBlockState()
                        .setValue(DoorBlock.FACING, doorFace)
                        .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                        .setValue(DoorBlock.OPEN, false));
                ctx.set(lx, 2, 4, Blocks.IRON_DOOR.defaultBlockState()
                        .setValue(DoorBlock.FACING, doorFace)
                        .setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER)
                        .setValue(DoorBlock.OPEN, false));
                ctx.set(lx, 3, 4, ctx.pal.foundationAlt());
                ctx.set(lx, 4, 4, ctx.pal.foundationAlt());
                continue;
            }
            ctx.set(lx, 1, 4, ctx.pal.foundationAlt());
            ctx.set(lx, 2, 4, Blocks.IRON_BARS.defaultBlockState());
            ctx.set(lx, 3, 4, Blocks.IRON_BARS.defaultBlockState());
            ctx.set(lx, 4, 4, ctx.pal.foundationAlt());
        }

        // 5. Platform canopy roof (lz 2..7, ly 5) + pillars & hanging lanterns
        for (int lx = 0; lx < w; lx++) {
            if (lx == 0 || lx == w - 1 || lx == 7 || lx == 13) {
                for (int ly = 1; ly <= 4; ly++) ctx.set(lx, ly, 7, ctx.pal.frameLog());
            }
            for (int lz = 2; lz <= 7; lz++) {
                ctx.set(lx, 5, lz, ctx.pal.roofSlabA().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            }
        }
        ctx.set(6, 4, 6, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        ctx.set(10, 4, 6, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        ctx.set(14, 4, 6, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        ctx.set(10, 4, 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        BuildingKit.placeLabelSign(ctx, 7, 1, 0, Direction.NORTH, "Rail Station", "Tickets");

        // 6. Track bed along lz = 10 + full parked carriage (lx 2..18, lz 8..12) with 16 seats
        net.minecraft.world.level.block.state.properties.RailShape railShape =
                ctx.worldAxis(Direction.Axis.X) == Direction.Axis.X
                        ? net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST
                        : net.minecraft.world.level.block.state.properties.RailShape.NORTH_SOUTH;
        for (int lx : new int[]{0, 1, w - 2, w - 1}) {
            ctx.set(lx, 1, 10, Blocks.RAIL.defaultBlockState().setValue(net.minecraft.world.level.block.RailBlock.SHAPE, railShape));
        }

        BlockState body = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState trim = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState wheel = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState roof = Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState glass = Blocks.GLASS_PANE.defaultBlockState();

        for (int lx = 2; lx <= w - 3; lx++) {
            // Undercarriage wheels at ly = 0, carriage floor at ly = 1
            for (int lz = 8; lz <= 12; lz++) {
                boolean isWheel = (lx == 3 || lx == 4 || lx == w - 5 || lx == w - 4) && (lz == 8 || lz == 12);
                if (isWheel) ctx.set(lx, 0, lz, wheel);
                ctx.set(lx, 1, lz, (lz == 10) ? trim : body);
            }
            boolean endWall = (lx == 2 || lx == w - 3);
            if (endWall) {
                for (int lz = 8; lz <= 12; lz++) {
                    ctx.set(lx, 2, lz, body);
                    ctx.set(lx, 3, lz, lz == 10 ? glass : body);
                    ctx.set(lx, 4, lz, body);
                }
            } else {
                // Platform-side wall (lz = 8) with twin boarding doorways at lx = 6 and lx = 14
                boolean doorway = (lx == 6 || lx == 14);
                if (!doorway) {
                    ctx.set(lx, 2, 8, body);
                    ctx.set(lx, 3, 8, glass);
                }
                ctx.set(lx, 4, 8, body);

                // Outer window wall (lz = 12)
                ctx.set(lx, 2, 12, body);
                ctx.set(lx, 3, 12, glass);
                ctx.set(lx, 4, 12, body);
            }
            // Carriage roof at ly = 5
            for (int lz = 8; lz <= 12; lz++) {
                ctx.set(lx, 5, lz, roof);
            }
        }
        // Boarding step slabs right at the doorways on platform edge
        ctx.set(6, 1, 8, Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        ctx.set(14, 1, 8, Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        ctx.set(6, 4, 10, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        ctx.set(10, 4, 10, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        ctx.set(14, 4, 10, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // 16 window-facing seats (8 on lz = 9 facing NORTH, 8 on lz = 11 facing SOUTH)
        BlockState northRowSeat = Blocks.SPRUCE_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, ctx.worldDir(Direction.SOUTH))
                .setValue(StairBlock.HALF, Half.BOTTOM);
        BlockState southRowSeat = Blocks.SPRUCE_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, ctx.worldDir(Direction.NORTH))
                .setValue(StairBlock.HALF, Half.BOTTOM);
        for (int sx : com.projectzero.transport.TrainStationLayout.STATION_SEAT_XS) {
            ctx.set(sx, 2, 9, northRowSeat);
            ctx.set(sx, 2, 11, southRowSeat);
        }
    }

    /**
     * Tier 3–4 reserved Subway Entrance lot: compact stone vestibule hood and descending stub stairs
     * (no tracks, no trains, no ticket logic, no NPCs).
     * TODO(transport): connect to underground subway line when §16f subways are built.
     * TODO(claude-art): restyle subway entrance hood and tile trim.
     */
    private static void buildSubwayEntranceLot(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 7);
        BuildingKit.buildFloor(ctx, 0, 0, w - 1, d - 1, 0, ctx.pal.foundationAlt());
        for (int lz = 1; lz < d; lz++) {
            for (int lx = 1; lx < w - 1; lx++) {
                boolean rim = lx == 1 || lx == w - 2 || lz == d - 1;
                if (rim) {
                    ctx.set(lx, 1, lz, ctx.pal.chimneyWall());
                    if ((lx == 1 || lx == w - 2) && (lz == 1 || lz == d - 1)) {
                        ctx.set(lx, 2, lz, ctx.pal.foundationAlt());
                        ctx.set(lx, 3, lz, ctx.pal.foundationAlt());
                    }
                }
                ctx.set(lx, 4, lz, ctx.pal.roofSlabB().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            }
        }
        ctx.set(w / 2, 3, d / 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        BuildingKit.placeLabelSign(ctx, w / 2, 1, 0, Direction.NORTH, "Subway Entrance", "(coming soon)");
    }

    /**
     * Tier 4 ONLY reserved Airport Field outside the walls (~160x48 or 120x40): fenced, graded gravel/stone
     * runway strip with threshold markings and a sign (no planes, no NPCs, no stamped vertical pad).
     * TODO(transport): replace placeholder strip with real airport &amp; planes when §16f air travel is built.
     * TODO(claude-art): restyle runway markers, windsock, and terminal apron.
     */
    private static void buildAirportLot(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width();
        int d = ctx.lot.depth();
        // Graded terrain-conforming runway strip: gently place gravel/stone surface with <= 3-block fill + banked edges
        for (int lz = 0; lz < d; lz++) {
            for (int lx = 0; lx < w; lx++) {
                BlockPos base = ctx.world(lx, 0, lz);
                if (ctx.clip != null && !ctx.clip.isInside(base.getX(), base.getY(), base.getZ())) continue;

                for (int ly = 1; ly <= 10; ly++) {
                    BlockPos up = base.above(ly);
                    if (ctx.clip != null && !ctx.clip.isInside(up)) continue;
                    BlockState cur = ctx.level.getBlockState(up);
                    if (!cur.isAir()) ctx.setWorld(up, Blocks.AIR.defaultBlockState());
                }

                boolean fence = lx == 0 || lx == w - 1 || lz == 0 || lz == d - 1;
                boolean gate = lz == 0 && Math.abs(lx - w / 2) <= 3;
                boolean centerStrip = Math.abs(lz - d / 2) <= 8;
                boolean centerDash = (lz == d / 2) && (lx >= 6 && lx <= w - 7) && ((lx / 6) % 2 == 0);
                boolean threshold = (lx == 4 || lx == w - 5) && centerStrip && (lz % 2 == 0);

                BlockState surface;
                if (centerDash || threshold) surface = Blocks.WHITE_CONCRETE.defaultBlockState();
                else if (centerStrip) surface = Blocks.GRAVEL.defaultBlockState();
                else if (fence) surface = ctx.pal.foundationMain();
                else surface = Blocks.GRASS_BLOCK.defaultBlockState();

                ctx.setWorld(base, surface);
                // Short earth fill under surface so nothing floats (SettlementGrading smooths the outer ring)
                for (int dy = -1; dy >= -4; dy--) {
                    BlockPos down = base.offset(0, dy, 0);
                    if (ctx.clip != null && !ctx.clip.isInside(down)) break;
                    BlockState cur = ctx.level.getBlockState(down);
                    if (!cur.canBeReplaced() && cur.getFluidState().isEmpty() && cur.isSolid()) break;
                    ctx.setWorld(down, Blocks.DIRT.defaultBlockState());
                }
                if (fence && !gate) {
                    ctx.setWorld(base.above(), ctx.pal.fenceBlock().defaultBlockState());
                    if ((lx % 16 == 0 || lz % 16 == 0)) {
                        ctx.setWorld(base.above(2), Blocks.LANTERN.defaultBlockState());
                    }
                }
            }
        }
        BuildingKit.placeLabelSign(ctx, w / 2 + 4, 1, 0, Direction.NORTH, "Airport Field", "(coming soon)");
    }
}
