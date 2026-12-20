package com.projectzero.worldgen.civ.building;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Tier 2 market town buildings (DESIGN-DOCUMENT §16j: stone, half-timber and brick, iron lamps, the first clock
 * tower). Lot space as in {@link ModernBuildings}: x 0..w-1, the building on z 1..d-1, z = 0 the front apron,
 * the main door at (w/2, 1).
 */
final class MarketTownBuildings {
    private MarketTownBuildings() {}

    // ------------------------------------------------------------------ clock tower

    /**
     * Clock tower on the market square: a stone shaft with arrow-slit windows, a clock stage with a dial on each
     * side, an open belfry with a bell and a steep slate spire. About 40 blocks to the tip, the tallest thing in a
     * market town. A ladder climbs the inside to the belfry.
     */
    static void clockTower(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int x0 = 2, x1 = w - 3, z0 = 2, z1 = d - 3;
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 46);

        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState dressed = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        BlockState plinth = Blocks.POLISHED_ANDESITE.defaultBlockState();
        int shaftTop = 20, clockTop = 27, belfryTop = 32;

        // Stepped plinth round the base and a paved apron.
        for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
            boolean inBody = x >= x0 && x <= x1 && z >= z0 && z <= z1;
            if (!inBody) ctx.set(x, 0, z, Blocks.STONE_BRICKS.defaultBlockState());
        }
        for (int y = 0; y <= belfryTop; y++) {
            for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                if (y == 0) { ctx.set(x, 0, z, plinth); continue; }
                if (!edge) { ctx.set(x, y, z, y == belfryTop ? dressed : Blocks.AIR.defaultBlockState()); continue; }
                BlockState s = corner ? dressed : stone;
                if (y <= 2 && !corner) s = plinth;
                if (y > clockTop && !corner) s = Blocks.AIR.defaultBlockState(); // open belfry arches
                if (y == belfryTop) s = dressed;
                ctx.set(x, y, z, s);
            }
            // String courses: a band of slab ledges stepping out at each stage.
            if (y == shaftTop || y == clockTop) {
                for (int x = x0 - 1; x <= x1 + 1; x++) {
                    ctx.set(x, y, z0 - 1, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(Direction.SOUTH), Half.TOP));
                    ctx.set(x, y, z1 + 1, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(Direction.NORTH), Half.TOP));
                }
                for (int z = z0; z <= z1; z++) {
                    ctx.set(x0 - 1, y, z, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(Direction.EAST), Half.TOP));
                    ctx.set(x1 + 1, y, z, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(Direction.WEST), Half.TOP));
                }
            }
        }
        // Belfry arch heads (open below, a round arch of upside-down stairs at the top of each opening).
        for (int x = x0 + 1; x <= x1 - 1; x++) {
            int y = belfryTop - 1;
            boolean end = x == x0 + 1 || x == x1 - 1;
            if (end) {
                ctx.set(x, y, z0, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(x == x0 + 1 ? Direction.EAST : Direction.WEST), Half.TOP));
                ctx.set(x, y, z1, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(x == x0 + 1 ? Direction.EAST : Direction.WEST), Half.TOP));
            }
        }
        for (int z = z0 + 1; z <= z1 - 1; z++) {
            int y = belfryTop - 1;
            if (z == z0 + 1 || z == z1 - 1) {
                ctx.set(x0, y, z, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(z == z0 + 1 ? Direction.SOUTH : Direction.NORTH), Half.TOP));
                ctx.set(x1, y, z, BuildingKit.stair(Blocks.STONE_BRICK_STAIRS, ctx.worldDir(z == z0 + 1 ? Direction.SOUTH : Direction.NORTH), Half.TOP));
            }
            // Balustrade across the openings.
            ctx.set(x0, clockTop + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
            ctx.set(x1, clockTop + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
        }
        for (int x = x0 + 1; x <= x1 - 1; x++) {
            ctx.set(x, clockTop + 1, z0, Blocks.STONE_BRICK_WALL.defaultBlockState());
            ctx.set(x, clockTop + 1, z1, Blocks.STONE_BRICK_WALL.defaultBlockState());
        }
        // Belfry floor, bell hung from the roof beam.
        for (int z = z0 + 1; z <= z1 - 1; z++) for (int x = x0 + 1; x <= x1 - 1; x++) {
            ctx.set(x, clockTop, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        ctx.set(cx, clockTop, cz + 1, Blocks.AIR.defaultBlockState()); // ladder hatch
        ctx.set(cx, belfryTop - 1, cz, Blocks.CHAIN.defaultBlockState());
        ctx.set(cx, belfryTop - 2, cz, Blocks.BELL.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT,
                        net.minecraft.world.level.block.state.properties.BellAttachType.CEILING)
                .setValue(net.minecraft.world.level.block.BellBlock.FACING, ctx.worldDir(Direction.NORTH)));

        // Arrow-slit windows up the shaft, a floor every 5 blocks, a ladder up the back wall.
        for (int y = 5; y < shaftTop; y += 5) {
            ctx.set(cx, y + 2, z0, Blocks.GLASS_PANE.defaultBlockState());
            ctx.set(x0, y + 2, cz, Blocks.GLASS_PANE.defaultBlockState());
            ctx.set(x1, y + 2, cz, Blocks.GLASS_PANE.defaultBlockState());
            for (int z = z0 + 1; z <= z1 - 1; z++) for (int x = x0 + 1; x <= x1 - 1; x++) {
                ctx.set(x, y, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
            ctx.set(cx, y, z1 - 1, Blocks.AIR.defaultBlockState());
            BuildingKit.hangLantern(ctx, cx - 1, y - 1, cz);
        }
        BuildingKit.placeInteriorLadder(ctx, cx, z1 - 1, 1, clockTop, Direction.NORTH);
        ctx.set(cx, clockTop, z1 - 1, Blocks.LADDER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LadderBlock.FACING, ctx.worldDir(Direction.NORTH)));
        ctx.set(cx, clockTop, cz + 1, Blocks.SPRUCE_PLANKS.defaultBlockState());

        // Clock dials on all four sides of the clock stage.
        int dialY = (shaftTop + clockTop) / 2 + 1;
        for (Direction side : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            clockDial(ctx, side, x0, x1, z0, z1, cx, cz, dialY);
        }

        // Steep slate spire with a gilded finial.
        int y = belfryTop + 1;
        int sx0 = x0 - 1, sx1 = x1 + 1, sz0 = z0 - 1, sz1 = z1 + 1;
        while (sx0 <= sx1 && sz0 <= sz1) {
            for (int rep = 0; rep < 2 && sx0 <= sx1; rep++) {
                for (int x = sx0; x <= sx1; x++) for (int z = sz0; z <= sz1; z++) {
                    boolean edge = x == sx0 || x == sx1 || z == sz0 || z == sz1;
                    if (edge) ctx.set(x, y, z, Blocks.DEEPSLATE_TILES.defaultBlockState());
                }
                y++;
            }
            sx0++; sx1--; sz0++; sz1--;
        }
        ctx.set(cx, y, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        ctx.set(cx, y + 1, cz, Blocks.LIGHTNING_ROD.defaultBlockState());
        ctx.set(cx, y + 2, cz, Blocks.LIGHTNING_ROD.defaultBlockState());

        // Door and a lantern each side.
        door(ctx, cx, z0, 0);
        ctx.set(cx - 1, 3, z0 - 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        ctx.set(cx + 1, 3, z0 - 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        ctx.set(cx - 1, 2, z0 - 1, Blocks.STONE_BRICK_WALL.defaultBlockState());
        ctx.set(cx + 1, 2, z0 - 1, Blocks.STONE_BRICK_WALL.defaultBlockState());
        ctx.set(cx - 1, 1, z0 - 1, Blocks.STONE_BRICK_WALL.defaultBlockState());
        ctx.set(cx + 1, 1, z0 - 1, Blocks.STONE_BRICK_WALL.defaultBlockState());
        ctx.markers.workSpot = ctx.world(cx, 1, cz);
    }

    /** A 7-wide round clock dial on one face of the tower: dark ring, cream face, hour marks and two hands. */
    private static void clockDial(BuildingKit.BuildCtx ctx, Direction side, int x0, int x1, int z0, int z1,
                                  int cx, int cz, int cy) {
        for (int v = -3; v <= 3; v++) {
            for (int u = -3; u <= 3; u++) {
                int r2 = u * u + v * v;
                if (r2 > 10) continue;
                BlockState s;
                if (r2 >= 8) s = Blocks.POLISHED_BLACKSTONE.defaultBlockState();          // ring
                else s = Blocks.SMOOTH_QUARTZ.defaultBlockState();                         // face
                if ((u == 0 && Math.abs(v) == 2) || (v == 0 && Math.abs(u) == 2)) s = Blocks.GOLD_BLOCK.defaultBlockState();
                if (u == 0 && v >= 0 && v <= 1) s = Blocks.BLACK_CONCRETE.defaultBlockState(); // minute hand (to 12)
                if (v == 0 && u == 1) s = Blocks.BLACK_CONCRETE.defaultBlockState();           // hour hand (to 3)
                int x, z;
                switch (side) {
                    case NORTH -> { x = cx + u; z = z0; }
                    case SOUTH -> { x = cx - u; z = z1; }
                    case WEST -> { x = x0; z = cz - u; }
                    default -> { x = x1; z = cz + u; }
                }
                if (x < x0 || x > x1 || z < z0 || z > z1) {
                    // The dial is wider than the wall: stand it proud of the face one block out.
                    x = Math.max(x0 - 1, Math.min(x1 + 1, x));
                    z = Math.max(z0 - 1, Math.min(z1 + 1, z));
                }
                ctx.set(x, cy + v, z, s);
            }
        }
    }

    /** Front door of an old-town building at (x, z), facing out (toward -z), with a stone step outside. */
    static void door(BuildingKit.BuildCtx ctx, int x, int z, int yFloor) {
        BuildingKit.placeDoor(ctx, x, yFloor, z, Direction.NORTH);
    }

    // ------------------------------------------------------------------ row house

    /**
     * Half-timber and brick row house: a brick ground floor (often a shop), two jettied timber-framed storeys with
     * plaster infill, a steep gable roof with the ridge running back from the street and a brick chimney.
     */
    static void rowHouse(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int x0 = 0, x1 = w - 1, z0 = 1, z1 = d - 1;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 22);
        Block brickBlock = ctx.rng.nextInt(3) == 0 ? Blocks.MUD_BRICKS : Blocks.BRICKS;
        BlockState brick = brickBlock.defaultBlockState();
        boolean shop = ctx.rng.nextBoolean();

        // Ground floor: brick walls, stone sill course, big shop window or two sash windows.
        BuildingKit.buildFloor(ctx, x0, z0, x1, z1, 0, ctx.pal.floorPlanks());
        for (int y = 1; y <= 4; y++) {
            for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                ctx.set(x, y, z, edge ? (y == 1 ? ctx.pal.foundation(ctx.rng) : brick) : Blocks.AIR.defaultBlockState());
            }
        }
        int door = w / 2;
        if (shop) {
            for (int x = 1; x <= x1 - 1; x++) {
                if (Math.abs(x - door) <= 1) continue; // brick piers beside the door
                ctx.set(x, 2, z0, Blocks.GLASS_PANE.defaultBlockState());
                ctx.set(x, 3, z0, Blocks.GLASS_PANE.defaultBlockState());
            }
            // Fabric awning over the shop window.
            Block[] awn = {Blocks.GREEN_WOOL, Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.BROWN_WOOL};
            Block a = awn[ctx.rng.nextInt(awn.length)];
            for (int x = 0; x <= x1; x++) ctx.set(x, 4, 0, (x % 2 == 0 ? a : Blocks.WHITE_WOOL).defaultBlockState());
            ctx.set(2, 1, z1 - 2, Blocks.BARREL.defaultBlockState());
            for (int x = 1; x <= 3; x++) ctx.set(x, 1, 3, Blocks.SPRUCE_SLAB.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
            ctx.markers.workSpot = ctx.world(2, 1, 4);
        } else {
            BuildingKit.placeWindow(ctx, 2, 2, z0, Direction.NORTH, true, true);
            BuildingKit.placeWindow(ctx, x1 - 2, 2, z0, Direction.NORTH, true, true);
            BuildingKit.placeHearth(ctx, x0 + 2, 1, z1 - 1, Direction.NORTH);
            BuildingKit.placeTable(ctx, 3, 1, d / 2);
        }
        door(ctx, door, z0, 0);
        BuildingKit.placeWindow(ctx, x0, 3, d / 2, Direction.WEST, false, false);

        // Two jettied timber storeys: one block out over the street.
        int upperFront = z0 - 1;
        for (int s = 0; s < 2; s++) {
            int yb = 5 + s * 5;
            BuildingKit.buildFloor(ctx, x0, upperFront, x1, z1, yb, ctx.pal.upperPlanks());
            BuildingKit.buildTimberFramedStorey(ctx, x0, upperFront, x1, z1, yb, 4, false, ctx.pal.wallPlaster());
            for (int x = x0; x <= x1; x++) {
                ctx.set(x, yb - 1, upperFront, BuildingKit.stair(ctx.pal.roofStairsA(), ctx.worldDir(Direction.SOUTH), Half.TOP));
            }
            // Diagonal braces between the posts: the half-timber look.
            BlockState brace = BuildingKit.logAxis(ctx.pal.trimLog(), ctx.worldAxis(Direction.Axis.X));
            ctx.set(x0 + 1, yb + 2, upperFront, brace);
            ctx.set(x1 - 1, yb + 2, upperFront, brace);
            BuildingKit.placeWindow(ctx, 2, yb + 2, upperFront, Direction.NORTH, true, true);
            BuildingKit.placeWindow(ctx, w / 2, yb + 2, upperFront, Direction.NORTH, false, false);
            BuildingKit.placeWindow(ctx, x1 - 2, yb + 2, upperFront, Direction.NORTH, true, true);
            BuildingKit.placeWindow(ctx, w / 2, yb + 2, z1, Direction.SOUTH, false, false);
            BuildingKit.placeBed(ctx, 1, yb + 1, z1 - 2, Direction.NORTH, BuildingKit.randomBedColor(ctx.rng));
            BuildingKit.hangLantern(ctx, w / 2, yb + 4 - 1, d / 2);
            upperFront = z0 - 1; // both upper floors share the jetty line
        }
        // Ladder up through both floors along the back wall.
        BuildingKit.placeInteriorLadder(ctx, x1 - 1, z1 - 1, 1, 10, Direction.NORTH);
        ctx.set(x1 - 1, 5, z1 - 1, Blocks.LADDER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LadderBlock.FACING, ctx.worldDir(Direction.NORTH)));
        ctx.set(x1 - 1, 10, z1 - 1, Blocks.LADDER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LadderBlock.FACING, ctx.worldDir(Direction.NORTH)));

        // Gable to the street (ridge runs front to back) and a brick chimney stack.
        BuildingKit.buildGableRoof(ctx, x0, z0 - 1, x1, z1, 14, false, ctx.rng.nextBoolean(), ctx.pal.wallPlaster());
        BuildingKit.addChimney(ctx, x1 - 1, z1 - 1, 15, 21);
        ctx.markers.commonRoomSpot = ctx.world(w / 2, 1, d / 2);
    }

    // ------------------------------------------------------------------ alchemist

    /**
     * Alchemist's shop: a brick and timber house with a green-glazed bay window full of potions, a counter,
     * brewing stands, a cauldron, shelves of ingredients and a still in the back; the alchemist lives upstairs.
     */
    static void alchemistShop(BuildingKit.BuildCtx ctx) {
        int w = ctx.lot.width(), d = ctx.lot.depth();
        int x0 = 0, x1 = w - 1, z0 = 1, z1 = d - 1;
        BuildingKit.prepareLotFoundation(ctx, 0, 0, w - 1, d - 1, 18);
        BlockState brick = Blocks.BRICKS.defaultBlockState();
        BuildingKit.buildFloor(ctx, x0, z0, x1, z1, 0, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        for (int y = 1; y <= 4; y++) {
            for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                ctx.set(x, y, z, edge ? (y == 1 ? ctx.pal.foundation(ctx.rng) : brick) : Blocks.AIR.defaultBlockState());
            }
        }
        // Bay window: a box of green glass standing out from the front, a copper roof over it.
        for (int x = 1; x <= 4; x++) {
            for (int y = 1; y <= 3; y++) {
                ctx.set(x, y, z0, Blocks.AIR.defaultBlockState());
                boolean sill = y == 1;
                ctx.set(x, y, 0, sill ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.GREEN_STAINED_GLASS_PANE.defaultBlockState());
            }
            ctx.set(x, 4, 0, Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB.defaultBlockState());
        }
        for (int y = 2; y <= 3; y++) {
            ctx.set(0, y, 0, Blocks.SPRUCE_LOG.defaultBlockState());
            ctx.set(5, y, 0, Blocks.SPRUCE_LOG.defaultBlockState());
        }
        ctx.set(0, 1, 0, Blocks.SPRUCE_PLANKS.defaultBlockState());
        ctx.set(5, 1, 0, Blocks.SPRUCE_PLANKS.defaultBlockState());
        ctx.set(2, 2, 0, Blocks.GREEN_STAINED_GLASS_PANE.defaultBlockState());
        ctx.set(2, 2, z0, Blocks.BREWING_STAND.defaultBlockState());
        ctx.set(3, 2, z0, Blocks.POTTED_RED_MUSHROOM.defaultBlockState());
        ctx.set(1, 1, z0, Blocks.SPRUCE_SLAB.defaultBlockState());
        ctx.set(2, 1, z0, Blocks.SPRUCE_SLAB.defaultBlockState());
        ctx.set(3, 1, z0, Blocks.SPRUCE_SLAB.defaultBlockState());
        ctx.set(4, 1, z0, Blocks.SPRUCE_SLAB.defaultBlockState());
        int door = 7;
        door(ctx, door, z0, 0);
        BuildingKit.placeWindow(ctx, x1 - 1, 2, z0, Direction.NORTH, true, false);
        // Counter across the shop, brewing bench and ingredient shelves behind it.
        for (int x = 1; x <= x1 - 1; x++) {
            if (x == door) continue;
            ctx.set(x, 1, 4, BuildingKit.stair(Blocks.DARK_OAK_STAIRS, ctx.worldDir(Direction.SOUTH), Half.TOP));
        }
        ctx.set(door, 1, 4, Blocks.AIR.defaultBlockState());
        ctx.set(1, 1, z1 - 1, Blocks.CAULDRON.defaultBlockState());
        ctx.set(2, 1, z1 - 1, Blocks.BREWING_STAND.defaultBlockState());
        ctx.set(3, 1, z1 - 1, Blocks.BREWING_STAND.defaultBlockState());
        ctx.set(4, 1, z1 - 1, Blocks.BARREL.defaultBlockState());
        for (int x = 5; x <= x1 - 2; x++) {
            ctx.set(x, 1, z1 - 1, Blocks.CHISELED_BOOKSHELF.defaultBlockState());
            ctx.set(x, 2, z1 - 1, Blocks.BOOKSHELF.defaultBlockState());
        }
        ctx.set(x1 - 1, 1, z1 - 3, Blocks.DECORATED_POT.defaultBlockState());
        BuildingKit.hangLantern(ctx, 3, 4, 5);
        BuildingKit.hangLantern(ctx, x1 - 3, 4, 5);
        // Hanging shop sign: a lantern on a bracket out over the door.
        ctx.set(door + 1, 4, 0, Blocks.SPRUCE_FENCE.defaultBlockState());
        ctx.set(door + 1, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Timber-framed upper floor with the alchemist's room, gable roof, chimney for the still.
        BuildingKit.buildFloor(ctx, x0, z0, x1, z1, 5, ctx.pal.upperPlanks());
        BuildingKit.buildTimberFramedStorey(ctx, x0, z0, x1, z1, 5, 4, false, ctx.pal.wallPlaster());
        BuildingKit.placeWindow(ctx, 2, 7, z0, Direction.NORTH, true, true);
        BuildingKit.placeWindow(ctx, x1 - 2, 7, z0, Direction.NORTH, true, true);
        BuildingKit.placeBed(ctx, 1, 6, z1 - 2, Direction.NORTH, Blocks.GREEN_BED);
        ctx.set(x1 - 2, 6, z1 - 1, Blocks.BOOKSHELF.defaultBlockState());
        BuildingKit.placeInteriorLadder(ctx, x1 - 1, z1 - 1, 1, 5, Direction.NORTH);
        ctx.set(x1 - 1, 5, z1 - 1, Blocks.LADDER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LadderBlock.FACING, ctx.worldDir(Direction.NORTH)));
        BuildingKit.buildGableRoof(ctx, x0, z0, x1, z1, 9, true, true, ctx.pal.wallPlaster());
        BuildingKit.addChimney(ctx, 1, z1 - 1, 5, 14);
        ctx.markers.workSpot = ctx.world(3, 1, 6);
    }
}
