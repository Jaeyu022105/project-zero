package com.projectzero.association.building;

import com.projectzero.association.board.AssociationSignBlock.Kind;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModFurniture;
import com.projectzero.training.TrainingYardBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.List;

/**
 * What the Association's higher tiers add to the Frontier Office (DESIGN-DOCUMENT.md §16c): upper floors over the hall
 * (store and material exchange, briefing room, records and the Master's office), joined by one stairwell in the back
 * left corner, and a wing behind the lounge with the training hall and the butchery.
 *
 * <p>Plans use the same local coordinates as {@link AssociationBuilder}: x left to right, z from the front to the back.
 * Legend on top of the ground floor's: {@code #} inside wall, {@code D} doorway, {@code d} counter facing the back of
 * the hall, {@code q} counter facing the front, {@code S} shelves two high, {@code B} barrels, {@code G} glass case,
 * {@code K} crystal case, {@code m} map table, {@code A} armchair facing the front, {@code h} chair facing the front,
 * {@code w} writing desk, {@code k} chopping block, {@code o} cauldron, {@code i} hanging hook, {@code t} straw dummy,
 * {@code s} sparring post, letters {@code a}-{@code g} staff.
 */
final class HallFloors {
    private HallFloors() {}

    /** Floor to floor, in blocks: five of room and one of timber. */
    static final int STOREY = 6;
    /** The hall's own depth; the wing starts behind it and shares its back wall. */
    static final int HALL_DEPTH = 17;
    static final int WING_DEPTH = 16;

    private static final int W = 23;
    /** Stairwell: two wide against the left wall, climbing toward the front, a landing at its foot. */
    private static final int STAIR_FOOT_Z = 14;
    private static final int STAIR_TOP_Z = STAIR_FOOT_Z - STOREY + 1;

    private static final String[] TRADE = {
            //01234567890123456789012
            "                       ",
            " SSSSYSSSSS#BBBBBYBBBB ", // Z=1  stock behind the counters
            " ..........#.......... ",
            " G.......G.#.K.......K ", // Z=3
            " ....a.....#.....b.... ", // Z=4  storekeeper | exchange clerk
            " ddddddddd.#.ddddddddd ", // Z=5
            " ..........#.......... ",
            " Y........Y#Y........Y ", // Z=7
            " ..................... ", // Z=8  gallery, head of the stairs
            " ..................... ",
            " ....HTH..rrr..HTH...Y ",
            " .........rrr......... ",
            " ....HTH..rrr..HTH...S ",
            " .........rrr........S ",
            " .........rrr........S ",
            " .....SSSS...SSSS...YS ",
            "                       "
    };

    private static final String[] BRIEFING = {
            "                       ",
            " SS.Y...B.....B...Y.SS ",
            " ..........c.......... ", // Z=2  briefing officer at the head of the table
            " .......mmmmmmm....... ",
            " Y......mmmmmmm......Y ",
            " ..................... ",
            " ..hhh.hhh...hhh.hhh.. ", // Z=6  rows of chairs facing the table
            " ##########D########## ",
            " ..................... ",
            " ..................... ",
            " ....A.A..rrr..A.A...Y ",
            " .........rrr......... ",
            " ....HTH..rrr..HTH...S ",
            " .........rrr........S ",
            " .........rrr........S ",
            " .....SSSS...SSSS...YS ",
            "                       "
    };

    private static final String[] MASTER = {
            "                       ",
            " S..Y.#SSSS.Y.Y.SSSSSS ",
            " .....#.....d........S ", // Z=2  the Master behind the desk
            " .....#....www........ ",
            " .....#..............Y ",
            " Y....#....rrr........ ",
            " .....#....A.A.......Y ",
            " .....#####D########## ",
            " ..................... ",
            " .....SSS.SSS.SSS.SSS. ", // Z=9  records hall: rows of shelves
            " ..................... ",
            " .....SSS.SSS.SSS.SSS. ",
            " ..................... ",
            " .....SSS.SSS.SSS.qqq. ",
            " ..................e.. ", // Z=14 archivist
            " .....SSSSS...SSSSSSSS ",
            "                       "
    };

