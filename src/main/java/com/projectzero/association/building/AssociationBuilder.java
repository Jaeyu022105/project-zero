package com.projectzero.association.building;

import com.projectzero.association.board.AssociationSignBlock;
import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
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
 * Vanilla blocks only: deepslate plinth, stone brick walls in a dark-oak timber frame, deepslate-tile
 * gable roof, cyan Association accents.
 */
public final class AssociationBuilder {
    private AssociationBuilder() {}

    /**
     * Frontier Office ground floor (23 wide x 17 deep), front entrance at Z=0, lounge at the back.
     * The walls rise to Y=5 under a timber ceiling at Y=6, and a deepslate-tile gable roof runs
     * along X from Y=7 to the ridge at Y=15. Legend:
     *   'P' = timber post (outer wall)      '#' = outer wall        'W' = window bay
     *   'O' = entrance arch                  '.' = open floor        'c' = cyan runner carpet
     *   'r' = lounge rug                     'Y' = potted plant      'X' = decorated pot display
     *   'Q' = quest counter desk             'R' = reception desk    'A' = appraisal desk
     *   'S' = bookshelf (records)            'L' = barrels (crates)  'p' = partition wall
     *   'T' = lounge table                   'H' = lounge chair      'C' = brick hearth / chimney
     *   'F' = hearth fire                    'B' = bounty board panel (Y=2..3)  'K' = ranking board (3x2)
     *   '1' receptionist, '2' quest clerk, '3' appraiser, '4'-'6' lounge hunters (posts)
     * Row Z=8 is the half-wall between the hall and the lounge: every non-floor cell in it is
     * built up to the ceiling. Art by Claude; edit the grid to restyle without touching logic.
     */
    private static final String[] FRONTIER_FLOOR_PLAN = {
            //01234567890123456789012
            "P#WWW#P###OOO###P#WWW#P", // Z=0  front: windows, timber posts, 3-wide arch
            "#.......KY.c.Y........#", // Z=1  foyer: ranking board left of the arch, plants
            "#B.........c.........LW", // Z=2  bounty board wall (3 wide, 2 tall) west, crates east
            "#B.........c.........XW", // Z=3
            "PB.........c.........LP", // Z=4
            "#..........c..........#", // Z=5  runner up to the counter
            "#QQQQQ...RRRRR...AAAAA#", // Z=6  quest | reception | appraisal counters
            "#..2.......1.......3..#", // Z=7  staff behind the counters
            "PSSSSS...ppppp...LLLLLP", // Z=8  records shelves | wall with banners | stock
            "#Y...................Y#", // Z=9  lounge
            "W..HTH...rrrrr...HTH..W", // Z=10
            "W.....4..rrrrr..5.....W", // Z=11
            "P..HTH...rr6rr...HTH..P", // Z=12
            "W........rrrrr........W", // Z=13
            "WS.......rrrrr.......SW", // Z=14
            "#YSS......CFC......SSY#", // Z=15 hearth on the back wall
            "P#WWW#P#WW#C#WW#P#WWW#P"  // Z=16 back wall with the chimney
    };

    private static final int WALL_TOP = 5;   // interior wall height (Y=1..5)
    private static final int CEILING = 6;    // timber ceiling and eave beams
    private static final int ROOF_BASE = 7;  // first roof course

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
        Placer at = new Placer(level, origin, facing);

        List<StaffPost> staffPosts = new ArrayList<>();
        List<BlockPos> bountyBoards = new ArrayList<>();
        BlockPos rankingBoard = null;

        Direction frontDir = facing;                    // from inside toward the entrance
        Direction backDir = facing.getOpposite();       // inward
        Direction rightDir = facing.getCounterClockWise(); // local +X
        Direction leftDir = facing.getClockWise();         // local -X
        Direction.Axis xAxis = rightDir.getAxis();
        Direction.Axis zAxis = facing.getAxis();

        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState plinth = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState post = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();

