package com.projectzero.worldgen.civ.building;

import com.projectzero.worldgen.civ.BiomeCivPalette;
import com.projectzero.worldgen.civ.SettlementPlan;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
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
        }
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
        BuildingKit.placeInteriorLadder(ctx, 1, d - 2, 1, 5, Direction.SOUTH);
        ctx.set(1, 5, d - 2, Blocks.AIR.defaultBlockState());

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
        BuildingKit.placeWaypointStone(ctx, w - 2, 1, 2);
        BuildingKit.hangLantern(ctx, w / 2, 4, d / 2);

        BuildingKit.placeInteriorLadder(ctx, 1, 2, 1, 5, Direction.EAST);
        ctx.set(1, 5, 2, Blocks.AIR.defaultBlockState());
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
        ctx.set(1, 5, d - 3, Blocks.AIR.defaultBlockState());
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
        ctx.set(cx - 1, 2, cz, ctx.pal.flowerA());
        ctx.set(cx + 1, 2, cz, ctx.pal.flowerB());
        BuildingKit.buildHipRoof(ctx, 2, 2, w - 3, d - 3, 7, false);
        BuildingKit.hangLantern(ctx, 2, 5, 1);
        BuildingKit.hangLantern(ctx, w - 3, 5, 1);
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
        BuildingKit.placeInteriorLadder(ctx, w - 2, d - 2, 1, 10, Direction.NORTH);
        ctx.set(w - 2, 5, d - 2, Blocks.AIR.defaultBlockState());
        ctx.set(w - 2, 10, d - 2, Blocks.AIR.defaultBlockState());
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
        ctx.set(1, 5, 3, Blocks.AIR.defaultBlockState());
        BuildingKit.placeBed(ctx, 2, 6, d - 3, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
        BuildingKit.placeBed(ctx, w - 3, 6, d - 3, Direction.SOUTH, BuildingKit.randomBedColor(ctx.rng));
        if (w >= 10) {
            BuildingKit.placeBed(ctx, w - 3, 6, 3, Direction.NORTH, BuildingKit.randomBedColor(ctx.rng));
        }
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
        ctx.set(w - 2, 5, d - 2, Blocks.AIR.defaultBlockState());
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
        ctx.set(1, 1, 2, Blocks.BOOKSHELF.defaultBlockState());
        ctx.set(1, 2, 2, Blocks.POTTED_FERN.defaultBlockState());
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
}