    /** Behind the lounge: training hall on the left, butchery on the right. Row 0 is Z=17. */
    private static final String[] WING = {
            //01234567890123456789012
            " ...........#......... ", // Z=17 doors from the lounge
            " Y..........#Y.......Y ",
            " .....f.....#......... ", // Z=19 trainer
            " ...........#......... ",
            " ...........#qqqqqqq.. ", // Z=21 butcher's counter
            " .xxxxxxxxx.#...g..... ", // Z=22 butcher
            " .xxxxxxxxx.#......... ",
            " .xxxxxxxxx.#.k.i.k... ",
            " .xxxxxxxxx.#......... ",
            " .xxxxxxxxx.#o..i..o.. ",
            " .xxxxxxxxx.#####D#### ", // Z=27 cold store
            " .xxxxxxxxx.#B.i...i.B ",
            " .xsxxtxxtx.#B.......B ", // Z=29 post and dummies
            " .xxxxxxxxx.#B.i...i.B ",
            " Y.........Y#BB.....BB ",
            "                       "
    };

    static int floors(AssociationTier tier) {
        return switch (tier) {
            case FRONTIER_OFFICE -> 0;
            case MARKET_HALL -> 1;
            case CITY_HALL -> 2;
            case GRAND_HEADQUARTERS -> 3;
        };
    }

    // ---------------------------------------------------------------- upper floors

    static void buildUpper(AssociationBuilder.Placer at, AssociationTier tier, Direction facing,
                           List<AssociationBuilder.StaffPost> staff) {
        int floors = floors(tier);
        clearGroundForStairs(at, facing);
        for (int f = 1; f <= floors; f++) {
            String[] plan = f == 1 ? TRADE : f == 2 ? BRIEFING : MASTER;
            storey(at, tier, facing, f * STOREY, f == floors);
            furnish(at, facing, plan, 1, f * STOREY, staff, tier);
            lights(at, f * STOREY + STOREY - 1, f == floors, f);
            int signY = f * STOREY + 5;
            if (f == 1) {
                AssociationBuilder.sign(at, 5, signY, 6, Kind.STORE, true, facing.getOpposite());
                AssociationBuilder.sign(at, 17, signY, 6, Kind.EXCHANGE, true, facing.getOpposite());
            } else if (f == 2) {
                AssociationBuilder.sign(at, 11, signY, 8, Kind.BRIEFING, true, facing.getOpposite());
            } else {
                AssociationBuilder.sign(at, 12, signY, 8, Kind.MASTER, true, facing.getOpposite());
                AssociationBuilder.sign(at, 18, signY, 12, Kind.RECORDS, true, facing);
            }
        }
        // Flights go in last, so nothing on a floor closes them again.
        for (int f = 0; f < floors; f++) flight(at, facing, f * STOREY);
        // Wall banners in the briefing room and behind the Master's desk.
        if (floors >= 2) for (int x : new int[]{9, 13}) banner(at, x, 2 * STOREY + 4, 1, facing.getOpposite());
        if (floors >= 3) for (int x : new int[]{11, 13}) banner(at, x, 3 * STOREY + 4, 1, facing.getOpposite());
    }

