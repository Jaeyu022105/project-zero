package com.projectzero.association.building;

import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Places a Hunter Association building block-by-block from a data-driven layer grid, rotated to a
 * horizontal facing (DESIGN-DOCUMENT.md §16c).
 *
 * <p>Local coordinates: X = 0..width-1 (left to right when looking at the front entrance),
 * Z = 0..depth-1 (front entrance at Z=0 toward back lounge at Z=16), Y = 0..height-1 (Y=0 floor).
 * Vanilla blocks only for now; TODO(claude-art) restyle palette and architectural trim.
 */
public final class AssociationBuilder {
    private AssociationBuilder() {}

    /**
     * Frontier Office layout (23 wide x 17 deep, Y=1 interior floor plan).
     * Legend:
     *   '#' = stone brick wall / pillar    'G' = glass pane window
     *   'D' = front entrance doors         '.' = open floor (spruce/stone)
     *   'c' = cyan carpet runner           'r' = red/blue lounge carpet
     *   'R' = reception desk (faces front) 'Q' = quest desk (faces right/center)
     *   'A' = appraisal desk (faces left)  'S' = display shelf (chiseled bookshelf)
     *   'T' = lounge table (fence+plate)   'H' = lounge chair (stair)
     *   'B' = bounty board wall anchor     'K' = ranking board wall anchor
     *   '1' = receptionist post            '2' = quest clerk post
     *   '3' = appraiser post               '4','5','6' = lounge hunter posts
     */
    private static final String[] FRONTIER_FLOOR_PLAN = {
            //01234567890123456789012  (23 chars wide)
            "###GGG###D.D###GGG#####", // Z=0  front wall & double door at X=9..11 (center X=11)
            "#.....................#", // Z=1  entrance foyer
            "#B....Q...c...A.....S.#", // Z=2  quest counter left, appraisal counter right
            "#.2...Q...c...A..3..S.#", // Z=3  quest clerk (2) & appraiser (3) posts
            "#B....Q...c...A.....S.#", // Z=4  second bounty board on west wall
            "#.........R.R.........#", // Z=5  reception counter facing entrance
            "#..........1..........#", // Z=6  receptionist post (1) behind counter
            "#.....................#", // Z=7  hallway across building
            "####...###K###...######", // Z=8  hallway divider with Ranking Board (K) at center
            "#.....................#", // Z=9  lounge entry
            "#..H.T.H.....H.T.H....#", // Z=10 lounge seating west & east
            "#...4.r.......r.5.....#", // Z=11 lounge hunters 4 & 5
            "#..H.T.H..r..H.T.H....#", // Z=12 lounge tables
            "#........r6r..........#", // Z=13 lounge hunter 6
            "#..S...............S..#", // Z=14 lounge bookshelves
            "#.....................#", // Z=15 back aisle
            "###GGG###GGG###GGG#####"  // Z=16 back wall with windows
    };

    public record StaffPost(String roleKey, BlockPos pos, Direction facing, int variant) {}

    public record BuildResult(BlockPos origin, Direction facing, List<StaffPost> staffPosts,
                              List<BlockPos> bountyBoardSpots, @Nullable BlockPos rankingBoardSpot) {}

    /**
     * Computes the world-space origin (local 0,0,0) so that placing at {@code anchor} puts the
     * front entrance right in front of {@code anchor} facing {@code facing}.
     */
    public static BlockPos originForAnchor(BlockPos anchor, Direction facing, AssociationTier tier) {
        int halfW = tier.width / 2;
        // Shift backward from anchor by 1 block and center horizontally so front door sits at anchor.
        return toWorld(anchor, facing, -halfW, 0, 1);
    }