        // Pass 1: foundation under the footprint, floor, and clear the whole volume.
        for (int z = 0; z < d; z++) {
            for (int x = 0; x < w; x++) {
                boolean border = x == 0 || x == w - 1 || z == 0 || z == d - 1;
                for (int y = -1; y >= -8; y--) {
                    BlockPos below = at.pos(x, y, z);
                    BlockState st = level.getBlockState(below);
                    if (!st.canBeReplaced() && st.getFluidState().isEmpty()) break;
                    at.set(x, y, z, border ? plinth : Blocks.COBBLESTONE.defaultBlockState());
                }
                BlockState floor;
                if (border) floor = plinth;
                else if (z < 8) floor = (z == 6 || z == 7) ? Blocks.DARK_OAK_PLANKS.defaultBlockState()
                        : Blocks.SPRUCE_PLANKS.defaultBlockState();
                else floor = (x + z) % 2 == 0 ? Blocks.DARK_OAK_PLANKS.defaultBlockState()
                        : Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
                at.set(x, 0, z, floor);
                for (int y = 1; y < h; y++) at.set(x, y, z, Blocks.AIR.defaultBlockState());
            }
        }

        // Pass 2: walls, counters, furniture and anchors from the grid.
        for (int z = 0; z < d; z++) {
            String row = FRONTIER_FLOOR_PLAN[z];
            boolean frontOrBack = z == 0 || z == d - 1;
            Direction.Axis wallAxis = frontOrBack ? xAxis : zAxis;
            for (int x = 0; x < w; x++) {
                char ch = row.charAt(x);
                switch (ch) {
                    case 'P' -> {
                        for (int y = 1; y <= CEILING; y++) at.set(x, y, z, post);
                    }
                    case '#' -> {
                        at.set(x, 1, z, plinth);
                        for (int y = 2; y <= WALL_TOP; y++) at.set(x, y, z, stone);
                        at.set(x, CEILING, z, axis(post, wallAxis));
                    }
                    case 'W' -> {
                        at.set(x, 1, z, plinth);
                        BlockState pane = Blocks.GLASS_PANE.defaultBlockState();
                        for (Direction side : frontOrBack ? new Direction[]{rightDir, leftDir} : new Direction[]{frontDir, backDir}) {
                            pane = pane.setValue(paneSide(side), true);
                        }
                        for (int y = 2; y <= 4; y++) at.set(x, y, z, pane);
                        at.set(x, WALL_TOP, z, stone);
                        at.set(x, CEILING, z, axis(post, wallAxis));
                    }
                    case 'O' -> {
                        boolean edge = x == 10 || x == 12;
                        if (edge) {
                            at.set(x, 4, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                                    .setValue(StairBlock.FACING, x == 10 ? leftDir : rightDir)
                                    .setValue(StairBlock.HALF, Half.TOP));
                        }
                        at.set(x, WALL_TOP, z, x == 11
                                ? Blocks.CYAN_GLAZED_TERRACOTTA.defaultBlockState()
                                : Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                        at.set(x, CEILING, z, axis(post, xAxis));
                    }
                    case 'c' -> at.set(x, 1, z, Blocks.CYAN_CARPET.defaultBlockState());
                    case 'r' -> at.set(x, 1, z, (x == 9 || x == 13 || z == 10 || z == 14)
                            ? Blocks.LIGHT_BLUE_CARPET.defaultBlockState() : Blocks.BLUE_CARPET.defaultBlockState());
                    case 'Y' -> at.set(x, 1, z, (x + z) % 2 == 0
                            ? Blocks.POTTED_FERN.defaultBlockState() : Blocks.POTTED_AZALEA.defaultBlockState());
                    case 'X' -> at.set(x, 1, z, Blocks.DECORATED_POT.defaultBlockState());
                    case 'Q', 'R', 'A' -> at.set(x, 1, z, ModBlocks.ASSOCIATION_DESK.get().defaultBlockState()
                            .setValue(HorizontalDirectionalBlock.FACING, frontDir));
                    case 'S' -> {
                        at.set(x, 1, z, Blocks.BOOKSHELF.defaultBlockState());
                        at.set(x, 2, z, Blocks.BOOKSHELF.defaultBlockState());
                    }
                    case 'L' -> {
                        at.set(x, 1, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
                        if (z == 8) at.set(x, 2, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, frontDir));
                    }
                    case 'p' -> {
                        at.set(x, 1, z, plinth);
                        for (int y = 2; y <= 4; y++) at.set(x, y, z, stone);
                    }
                    // Real furniture, not a fence with a pressure plate and a stair: in a Tier 2 town the owner
                    // could not tell they were a table and chairs (playtest 2026-12-19).
                    case 'T' -> at.set(x, 1, z, com.projectzero.registry.ModFurniture.DINING_TABLE.get().defaultBlockState());
                    case 'H' -> {
                        // The sitter looks at the table beside it.
                        boolean tableToRight = x + 1 < w && row.charAt(x + 1) == 'T';
                        at.set(x, 1, z, com.projectzero.registry.ModFurniture.WOODEN_CHAIR.get().defaultBlockState()
                                .setValue(HorizontalDirectionalBlock.FACING, tableToRight ? rightDir : leftDir));
                    }
                    case 'C' -> {
                        int top = z == d - 1 ? ROOF_BASE + 3 : WALL_TOP;
                        for (int y = 1; y <= top; y++) at.set(x, y, z, Blocks.BRICKS.defaultBlockState());
                        if (z == d - 1) at.set(x, top + 1, z, Blocks.BRICK_SLAB.defaultBlockState());
                    }
                    case 'F' -> {
                        at.set(x, 1, z, Blocks.CAMPFIRE.defaultBlockState()
                                .setValue(CampfireBlock.FACING, frontDir));
                        for (int y = 3; y <= WALL_TOP; y++) at.set(x, y, z, Blocks.BRICKS.defaultBlockState());
                    }
                    case 'B' -> {
                        // One panel per cell, two high; neighbours join into a single framed board wall.
                        for (int y = 2; y <= 3; y++) {
                            BlockPos boardPos = at.pos(x, y, z);
                            BlockState board = ModBlocks.BOUNTY_BOARD.get().defaultBlockState()
                                    .setValue(HorizontalDirectionalBlock.FACING, rightDir);
                            level.setBlock(boardPos, com.projectzero.association.board.BountyBoardBlock
                                    .withEdges(board, level, boardPos), Block.UPDATE_ALL);
                            if (level.getBlockEntity(boardPos) instanceof com.projectzero.association.board.BountyBoardBlockEntity be) {
                                be.tryRefill(level);
                            }
                            bountyBoards.add(boardPos);
                        }
                    }
                    case 'K' -> {
                        rankingBoard = at.pos(x, 2, z);
                        level.setBlock(rankingBoard, ModBlocks.RANKING_BOARD.get().defaultBlockState()
                                .setValue(HorizontalDirectionalBlock.FACING, backDir), Block.UPDATE_ALL);
                    }
                    case '1' -> staffPosts.add(new StaffPost("receptionist", at.pos(x, 1, z), frontDir, 0));
                    case '2' -> staffPosts.add(new StaffPost("quest_clerk", at.pos(x, 1, z), frontDir, 0));
                    case '3' -> staffPosts.add(new StaffPost("appraiser", at.pos(x, 1, z), frontDir, 0));
                    case '4' -> staffPosts.add(new StaffPost("lounge_hunter", at.pos(x, 1, z), rightDir, 0));
                    case '5' -> staffPosts.add(new StaffPost("lounge_hunter", at.pos(x, 1, z), leftDir, 1));
                    case '6' -> staffPosts.add(new StaffPost("lounge_hunter", at.pos(x, 1, z), backDir, 2));
                    default -> { }
                }
                // The half-wall between hall and lounge runs up to the ceiling wherever it is built.
                if (z == 8 && ch != '.' && ch != 'P') {
                    for (int y = 1; y < WALL_TOP; y++) {
                        if (level.getBlockState(at.pos(x, y, z)).isAir()) at.set(x, y, z, stone);
                    }
                    at.set(x, WALL_TOP, z, axis(post, xAxis));
                }
            }
        }

        // Pass 3: timber ceiling with cross beams, Association banners on the reception wall.
        for (int z = 1; z < d - 1; z++) {
            for (int x = 1; x < w - 1; x++) {
                boolean beam = z == 4 || z == 8 || z == 12;
                at.set(x, CEILING, z, beam ? axis(post, xAxis) : Blocks.DARK_OAK_PLANKS.defaultBlockState());
            }
        }
        for (int x : new int[]{10, 12}) {
            at.set(x, 3, 7, Blocks.CYAN_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING, frontDir));
        }
        for (int x : new int[]{7, 15}) {   // outside, flanking the arch
            BlockPos out = at.pos(x, 3, -1);
            if (level.getBlockState(out).canBeReplaced()) {
                level.setBlock(out, Blocks.CYAN_WALL_BANNER.defaultBlockState()
                        .setValue(WallBannerBlock.FACING, frontDir), Block.UPDATE_CLIENTS);
            }
        }