    private static void banner(AssociationBuilder.Placer at, int x, int y, int z, Direction facing) {
        at.set(x, y, z, Blocks.CYAN_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING, facing));
    }

    /** The lounge corner the stairs rise from: shelves and plant there make way. */
    private static void clearGroundForStairs(AssociationBuilder.Placer at, Direction facing) {
        for (int z = 9; z <= 15; z++) {
            for (int x = 1; x <= 3; x++) {
                if (x == 3 && z >= 10 && z <= 12) continue; // the lounge chairs stay
                for (int y = 1; y <= 5; y++) at.set(x, y, z, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** Floor, outer walls with timber posts and windows, and the ceiling of one storey whose floor lies at {@code y0}. */
    private static void storey(AssociationBuilder.Placer at, AssociationTier tier, Direction facing, int y0, boolean top) {
        BlockState post = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        BlockState wall = tier == AssociationTier.GRAND_HEADQUARTERS ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                : Blocks.STONE_BRICKS.defaultBlockState();
        Direction right = facing.getCounterClockWise();
        int ceiling = y0 + STOREY;
        for (int z = 0; z < HALL_DEPTH; z++) {
            for (int x = 0; x < W; x++) {
                boolean side = x == 0 || x == W - 1;
                boolean end = z == 0 || z == HALL_DEPTH - 1;
                if (!side && !end) {
                    boolean beam = z == 4 || z == 8 || z == 12;
                    at.set(x, y0, z, beam ? post.setValue(RotatedPillarBlock.AXIS, right.getAxis())
                            : ((x + z) % 2 == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState());
                    for (int y = y0 + 1; y < ceiling; y++) at.set(x, y, z, Blocks.AIR.defaultBlockState());
                    if (top) at.set(x, ceiling, z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                    continue;
                }
                Direction.Axis along = end ? right.getAxis() : facing.getAxis();
                at.set(x, y0, z, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());   // the band between storeys
                at.set(x, ceiling, z, post.setValue(RotatedPillarBlock.AXIS, along));
                boolean isPost = side && end || (end ? x % 11 == 0 || x == 6 || x == 16 : z % 4 == 0);
                boolean chimney = z == HALL_DEPTH - 1 && x == 11;
                boolean window = !isPost && !chimney && (end ? x != 1 && x != 21 && (x != 7 && x != 15) : z % 4 != 0 && z != 1 && z != 15);
                for (int y = y0 + 1; y < ceiling; y++) {
                    int h = y - y0;
                    BlockState st = chimney ? Blocks.BRICKS.defaultBlockState() : isPost ? post
                            : window && h >= 2 && h <= 4 ? pane(tier, end ? right : facing) : wall;
                    at.set(x, y, z, st);
                }
            }
        }
        // A crest over the entrance on every storey.
        at.set(11, y0 + 5, 0, Blocks.CYAN_GLAZED_TERRACOTTA.defaultBlockState());
    }

    private static BlockState pane(AssociationTier tier, Direction along) {
        BlockState p = (tier == AssociationTier.GRAND_HEADQUARTERS ? Blocks.CYAN_STAINED_GLASS_PANE : Blocks.GLASS_PANE).defaultBlockState();
        for (Direction d : new Direction[]{along, along.getOpposite()}) p = p.setValue(switch (d) {
            case NORTH -> CrossCollisionBlock.NORTH;
            case SOUTH -> CrossCollisionBlock.SOUTH;
            case EAST -> CrossCollisionBlock.EAST;
            default -> CrossCollisionBlock.WEST;
        }, true);
        return p;
    }

    /** One flight from the floor at {@code y0} to the next, with the opening above it and a rail around the opening. */
    private static void flight(AssociationBuilder.Placer at, Direction facing, int y0) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState step = Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing);
        BlockState under = Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing.getOpposite())
                .setValue(StairBlock.HALF, Half.TOP);
        int top = y0 + STOREY;
        for (int z = STAIR_TOP_Z; z <= STAIR_TOP_Z + 3; z++) for (int x = 1; x <= 2; x++) at.set(x, top, z, air);
        for (int k = 0; k < STOREY; k++) {
            int z = STAIR_FOOT_Z - k;
            for (int x = 1; x <= 2; x++) {
                at.set(x, y0 + 1 + k, z, step);
                if (k > 0) at.set(x, y0 + k, z, under);
            }
        }
        BlockState rail = Blocks.DARK_OAK_FENCE.defaultBlockState();
        for (int z = STAIR_TOP_Z; z <= STAIR_TOP_Z + 4; z++) {
            boolean last = z == STAIR_TOP_Z + 4;
            at.set(3, top + 1, z, rail
                    .setValue(side(facing), z > STAIR_TOP_Z)
                    .setValue(side(facing.getOpposite()), !last)
                    .setValue(side(facing.getClockWise()), last));
        }
        // Behind the opening, so nobody walks off the back edge. The next flight, where there is one, stands there instead.
        for (int x = 1; x <= 2; x++) {
            at.set(x, top + 1, STAIR_TOP_Z + 4, rail.setValue(side(facing.getClockWise()), true).setValue(side(facing.getCounterClockWise()), true));
        }
    }

    private static net.minecraft.world.level.block.state.properties.BooleanProperty side(Direction d) {
        return switch (d) {
            case NORTH -> FenceBlock.NORTH;
            case SOUTH -> FenceBlock.SOUTH;
            case EAST -> FenceBlock.EAST;
            default -> FenceBlock.WEST;
        };
    }

    // ---------------------------------------------------------------- the wing

    static void buildWing(AssociationBuilder.Placer at, AssociationTier tier, Direction facing,
                          List<AssociationBuilder.StaffPost> staff) {
        int z0 = HALL_DEPTH, z1 = HALL_DEPTH + WING_DEPTH - 1;
        int roof = 7;
        BlockState post = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        Direction right = facing.getCounterClockWise();
        for (int z = z0; z <= z1; z++) {
            for (int x = 0; x < W; x++) {
                boolean side = x == 0 || x == W - 1, back = z == z1;
                boolean border = side || back;
                for (int y = -1; y >= -8; y--) {
                    BlockState st = at.level().getBlockState(at.pos(x, y, z));
                    if (!st.canBeReplaced() && st.getFluidState().isEmpty()) break;
                    at.set(x, y, z, (border ? Blocks.DEEPSLATE_BRICKS : Blocks.COBBLESTONE).defaultBlockState());
                }
                boolean training = x < 12;
                boolean cold = !training && z > z0 + 10;
                at.set(x, 0, z, border ? Blocks.DEEPSLATE_BRICKS.defaultBlockState()
                        : training ? Blocks.SPRUCE_PLANKS.defaultBlockState()
                        : cold ? Blocks.PACKED_ICE.defaultBlockState()
                        : ((x + z) % 2 == 0 ? Blocks.POLISHED_ANDESITE : Blocks.POLISHED_DIORITE).defaultBlockState());
                for (int y = 1; y < tier.height; y++) {
                    if (y > roof + 1 && at.level().getBlockState(at.pos(x, y, z)).isAir()) continue;
                    at.set(x, y, z, Blocks.AIR.defaultBlockState());
                }
                if (border) {
                    boolean isPost = side && (z - z0) % 5 == 4 || back && x % 11 == 0 || back && (x == 5 || x == 17);
                    boolean window = !isPost && !cold && (side ? (z - z0) % 5 != 3 && (z - z0) % 5 != 0 : x % 6 > 1 && x < 12);
                    for (int y = 1; y < roof; y++) {
                        at.set(x, y, z, isPost ? post : y == 1 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState()
                                : window && y >= 4 && y <= 5 ? pane(tier, side ? facing : right) : Blocks.STONE_BRICKS.defaultBlockState());
                    }
                }
                // Flat roof with a parapet and skylights over the training hall.
                boolean skylight = training && !border && x >= 3 && x <= 9 && x != 6 && (z - z0) % 5 >= 2 && z < z1 - 1;
                at.set(x, roof, z, skylight ? Blocks.GLASS.defaultBlockState()
                        : (x + z) % 7 == 0 ? Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState());
                if (border) at.set(x, roof + 1, z, isCorner(x, z, z1) ? Blocks.STONE_BRICKS.defaultBlockState()
                        : Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
        }
        furnish(at, facing, WING, z0, 0, staff, tier);
        // Doorways through the lounge's back wall: left to the training hall, right to the butchery.
        for (int x : new int[]{8, 9, 13, 14}) {
            for (int y = 1; y <= 3; y++) at.set(x, y, HALL_DEPTH - 1, Blocks.AIR.defaultBlockState());
            at.set(x, 0, HALL_DEPTH - 1, Blocks.SPRUCE_PLANKS.defaultBlockState());
            at.set(x, 4, HALL_DEPTH - 1, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        }
        // Over the doors, read from the lounge.
        AssociationBuilder.sign(at, 8, 4, HALL_DEPTH - 2, Kind.TRAINING, true, facing);
        AssociationBuilder.sign(at, 14, 4, HALL_DEPTH - 2, Kind.BUTCHERY, true, facing);
        BlockState hanging = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int z = z0 + 2; z < z1; z += 5) for (int x : new int[]{2, 6, 10, 14, 19}) {
            if (at.level().getBlockState(at.pos(x, roof - 1, z)).isAir()) at.set(x, roof - 1, z, hanging);
        }
    }

    private static boolean isCorner(int x, int z, int z1) {
        return (x == 0 || x == W - 1) && (z == z1 || z == HALL_DEPTH) || z == z1 && x == 11;
    }

    // ---------------------------------------------------------------- furniture

    private static void furnish(AssociationBuilder.Placer at, Direction facing, String[] plan, int firstZ, int y0,
                                List<AssociationBuilder.StaffPost> staff, AssociationTier tier) {
        Direction back = facing.getOpposite(), right = facing.getCounterClockWise(), left = facing.getClockWise();
        int y = y0 + 1;
        int from = firstZ == 1 ? 1 : 0;
        for (int r = from; r < plan.length - 1; r++) {
            int z = firstZ == 1 ? r : firstZ + r;
            String row = plan[r];
            for (int x = 1; x < W - 1; x++) {
                char ch = row.charAt(x);
                switch (ch) {
                    case '#', 'D' -> {
                        BlockState wall = Blocks.SPRUCE_PLANKS.defaultBlockState();
                        int top = firstZ == 1 ? y0 + STOREY - 1 : 6;
                        for (int h = y; h <= top; h++) {
                            if (ch == 'D' && h < y + 3) continue;
                            at.set(x, h, z, h == y ? Blocks.DEEPSLATE_BRICKS.defaultBlockState() : wall);
                        }
                    }
                    case 'S' -> {
                        at.set(x, y, z, Blocks.BOOKSHELF.defaultBlockState());
                        at.set(x, y + 1, z, Blocks.BOOKSHELF.defaultBlockState());
                    }
                    case 'B' -> {
                        at.set(x, y, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
                        if ((x + z) % 2 == 0) at.set(x, y + 1, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, back));
                    }
                    case 'Y' -> at.set(x, y, z, ((x + z) % 2 == 0 ? Blocks.POTTED_FERN : Blocks.POTTED_AZALEA).defaultBlockState());
                    case 'r' -> at.set(x, y, z, (x == 9 || x == 11 || x == 10 && z == 10 ? Blocks.LIGHT_BLUE_CARPET : Blocks.BLUE_CARPET).defaultBlockState());
                    case 'd' -> {
                        if (plan == MASTER) staff.add(new AssociationBuilder.StaffPost("master", at.pos(x, y, z), back, 0));
                        else at.set(x, y, z, desk(back));
                    }
                    case 'q' -> at.set(x, y, z, desk(facing));
                    case 'w' -> at.set(x, y, z, ModFurniture.WRITING_DESK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, back));
                    case 'G' -> {
                        at.set(x, y, z, Blocks.CHISELED_BOOKSHELF.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, back));
                        at.set(x, y + 1, z, Blocks.GLASS.defaultBlockState());
                    }
                    case 'K' -> {
                        at.set(x, y, z, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                        at.set(x, y + 1, z, ModBlocks.MANA_CRYSTAL.get().defaultBlockState());
                    }
                    case 'm' -> {
                        at.set(x, y, z, Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
                        if (z == 3 && x == 11) at.set(x, y, z, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
                        else if (x == 8 || x == 14) at.set(x, y + 1, z, z == 3 ? Blocks.LANTERN.defaultBlockState()
                                : Blocks.FLOWER_POT.defaultBlockState());
                        else at.set(x, y + 1, z, ((x + z) % 3 == 0 ? Blocks.GREEN_CARPET : (x + z) % 3 == 1 ? Blocks.LIME_CARPET
                                    : Blocks.BLUE_CARPET).defaultBlockState());
                    }
                    case 'T' -> at.set(x, y, z, ModFurniture.DINING_TABLE.get().defaultBlockState());
                    case 'H' -> at.set(x, y, z, ModFurniture.WOODEN_CHAIR.get().defaultBlockState()
                            .setValue(HorizontalDirectionalBlock.FACING, row.charAt(x + 1) == 'T' ? right : left));
                    case 'h' -> at.set(x, y, z, ModFurniture.WOODEN_CHAIR.get().defaultBlockState()
                            .setValue(HorizontalDirectionalBlock.FACING, facing));
                    case 'A' -> at.set(x, y, z, ModFurniture.CUSHIONED_ARMCHAIR.get().defaultBlockState()
                            .setValue(HorizontalDirectionalBlock.FACING, facing));
                    case 'k' -> at.set(x, y, z, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
                    case 'o' -> at.set(x, y, z, Blocks.WATER_CAULDRON.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
                    case 'i' -> {
                        for (int h = 4; h <= 6; h++) at.set(x, h, z, Blocks.CHAIN.defaultBlockState());
                        at.set(x, 3, z, Blocks.TRIPWIRE_HOOK.defaultBlockState());
                    }
                    case 'x', 't', 's' -> {
                        at.set(x, 0, z, ringFloor(x, z));
                        if (ch != 'x') TrainingYardBuilder.spawnDummy(at.level(), at.pos(x, y, z), facing.toYRot(), ch == 's');
                    }
                    case 'a' -> staff.add(new AssociationBuilder.StaffPost("storekeeper", at.pos(x, y, z), back, 0));
                    case 'b' -> staff.add(new AssociationBuilder.StaffPost("exchange_clerk", at.pos(x, y, z), back, 0));
                    case 'c' -> staff.add(new AssociationBuilder.StaffPost("briefing_officer", at.pos(x, y, z), back, 0));
                    case 'e' -> staff.add(new AssociationBuilder.StaffPost("archivist", at.pos(x, y, z), facing, 0));
                    case 'f' -> staff.add(new AssociationBuilder.StaffPost("trainer", at.pos(x, y, z), facing, 0));
                    case 'g' -> staff.add(new AssociationBuilder.StaffPost("butcher", at.pos(x, y, z), facing, 0));
                    default -> { }
                }
            }
        }
    }

    /** The drill ring: packed sand with a darker border and a cross to find the middle by. */
    private static BlockState ringFloor(int x, int z) {
        boolean edge = x == 2 || x == 10 || z == HALL_DEPTH + 5 || z == HALL_DEPTH + 13;
        boolean cross = x == 6 || z == HALL_DEPTH + 9;
        return (edge ? Blocks.CUT_RED_SANDSTONE : cross ? Blocks.CUT_SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
    }

    private static BlockState desk(Direction facing) {
        return ModBlocks.ASSOCIATION_DESK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
    }

    private static void lights(AssociationBuilder.Placer at, int y, boolean top, int floor) {
        BlockState hanging = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int[] c : new int[][]{{4, 2}, {8, 6}, {16, 6}, {18, 2}, {6, 8}, {16, 8}, {6, 14}, {11, 11}, {17, 14}, {20, 9}}) {
            BlockPos p = at.pos(c[0], y, c[1]);
            if (at.level().getBlockState(p).isAir()) at.set(c[0], y, c[1], hanging);
        }
    }

    // ---------------------------------------------------------------- the tower on the ridge

    /** A lantern tower through the ridge, so the hall can be found from across a city. */
    static void buildTower(AssociationBuilder.Placer at, AssociationTier tier, Direction facing, int roofBase) {
        int cx = W / 2, cz = HALL_DEPTH / 2;
        int from = roofBase + 5, high = tier == AssociationTier.GRAND_HEADQUARTERS ? 13 : 8;
        Direction right = facing.getCounterClockWise();
        for (int k = 0; k < high; k++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dx = -2; dx <= 2; dx++) {
                    boolean cx2 = Math.abs(dx) == 2, cz2 = Math.abs(dz) == 2;
                    if (!cx2 && !cz2) continue;
                    boolean lantern = k >= high - 4 && k < high - 1;
                    BlockState st = cx2 && cz2 ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
                            : lantern ? pane(tier, cx2 ? facing : right)
                            : k == high - 1 || k == high - 5 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
                    at.set(cx + dx, from + k, cz + dz, st);
                }
            }
        }
        at.set(cx, from + high - 5, cz, Blocks.SEA_LANTERN.defaultBlockState());
        for (int s = 0; s <= 3; s++) {
            int r = 3 - s;
            for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                BlockState st = Blocks.DEEPSLATE_TILES.defaultBlockState();
                if (r > 0 && !(Math.abs(dx) == r && Math.abs(dz) == r)) {
                    Direction up = Math.abs(dz) == r ? (dz < 0 ? facing.getOpposite() : facing) : (dx < 0 ? right : right.getOpposite());
                    st = Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
                } else if (r > 0) {
                    st = Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState();
                }
                at.set(cx + dx, from + high + s, cz + dz, st);
            }
        }
        at.set(cx, from + high + 4, cz, Blocks.LIGHTNING_ROD.defaultBlockState());
    }
}