    /**
     * Checks the entire rotated footprint for protected blocks (gates, waypoint stones, bedrock).
     * Returns null if clear, or a human-readable refusal reason.
     */
    public static @Nullable String checkFootprint(ServerLevel level, BlockPos anchor, Direction facing, AssociationTier tier) {
        BlockPos origin = originForAnchor(anchor, facing, tier);
        for (int y = 0; y < tier.height; y++) {
            for (int z = 0; z < tier.depth; z++) {
                for (int x = 0; x < tier.width; x++) {
                    BlockPos p = toWorld(origin, facing, x, y, z);
                    if (!level.isLoaded(p)) {
                        return "Area extends into unloaded chunks.";
                    }
                    if (p.getY() <= level.getMinBuildHeight() + 1 || p.getY() >= level.getMaxBuildHeight() - 2) {
                        return "Footprint goes out of world build height.";
                    }
                    BlockState st = level.getBlockState(p);
                    if (st.is(Blocks.BEDROCK)) {
                        return "Footprint contains bedrock at " + p.toShortString() + ".";
                    }
                    if (st.is(ModBlocks.GATE_PORTAL.get()) || st.is(ModBlocks.ANCIENT_GATE_STONE.get())) {
                        return "Footprint contains a Gate at " + p.toShortString() + ".";
                    }
                    if (st.is(ModBlocks.WAYPOINT_STONE.get())) {
                        return "Footprint contains a Waypoint Stone at " + p.toShortString() + ".";
                    }
                }
            }
        }
        return null;
    }

    /**
     * Builds the given {@link AssociationTier} at {@code anchor} with front entrance facing {@code facing}.
     * Caller should check {@link #checkFootprint} first.
     */
    public static BuildResult build(ServerLevel level, BlockPos anchor, Direction facing, AssociationTier tier) {
        return buildFrontierOffice(level, anchor, facing, tier);
    }