        // Signage: plaques over the board wall and the ranking board, hanging signs over each counter
        // and the two lounge walkways. Each plaque is drawn three blocks wide around its block.
        sign(at, 1, 4, 3, AssociationSignBlock.Kind.BOUNTIES, false, rightDir);
        sign(at, 8, 4, 1, AssociationSignBlock.Kind.RANKINGS, false, backDir);
        sign(at, 3, WALL_TOP, 5, AssociationSignBlock.Kind.QUESTS, true, frontDir);
        sign(at, 11, WALL_TOP, 5, AssociationSignBlock.Kind.RECEPTION, true, frontDir);
        sign(at, 19, WALL_TOP, 5, AssociationSignBlock.Kind.APPRAISAL, true, frontDir);
        sign(at, 7, WALL_TOP, 8, AssociationSignBlock.Kind.LOUNGE, true, frontDir);
        sign(at, 15, WALL_TOP, 8, AssociationSignBlock.Kind.LOUNGE, true, frontDir);

        // Pass 4: gable roof of deepslate tiles along X, timber-framed gable ends.
        BlockState frontStair = Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, backDir).setValue(StairBlock.HALF, Half.BOTTOM);
        BlockState backStair = Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, frontDir).setValue(StairBlock.HALF, Half.BOTTOM);
        int mid = (d - 1) / 2;
        for (int k = 0; k < mid; k++) {
            int y = ROOF_BASE + k;
            for (int x = 0; x < w; x++) {
                if (!(x == 11 && k == 0)) at.set(x, y, d - 1 - k, backStair);   // chimney passes the eave
                at.set(x, y, k, frontStair);
            }
            for (int x : new int[]{0, w - 1}) {
                for (int z = k + 1; z < d - 1 - k; z++) {
                    boolean frame = z == mid || z == k + 1 || z == d - 2 - k || k == 0;
                    at.set(x, y, z, frame ? post : Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
            }
        }
        for (int x = 0; x < w; x++) {
            at.set(x, ROOF_BASE + mid - 1, mid, Blocks.DEEPSLATE_TILES.defaultBlockState());
            at.set(x, ROOF_BASE + mid, mid, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState()
                    .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }
        // gable windows facing out of each end
        for (int x : new int[]{0, w - 1}) {
            at.set(x, ROOF_BASE + 3, mid, Blocks.CYAN_STAINED_GLASS.defaultBlockState());
        }

        // Pass 4b: the loft under the roof. It used to be a dark, empty, sealed space where mobs spawned (owner playtest
        // 2026-12-14): now it's the Association's lit storeroom with a ladder and hatch up from the lounge.
        if (tier == AssociationTier.FRONTIER_OFFICE) {
            buildLoft(at, w, d, mid, frontDir, backDir, rightDir, xAxis);
        }

        // Pass 5: hanging lanterns under the ceiling.
        int[][] lanterns = {
                {5, 3}, {11, 3}, {17, 3},
                {3, 7}, {11, 7}, {19, 7},
                {4, 11}, {18, 11}, {11, 11},
                {6, 14}, {16, 14}
        };
        BlockState hanging = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int[] lc : lanterns) at.set(lc[0], WALL_TOP, lc[1], hanging);

        // Pass 6: spawn Association staff NPCs at their posts.
        for (StaffPost staffPost : staffPosts) {
            var type = switch (staffPost.roleKey()) {
                case "receptionist" -> com.projectzero.registry.ModEntities.ASSOCIATION_RECEPTIONIST.get();
                case "quest_clerk" -> com.projectzero.registry.ModEntities.ASSOCIATION_QUEST_CLERK.get();
                case "appraiser" -> com.projectzero.registry.ModEntities.ASSOCIATION_APPRAISER.get();
                default -> com.projectzero.registry.ModEntities.ASSOCIATION_LOUNGE_HUNTER.get();
            };
            var staff = type.create(level);
            if (staff != null) {
                float yaw = staffPost.facing().toYRot();
                staff.moveTo(staffPost.pos().getX() + 0.5, staffPost.pos().getY(), staffPost.pos().getZ() + 0.5, yaw, 0.0F);
                staff.setYHeadRot(yaw);
                staff.setYBodyRot(yaw);
                staff.setHomePost(staffPost.pos(), yaw);
                staff.setVariant(staffPost.variant());
                staff.finalizeSpawn(level, level.getCurrentDifficultyAt(staffPost.pos()),
                        net.minecraft.world.entity.MobSpawnType.STRUCTURE, null);
                level.addFreshEntity(staff);
            }
        }

        // Higher civilization tiers (Market Hall / City Hall / Grand Headquarters) add an upper hall & tower crown (§16c).
        // TODO(claude-art): bespoke higher-tier Association facades, training/butchery/briefing wings, and upper interiors.
        if (tier != AssociationTier.FRONTIER_OFFICE) {
            int extraFloors = tier == AssociationTier.GRAND_HEADQUARTERS ? 2 : 1;
            int baseY = 7;
            for (int f = 0; f < extraFloors; f++) {
                int y0 = baseY + f * 5;
                for (int z = 1; z < d - 1; z++) {
                    for (int x = 1; x < w - 1; x++) {
                        boolean wall = x == 1 || x == w - 2 || z == 1 || z == d - 2;
                        at.set(x, y0, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                        for (int ly = 1; ly <= 4; ly++) {
                            if (!wall) {
                                at.set(x, y0 + ly, z, Blocks.AIR.defaultBlockState());
                            } else {
                                boolean corner = (x == 1 || x == w - 2) && (z == 1 || z == d - 2);
                                boolean win = !corner && ly >= 2 && ly <= 3 && ((x % 4 == 2) || (z % 4 == 2));
                                at.set(x, y0 + ly, z, corner ? Blocks.DARK_OAK_LOG.defaultBlockState()
                                        : (win ? Blocks.CYAN_STAINED_GLASS_PANE.defaultBlockState()
                                        : Blocks.STONE_BRICKS.defaultBlockState()));
                            }
                        }
                    }
                }
                // Enough light that nothing spawns on an upper floor (one centre lantern left the corners dark).
                for (int[] lc : new int[][]{{w / 2, d / 2}, {5, 4}, {w - 6, 4}, {5, d - 5}, {w - 6, d - 5}}) {
                    at.set(lc[0], y0 + 4, lc[1], Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                }
            }
            int capY = baseY + extraFloors * 5;
            for (int z = 0; z < d; z++) {
                for (int x = 0; x < w; x++) {
                    boolean edge = x == 0 || x == w - 1 || z == 0 || z == d - 1;
                    at.set(x, capY, z, edge ? Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState()
                            : Blocks.DEEPSLATE_TILES.defaultBlockState());
                }
            }
            // Central lantern spire on City Hall & Grand Headquarters
            if (tier == AssociationTier.CITY_HALL || tier == AssociationTier.GRAND_HEADQUARTERS) {
                int spireH = tier == AssociationTier.GRAND_HEADQUARTERS ? 7 : 4;
                for (int ly = 1; ly <= spireH; ly++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        for (int dx = -2; dx <= 2; dx++) {
                            boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                            if (wall) {
                                at.set(w / 2 + dx, capY + ly, d / 2 + dz,
                                        ly == spireH ? Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState()
                                                : Blocks.STONE_BRICKS.defaultBlockState());
                            }
                        }
                    }
                }
                at.set(w / 2, capY + spireH, d / 2, Blocks.SEA_LANTERN.defaultBlockState());
            }
        }

        AssociationSiteData.get(level).record(at.pos(w / 2, 1, d / 2));
        return new BuildResult(origin, facing, staffPosts, bountyBoards, rankingBoard);
    }

    private static net.minecraft.world.level.block.state.properties.BooleanProperty paneSide(Direction side) {
        return switch (side) {
            case NORTH -> CrossCollisionBlock.NORTH;
            case SOUTH -> CrossCollisionBlock.SOUTH;
            case EAST -> CrossCollisionBlock.EAST;
            default -> CrossCollisionBlock.WEST;
        };
    }

    /**
     * The loft between the timber ceiling (Y=6) and the roof: a lantern under every few metres of ridge, a cyan runner
     * down the middle, the Association's spare stock and old records along the low eaves, and a ladder from the back
     * corner of the lounge through a hatch. Lit throughout, so no mob can spawn up here.
     */
    private static void buildLoft(Placer at, int w, int d, int mid, Direction frontDir, Direction backDir,
                                  Direction rightDir, Direction.Axis xAxis) {
        int floorY = CEILING + 1;
        BlockState air = Blocks.AIR.defaultBlockState();
        // Clear anything (terrain, leaves) caught inside the roof space.
        for (int k = 0; k < mid - 1; k++) { // the top course holds the ridge tiles
            int y = ROOF_BASE + k;
            for (int z = k + 1; z < d - 1 - k; z++) {
                for (int x = 1; x < w - 1; x++) at.set(x, y, z, air);
            }
        }
        // Ridge lanterns, hanging from the ridge tiles, plus low lanterns along both eaves.
        BlockState hanging = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int x = 3; x < w - 1; x += 4) at.set(x, ROOF_BASE + mid - 2, mid, hanging);
        BlockState standing = Blocks.LANTERN.defaultBlockState();
        for (int x = 2; x < w - 1; x += 6) {
            at.set(x, floorY, 3, standing);
            at.set(x, floorY, d - 4, standing);
        }
        // Runner down the middle.
        for (int x = 2; x < w - 2; x++) {
            at.set(x, floorY, mid, Blocks.CYAN_CARPET.defaultBlockState());
        }
        // Stock and records under the eaves (rows 2 and d-3 have two blocks of headroom).
        for (int x = 1; x < w - 1; x++) {
            if (x % 6 == 2) continue; // lantern columns
            int pick = Math.floorMod(x * 7 + 3, 5);
            BlockState front = switch (pick) {
                case 0, 1 -> Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
                case 2 -> Blocks.BOOKSHELF.defaultBlockState();
                case 3 -> Blocks.CHISELED_BOOKSHELF.defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING, backDir);
                default -> Blocks.HAY_BLOCK.defaultBlockState();
            };
            BlockState back = switch (Math.floorMod(x * 5 + 1, 4)) {
                case 0 -> Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
                case 1 -> Blocks.SPRUCE_PLANKS.defaultBlockState();
                case 2 -> Blocks.BOOKSHELF.defaultBlockState();
                default -> Blocks.WHITE_WOOL.defaultBlockState();
            };
            at.set(x, floorY, 2, front);
            if (x != 7) at.set(x, floorY, d - 3, back); // keep the way off the ladder clear
            if (pick <= 1 && x % 3 == 0) at.set(x, floorY + 1, 2, Blocks.BARREL.defaultBlockState()
                    .setValue(BarrelBlock.FACING, Direction.UP));
        }
        // A small table with candles and a chair by each gable window.
        for (int x : new int[]{2, w - 3}) {
            at.set(x, floorY, mid - 2, com.projectzero.registry.ModFurniture.DINING_TABLE.get().defaultBlockState());
            at.set(x, floorY + 1, mid - 2, Blocks.CANDLE.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 2)
                    .setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
            at.set(x, floorY, mid + 2, com.projectzero.registry.ModFurniture.WOODEN_CHAIR.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, x == 2 ? rightDir : rightDir.getOpposite()));
        }
        // Ladder from the lounge's back-left corner (x=7, z=d-2, against the back wall) up through the ceiling.
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, frontDir);
        for (int y = 1; y <= CEILING; y++) at.set(7, y, d - 2, ladder);
        at.set(7, floorY, d - 2, Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
                .setValue(TrapDoorBlock.FACING, frontDir).setValue(TrapDoorBlock.OPEN, true));
    }

    private static void sign(Placer at, int x, int y, int z, AssociationSignBlock.Kind kind, boolean hanging, Direction facing) {
        at.set(x, y, z, ModBlocks.ASSOCIATION_SIGN.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, facing)
                .setValue(AssociationSignBlock.KIND, kind)
                .setValue(AssociationSignBlock.HANGING, hanging));
    }

    private static BlockState axis(BlockState log, Direction.Axis axis) {
        return log.setValue(RotatedPillarBlock.AXIS, axis);
    }

    /** Places blocks by local building coordinates. */
    private record Placer(ServerLevel level, BlockPos origin, Direction facing) {
        BlockPos pos(int x, int y, int z) {
            return toWorld(origin, facing, x, y, z);
        }

        void set(int x, int y, int z, BlockState state) {
            level.setBlock(pos(x, y, z), state, Block.UPDATE_CLIENTS);
        }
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