    private static BuildResult buildFrontierOffice(ServerLevel level, BlockPos anchor, Direction facing, AssociationTier tier) {
        BlockPos origin = originForAnchor(anchor, facing, tier);
        int w = tier.width;
        int d = tier.depth;
        int h = tier.height;

        List<StaffPost> staffPosts = new ArrayList<>();
        List<BlockPos> bountyBoards = new ArrayList<>();
        BlockPos rankingBoard = null;

        // Pass 1: clear interior volume to air, lay flat floor (Y=0) and solid roof (Y=h-1).
        for (int z = 0; z < d; z++) {
            for (int x = 0; x < w; x++) {
                boolean border = x == 0 || x == w - 1 || z == 0 || z == d - 1;
                BlockState floor = border ? Blocks.STONE_BRICKS.defaultBlockState()
                        : ((x + z) % 2 == 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
                level.setBlock(toWorld(origin, facing, x, 0, z), floor, Block.UPDATE_CLIENTS);

                for (int y = 1; y < h - 1; y++) {
                    level.setBlock(toWorld(origin, facing, x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }

                // Roof: stone brick rim with dark oak slab/plank ceiling
                BlockState roof = border
                        ? Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM)
                        : Blocks.DARK_OAK_PLANKS.defaultBlockState();
                level.setBlock(toWorld(origin, facing, x, h - 1, z), roof, Block.UPDATE_CLIENTS);
            }
        }

        // Pass 2: build walls, windows, doors, interior counters, furniture, and record NPC/board anchors.
        Direction frontDir = facing;
        Direction backDir = facing.getOpposite();
        Direction rightDir = facing.getCounterClockWise(); // local +X
        Direction leftDir = facing.getClockWise();         // local -X

        for (int z = 0; z < d; z++) {
            String row = FRONTIER_FLOOR_PLAN[z];
            for (int x = 0; x < w; x++) {
                char ch = row.charAt(x);
                boolean isOuter = x == 0 || x == w - 1 || z == 0 || z == d - 1;

                if (ch == '#') {
                    int wallTop = isOuter ? h - 2 : h - 3;
                    for (int y = 1; y <= wallTop; y++) {
                        BlockState b = (y == 1 || y == wallTop)
                                ? Blocks.STONE_BRICKS.defaultBlockState()
                                : (isOuter && (x == 0 || x == w - 1) && z % 4 == 0
                                        ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
                                        : Blocks.STONE_BRICKS.defaultBlockState());
                        level.setBlock(toWorld(origin, facing, x, y, z), b, Block.UPDATE_CLIENTS);
                    }
                } else if (ch == 'G') {
                    // Window bay: stone sill at Y=1, glass panes at Y=2..4, stone header at Y=5..6
                    level.setBlock(toWorld(origin, facing, x, 1, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
                    for (int y = 2; y <= 4; y++) {
                        level.setBlock(toWorld(origin, facing, x, y, z), Blocks.GLASS_PANE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    for (int y = 5; y <= h - 2; y++) {
                        level.setBlock(toWorld(origin, facing, x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                } else if (ch == 'D') {
                    // Entrance door (Y=1..2), stone lintel above
                    BlockPos lower = toWorld(origin, facing, x, 1, z);
                    BlockPos upper = toWorld(origin, facing, x, 2, z);
                    BlockState door = Blocks.DARK_OAK_DOOR.defaultBlockState()
                            .setValue(DoorBlock.FACING, backDir);
                    level.setBlock(lower, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_CLIENTS);
                    level.setBlock(upper, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
                    for (int y = 3; y <= h - 2; y++) {
                        level.setBlock(toWorld(origin, facing, x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                } else if (z == 0 && ch == '.') {
                    // Center door opening frame
                    for (int y = 3; y <= h - 2; y++) {
                        level.setBlock(toWorld(origin, facing, x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                } else if (ch == 'c') {
                    level.setBlock(toWorld(origin, facing, x, 1, z), Blocks.CYAN_CARPET.defaultBlockState(), Block.UPDATE_CLIENTS);
                } else if (ch == 'r') {
                    level.setBlock(toWorld(origin, facing, x, 1, z), Blocks.LIGHT_BLUE_CARPET.defaultBlockState(), Block.UPDATE_CLIENTS);
                } else if (ch == 'R') {
                    // Reception desk facing front door
                    level.setBlock(toWorld(origin, facing, x, 1, z),
                            ModBlocks.ASSOCIATION_DESK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, frontDir),
                            Block.UPDATE_CLIENTS);
                } else if (ch == 'Q') {
                    // Quest counter desk facing right/center
                    level.setBlock(toWorld(origin, facing, x, 1, z),
                            ModBlocks.ASSOCIATION_DESK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, rightDir),
                            Block.UPDATE_CLIENTS);
                } else if (ch == 'A') {
                    // Appraisal counter desk facing left/center
                    level.setBlock(toWorld(origin, facing, x, 1, z),
                            ModBlocks.ASSOCIATION_DESK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, leftDir),
                            Block.UPDATE_CLIENTS);
                } else if (ch == 'S') {
                    // Display shelf / bookshelf
                    level.setBlock(toWorld(origin, facing, x, 1, z), Blocks.BOOKSHELF.defaultBlockState(), Block.UPDATE_CLIENTS);
                    level.setBlock(toWorld(origin, facing, x, 2, z), Blocks.BOOKSHELF.defaultBlockState(), Block.UPDATE_CLIENTS);
                } else if (ch == 'T') {
                    // Lounge table (spruce fence + dark oak pressure plate)
                    level.setBlock(toWorld(origin, facing, x, 1, z), Blocks.SPRUCE_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    level.setBlock(toWorld(origin, facing, x, 2, z), Blocks.DARK_OAK_PRESSURE_PLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
                } else if (ch == 'H') {
                    // Lounge chair (spruce stair facing nearest table)
                    Direction chairDir = (x == 3 || x == 13) ? rightDir : leftDir;
                    level.setBlock(toWorld(origin, facing, x, 1, z),
                            Blocks.SPRUCE_STAIRS.defaultBlockState()
                                    .setValue(StairBlock.FACING, chairDir)
                                    .setValue(StairBlock.HALF, Half.BOTTOM),
                            Block.UPDATE_CLIENTS);
                } else if (ch == 'B') {
                    // Wall-mounted Bounty Board facing into the room (rightDir)
                    BlockPos boardPos = toWorld(origin, facing, x, 2, z);
                    level.setBlock(boardPos,
                            ModBlocks.BOUNTY_BOARD.get().defaultBlockState()
                                    .setValue(HorizontalDirectionalBlock.FACING, rightDir),
                            Block.UPDATE_ALL);
                    if (level.getBlockEntity(boardPos) instanceof com.projectzero.association.board.BountyBoardBlockEntity be) {
                        be.tryRefill(level);
                    }
                    bountyBoards.add(boardPos);
                } else if (ch == 'K') {
                    // Partition pillar + wall-mounted Ranking Board on its front face
                    for (int y = 1; y <= h - 3; y++) {
                        level.setBlock(toWorld(origin, facing, x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    rankingBoard = toWorld(origin, facing, x, 2, z - 1);
                    level.setBlock(rankingBoard,
                            ModBlocks.RANKING_BOARD.get().defaultBlockState()
                                    .setValue(HorizontalDirectionalBlock.FACING, frontDir),
                            Block.UPDATE_ALL);
                } else if (ch == '1') {
                    staffPosts.add(new StaffPost("receptionist", toWorld(origin, facing, x, 1, z), frontDir, 0));
                } else if (ch == '2') {
                    staffPosts.add(new StaffPost("quest_clerk", toWorld(origin, facing, x, 1, z), rightDir, 0));
                } else if (ch == '3') {
                    staffPosts.add(new StaffPost("appraiser", toWorld(origin, facing, x, 1, z), leftDir, 0));
                } else if (ch == '4' || ch == '5' || ch == '6') {
                    staffPosts.add(new StaffPost("lounge_hunter", toWorld(origin, facing, x, 1, z), frontDir, ch - '4'));
                }
            }
        }

        // Fill middle desk of reception counter at (11, 1, 5)
        level.setBlock(toWorld(origin, facing, 11, 1, 5),
                ModBlocks.ASSOCIATION_DESK.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, frontDir),
                Block.UPDATE_CLIENTS);

        // Pass 3: hanging lanterns for bright, mob-safe interior lighting.
        int[][] lanternCoords = {
                {5, 3}, {11, 3}, {17, 3},
                {5, 7}, {11, 6}, {17, 7},
                {5, 11}, {11, 12}, {17, 11},
                {5, 14}, {17, 14}
        };
        BlockState hangingLantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int[] lc : lanternCoords) {
            level.setBlock(toWorld(origin, facing, lc[0], h - 2, lc[1]), hangingLantern, Block.UPDATE_CLIENTS);
        }

        // Pass 4: spawn Association staff NPCs at their saved posts.
        for (StaffPost post : staffPosts) {
            var type = switch (post.roleKey()) {
                case "receptionist" -> com.projectzero.registry.ModEntities.ASSOCIATION_RECEPTIONIST.get();
                case "quest_clerk" -> com.projectzero.registry.ModEntities.ASSOCIATION_QUEST_CLERK.get();
                case "appraiser" -> com.projectzero.registry.ModEntities.ASSOCIATION_APPRAISER.get();
                default -> com.projectzero.registry.ModEntities.ASSOCIATION_LOUNGE_HUNTER.get();
            };
            var staff = type.create(level);
            if (staff != null) {
                float yaw = post.facing().toYRot();
                staff.moveTo(post.pos().getX() + 0.5, post.pos().getY(), post.pos().getZ() + 0.5, yaw, 0.0F);
                staff.setYHeadRot(yaw);
                staff.setHomePost(post.pos(), yaw);
                staff.setVariant(post.variant());
                staff.finalizeSpawn(level, level.getCurrentDifficultyAt(post.pos()),
                        net.minecraft.world.entity.MobSpawnType.STRUCTURE, null);
                level.addFreshEntity(staff);
            }
        }

        return new BuildResult(origin, facing, staffPosts, bountyBoards, rankingBoard);
    }

    /**
     * Transforms local (lx, ly, lz) into world coordinates for a building whose front entrance
     * faces {@code facing} (meaning local +Z extends inward toward {@code facing.getOpposite()},
     * and local +X extends right when standing outside looking at the front door).
     */
    public static BlockPos toWorld(BlockPos origin, Direction facing, int lx, int ly, int lz) {
        Direction inward = facing.getOpposite();
        Direction right = facing.getCounterClockWise();
        int wx = origin.getX() + right.getStepX() * lx + inward.getStepX() * lz;
        int wy = origin.getY() + ly;
        int wz = origin.getZ() + right.getStepZ() * lx + inward.getStepZ() * lz;
        return new BlockPos(wx, wy, wz);
    }
}
