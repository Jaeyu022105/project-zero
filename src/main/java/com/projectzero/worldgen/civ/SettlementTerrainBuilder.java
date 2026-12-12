package com.projectzero.worldgen.civ;

import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Places terrain-hugging organic roads, slope stairs, timber/stone bridges, the Market Square,
 * terraced farms, orchards, pens, partial palisade/hedge edges, street lamps, benches, well,
 * notice board, and cart-yard props — strictly clipped to {@code clip} without flattening the land
 * (DESIGN-DOCUMENT.md §16a).
 *
 * <p>TODO(claude-art): restyle well roof, notice board, benches, lamp posts, bridges, and carts.
 */
public final class SettlementTerrainBuilder {
    private SettlementTerrainBuilder() {}

    /**
     * Places all non-building ground features (roads, bridges, square, farms, palisades, props)
     * intersecting {@code clip} (null = live full placement).
     */
    public static void placeTerrainOverlay(LevelAccessor level, SettlementPlan plan,
                                           @Nullable BoundingBox clip) {
        BiomeCivPalette pal = plan.palette();
        int flags = clip == null ? Block.UPDATE_ALL : Block.UPDATE_CLIENTS;
        int minX = clip == null ? plan.mapOriginX : Math.max(plan.mapOriginX, clip.minX());
        int maxX = clip == null ? plan.mapOriginX + plan.mapSize - 1 : Math.min(plan.mapOriginX + plan.mapSize - 1, clip.maxX());
        int minZ = clip == null ? plan.mapOriginZ : Math.max(plan.mapOriginZ, clip.minZ());
        int maxZ = clip == null ? plan.mapOriginZ + plan.mapSize - 1 : Math.min(plan.mapOriginZ + plan.mapSize - 1, clip.maxZ());

        // 0. Grade the ground around every building so the land slopes into it (no cut faces, no bare piers)
        SettlementGrading.gradeAroundLots(level, plan, clip, flags);

        // 1. Paint tiles column-by-column strictly following the live ground surface (never a flat pad!)
        for (int wz = minZ; wz <= maxZ; wz++) {
            for (int wx = minX; wx <= maxX; wx++) {
                byte tile = plan.tileAt(wx, wz);
                if (tile == SettlementPlan.TILE_NONE) continue;
                long colSeed = plan.seed ^ ((long) wx * 341873128712L) ^ ((long) wz * 132897987541L);
                RandomSource rng = RandomSource.create(colSeed);

                switch (tile) {
                    case SettlementPlan.TILE_SQUARE -> placeSquareColumn(level, plan, pal, wx, wz, clip, rng, flags);
                    case SettlementPlan.TILE_CRAFT_SQUARE -> placeCraftSquareColumn(level, plan, pal, wx, wz, clip, rng, flags);
                    case SettlementPlan.TILE_MAIN_ROAD -> placeRoadColumn(level, plan, pal, wx, wz, true, false, clip, rng, flags);
                    case SettlementPlan.TILE_LANE -> placeRoadColumn(level, plan, pal, wx, wz, false, false, clip, rng, flags);
                    case SettlementPlan.TILE_APPROACH_ROAD -> placeRoadColumn(level, plan, pal, wx, wz, false, true, clip, rng, flags);
                    case SettlementPlan.TILE_BRIDGE -> placeBridgeColumn(level, plan, pal, wx, wz, clip, flags);
                    case SettlementPlan.TILE_FARM -> placeFarmColumn(level, plan, pal, wx, wz, clip, rng, flags);
                    case SettlementPlan.TILE_ORCHARD -> {
                        if (!isOrchardTreeCenter(wx, wz)) placeOrchardColumn(level, plan, pal, wx, wz, clip, rng, flags);
                    }
                    case SettlementPlan.TILE_PEN -> placePenColumn(level, plan, pal, wx, wz, clip, rng, flags);
                    case SettlementPlan.TILE_PALISADE -> placePalisadeColumn(level, plan, pal, wx, wz, clip, rng, flags);
                    case SettlementPlan.TILE_HEDGE -> placeHedgeColumn(level, plan, pal, wx, wz, clip, rng, flags);
                    case SettlementPlan.TILE_STONE_WALL -> placeStoneWallColumn(level, plan, pal, wx, wz, 6, clip, rng, flags);
                    case SettlementPlan.TILE_INNER_WALL -> placeStoneWallColumn(level, plan, pal, wx, wz, 5, clip, rng, flags);
                    default -> {}
                }
            }
        }

        // 1b. Orchard trees: a canopy reaches 2 blocks past its trunk, so also plant trees whose trunk is in a
        //     neighbouring chunk (the clip keeps only this chunk's leaves). Without this every orchard tree on a
        //     chunk border lost half its crown.
        int ominX = Math.max(plan.mapOriginX, minX - 2), omaxX = Math.min(plan.mapOriginX + plan.mapSize - 1, maxX + 2);
        int ominZ = Math.max(plan.mapOriginZ, minZ - 2), omaxZ = Math.min(plan.mapOriginZ + plan.mapSize - 1, maxZ + 2);
        for (int wz = ominZ; wz <= omaxZ; wz++) {
            for (int wx = ominX; wx <= omaxX; wx++) {
                if (!isOrchardTreeCenter(wx, wz) || plan.tileAt(wx, wz) != SettlementPlan.TILE_ORCHARD) continue;
                long colSeed = plan.seed ^ ((long) wx * 341873128712L) ^ ((long) wz * 132897987541L);
                placeOrchardColumn(level, plan, pal, wx, wz, clip, RandomSource.create(colSeed), flags);
            }
        }

        // 2. Square landmarks: Well, Notice Board, Benches, Lamps, Cart Yard wagon
        buildWell(level, pal, plan.wellPos, clip, flags);
        buildNoticeBoard(level, pal, plan.noticeBoardPos, clip, flags);
        buildCartYardProps(level, pal, plan.cartYardCenter, clip, flags);

        for (BlockPos lamp : plan.lampSpots) {
            buildStreetLamp(level, pal, lamp, clip, flags);
        }
        for (BlockPos bench : plan.benchSpots) {
            buildBench(level, pal, bench, plan.squareCenter, clip, flags);
        }
    }

    static int findNaturalGroundY(LevelAccessor level, int wx, int wz, int fallbackY) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz) - 1;
        if (top < 50 || top > 260) return fallbackY;
        // Walk down through foliage/logs/flowers/snow to find real terrain soil/rock
        int y = Math.min(top, fallbackY + 14);
        int floor = Math.max(52, fallbackY - 12);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        while (y > floor) {
            BlockState st = level.getBlockState(m.set(wx, y, wz));
            if (isTerrainGround(st)) return y;
            y--;
        }
        return fallbackY;
    }

    static boolean isTerrainGround(BlockState st) {
        return st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.DIRT) || st.is(Blocks.COARSE_DIRT)
                || st.is(Blocks.PODZOL) || st.is(Blocks.ROOTED_DIRT) || st.is(Blocks.SAND)
                || st.is(Blocks.RED_SAND) || st.is(Blocks.GRAVEL) || st.is(Blocks.STONE)
                || st.is(Blocks.COBBLESTONE) || st.is(Blocks.STONE_BRICKS) || st.is(Blocks.ANDESITE)
                || st.is(Blocks.DIRT_PATH) || st.is(Blocks.MUD) || st.is(Blocks.MUD_BRICKS)
                || st.is(Blocks.FARMLAND) || st.is(Blocks.MOSS_BLOCK);
    }

    private static void placeSquareColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                          int wx, int wz, @Nullable BoundingBox clip, RandomSource rng, int flags) {
        // Gently blend market square height between natural ground and squareCenter.y so the central plaza is walkable
        int natY = findNaturalGroundY(level, wx, wz, plan.squareCenter.getY());
        double d = Math.hypot(wx - plan.squareCenter.getX(), wz - plan.squareCenter.getZ());
        int y = d <= 8.0 ? plan.squareCenter.getY()
                : (int) Math.round(plan.squareCenter.getY() + (natY - plan.squareCenter.getY()) * Math.min(1.0, (d - 8.0) / 8.0));

        set(level, clip, wx, y, wz, pal.plazaStone(rng), flags);
        fillUnder(level, clip, wx, y, wz, Blocks.DIRT.defaultBlockState(), flags);
        // Where the plaza sits below the hill, clear all the way up through the natural ground (plus headroom);
        // a fixed 5 left a dirt overhang along the uphill edge of the square.
        clearRoadHeadroom(level, clip, wx, y, wz, Math.max(5, natY - y + 3), flags);
    }

    private static void placeRoadColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                        int wx, int wz, boolean mainRoad, boolean approachFade,
                                        @Nullable BoundingBox clip, RandomSource rng, int flags) {
        if (approachFade) {
            double dist = Math.hypot(wx - plan.squareCenter.getX(), wz - plan.squareCenter.getZ());
            double fadeProb = Math.max(0.15, 1.0 - (dist - (plan.plannedRadius - 6)) / 24.0);
            if (rng.nextDouble() > fadeProb) return; // Organic fade into dirt/grass!
        }

        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        if (level.getBlockState(new BlockPos(wx, y, wz)).getFluidState().isSource()) return;

        BlockState surface = approachFade
                ? (rng.nextBoolean() ? pal.roadWear() : pal.roadMain())
                : pal.roadBlock(rng, mainRoad);
        set(level, clip, wx, y, wz, surface, flags);
        fillUnder(level, clip, wx, y, wz, Blocks.DIRT.defaultBlockState(), flags);
        clearRoadHeadroom(level, clip, wx, y, wz, 4, flags);

        // Place gentle cobble/stone stair step when adjacent road tile climbs by 1 block
        if (!approachFade) {
            Direction[] dirs = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
            for (Direction dir : dirs) {
                int nx = wx + dir.getStepX();
                int nz = wz + dir.getStepZ();
                byte nt = plan.tileAt(nx, nz);
                if (nt == SettlementPlan.TILE_MAIN_ROAD || nt == SettlementPlan.TILE_LANE || nt == SettlementPlan.TILE_SQUARE) {
                    int ny = plan.heightAt(nx, nz);
                    if (ny == y + 1 && rng.nextInt(2) == 0) {
                        set(level, clip, wx, y + 1, wz, pal.slabStepBlock().defaultBlockState()
                                .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
                        break;
                    }
                }
            }
        }
    }

    private static void placeBridgeColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                          int wx, int wz, @Nullable BoundingBox clip, int flags) {
        int deckY = Math.max(65, Math.min(plan.squareCenter.getY(), 66));
        set(level, clip, wx, deckY, wz, pal.bridgePlanks(), flags);
        clearRoadHeadroom(level, clip, wx, deckY, wz, 4, flags);

        // Bridge railings on outer edge tiles facing water/non-bridge
        boolean edge = plan.tileAt(wx + 1, wz) != SettlementPlan.TILE_BRIDGE
                || plan.tileAt(wx - 1, wz) != SettlementPlan.TILE_BRIDGE
                || plan.tileAt(wx, wz + 1) != SettlementPlan.TILE_BRIDGE
                || plan.tileAt(wx, wz - 1) != SettlementPlan.TILE_BRIDGE;
        boolean onRoadNeighbor = plan.tileAt(wx + 1, wz) == SettlementPlan.TILE_MAIN_ROAD
                || plan.tileAt(wx - 1, wz) == SettlementPlan.TILE_MAIN_ROAD
                || plan.tileAt(wx, wz + 1) == SettlementPlan.TILE_MAIN_ROAD
                || plan.tileAt(wx, wz - 1) == SettlementPlan.TILE_MAIN_ROAD
                || plan.tileAt(wx + 1, wz) == SettlementPlan.TILE_LANE
                || plan.tileAt(wx - 1, wz) == SettlementPlan.TILE_LANE
                || plan.tileAt(wx, wz + 1) == SettlementPlan.TILE_LANE
                || plan.tileAt(wx, wz - 1) == SettlementPlan.TILE_LANE;

        if (edge && !onRoadNeighbor) {
            set(level, clip, wx, deckY + 1, wz, pal.bridgeFence(), flags);
            // Stone bridge pier every 4 blocks down into the riverbed
            if ((wx + wz) % 4 == 0) {
                for (int dy = -1; dy >= -14; dy--) {
                    BlockPos p = new BlockPos(wx, deckY + dy, wz);
                    if (clip != null && !clip.isInside(p)) continue;
                    BlockState cur = level.getBlockState(p);
                    if (cur.isSolid() && cur.getFluidState().isEmpty()) break;
                    set(level, clip, wx, deckY + dy, wz, pal.foundationAlt(), flags);
                }
            }
        }
    }

    /** Terraced crop field following the exact terrain slope step-by-step with timber/stone borders! */
    private static void placeFarmColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                        int wx, int wz, @Nullable BoundingBox clip, RandomSource rng, int flags) {
        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        boolean border = plan.tileAt(wx + 1, wz) != SettlementPlan.TILE_FARM
                || plan.tileAt(wx - 1, wz) != SettlementPlan.TILE_FARM
                || plan.tileAt(wx, wz + 1) != SettlementPlan.TILE_FARM
                || plan.tileAt(wx, wz - 1) != SettlementPlan.TILE_FARM;
        clearRoadHeadroom(level, clip, wx, y, wz, 3, flags);
        if (border) {
            set(level, clip, wx, y, wz, pal.frameLog(), flags);
            if (rng.nextInt(5) == 0) {
                set(level, clip, wx, y + 1, wz, pal.fenceBlock().defaultBlockState(), flags);
            }
            return;
        }
        // Check if neighboring farm tile drops height -> place neat stone terrace edge
        int hE = plan.heightAt(wx + 1, wz);
        int hS = plan.heightAt(wx, wz + 1);
        if (Math.abs(hE - y) >= 2 || Math.abs(hS - y) >= 2) {
            set(level, clip, wx, y, wz, pal.foundationMain(), flags);
            fillUnder(level, clip, wx, y, wz, pal.foundationMain(), flags);
            return;
        }
        if (Math.floorMod(wx, 5) == 0 && Math.floorMod(wz, 5) == 0) {
            set(level, clip, wx, y, wz, Blocks.WATER.defaultBlockState(), flags);
            fillUnder(level, clip, wx, y, wz, Blocks.DIRT.defaultBlockState(), flags);
            return;
        }
        set(level, clip, wx, y, wz, Blocks.FARMLAND.defaultBlockState(), flags);
        fillUnder(level, clip, wx, y, wz, Blocks.DIRT.defaultBlockState(), flags);
        int cropPick = Math.floorMod((wx / 12) + (wz / 12), 4);
        Block cropBlock = switch (cropPick) {
            case 0 -> Blocks.WHEAT;
            case 1 -> Blocks.CARROTS;
            case 2 -> Blocks.POTATOES;
            default -> Blocks.WHEAT;
        };
        if (cropBlock instanceof CropBlock cb) {
            int maxAge = cb.getMaxAge();
            int age = Math.max(1, maxAge - rng.nextInt(3));
            set(level, clip, wx, y + 1, wz, cb.getStateForAge(age), flags);
        }
    }

    private static boolean isOrchardTreeCenter(int wx, int wz) {
        return Math.floorMod(wx, 5) == 2 && Math.floorMod(wz, 5) == 2;
    }

    private static void placeOrchardColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                           int wx, int wz, @Nullable BoundingBox clip, RandomSource rng, int flags) {
        // Was a hard-coded fallback of 64: above y=78 the search started inside the hill and buried the trees.
        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        if (isOrchardTreeCenter(wx, wz)) {
            // Plant a tidy orchard tree
            int h = 4 + rng.nextInt(2);
            for (int dy = 1; dy <= h; dy++) {
                set(level, clip, wx, y + dy, wz, pal.treeLog(), flags);
            }
            BlockState leaves = pal.treeLeaves().hasProperty(LeavesBlock.PERSISTENT)
                    ? pal.treeLeaves().setValue(LeavesBlock.PERSISTENT, true) : pal.treeLeaves();
            for (int dy = h - 1; dy <= h + 1; dy++) {
                int r = dy == h + 1 ? 1 : 2;
                for (int dz = -r; dz <= r; dz++) {
                    for (int dx = -r; dx <= r; dx++) {
                        if (Math.abs(dx) == r && Math.abs(dz) == r && dy == h + 1) continue;
                        if (dx == 0 && dz == 0 && dy <= h) continue;
                        set(level, clip, wx + dx, y + dy, wz + dz, leaves, flags);
                    }
                }
            }
        } else if (rng.nextInt(6) == 0) {
            set(level, clip, wx, y + 1, wz, rng.nextBoolean() ? pal.flowerA() : pal.flowerB(), flags);
        }
    }

    private static void placePenColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                       int wx, int wz, @Nullable BoundingBox clip, RandomSource rng, int flags) {
        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        boolean border = plan.tileAt(wx + 1, wz) != SettlementPlan.TILE_PEN
                || plan.tileAt(wx - 1, wz) != SettlementPlan.TILE_PEN
                || plan.tileAt(wx, wz + 1) != SettlementPlan.TILE_PEN
                || plan.tileAt(wx, wz - 1) != SettlementPlan.TILE_PEN;
        if (border) {
            set(level, clip, wx, y + 1, wz, pal.fenceBlock().defaultBlockState(), flags);
        } else if (rng.nextInt(7) == 0) {
            set(level, clip, wx, y, wz, Blocks.COARSE_DIRT.defaultBlockState(), flags);
        } else if (rng.nextInt(22) == 0) {
            set(level, clip, wx, y + 1, wz, Blocks.HAY_BLOCK.defaultBlockState(), flags);
        }
    }

    private static void placePalisadeColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                            int wx, int wz, @Nullable BoundingBox clip, RandomSource rng, int flags) {
        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        int h = 3 + rng.nextInt(2);
        for (int dy = 1; dy <= h; dy++) {
            set(level, clip, wx, y + dy, wz, pal.frameLog(), flags);
        }
        set(level, clip, wx, y + h + 1, wz, pal.fenceBlock().defaultBlockState(), flags);
    }

    private static void placeHedgeColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                         int wx, int wz, @Nullable BoundingBox clip, RandomSource rng, int flags) {
        if (rng.nextInt(6) == 0) return; // Organic gaps so hedges fade naturally into meadow
        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        BlockState leaf = pal.hedgeLeaves().hasProperty(LeavesBlock.PERSISTENT)
                ? pal.hedgeLeaves().setValue(LeavesBlock.PERSISTENT, true) : pal.hedgeLeaves();
        set(level, clip, wx, y + 1, wz, leaf, flags);
        if (rng.nextBoolean()) set(level, clip, wx, y + 2, wz, leaf, flags);
    }

    /** Secondary Craft Square paving for Tier 2+ towns, strictly following the natural slope. */
    private static void placeCraftSquareColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                               int wx, int wz, @Nullable BoundingBox clip, RandomSource rng, int flags) {
        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        if (level.getBlockState(new BlockPos(wx, y, wz)).getFluidState().isSource()) return;
        set(level, clip, wx, y, wz, pal.plazaStone(rng), flags);
        fillUnder(level, clip, wx, y, wz, Blocks.DIRT.defaultBlockState(), flags);
        clearRoadHeadroom(level, clip, wx, y, wz, 4, flags);
    }

    /**
     * Terrain-following stone curtain wall (Tiers 2–4): steps cleanly up/down hills with battlements
     * and stops at water/cliffs (never cuts across them). TODO(claude-art): restyle wall merlons &amp; buttresses.
     */
    private static void placeStoneWallColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                             int wx, int wz, int wallHeight, @Nullable BoundingBox clip,
                                             RandomSource rng, int flags) {
        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        if (level.getBlockState(new BlockPos(wx, y, wz)).getFluidState().isSource()) return;
        if (!level.getFluidState(new BlockPos(wx, y + 1, wz)).isEmpty()) return;

        // Short foundation under the wall so it seats into sloped soil (capped at 3 blocks)
        for (int dy = 0; dy >= -3; dy--) {
            BlockPos p = new BlockPos(wx, y + dy, wz);
            if (clip != null && !clip.isInside(p)) continue;
            if (dy < 0) {
                BlockState cur = level.getBlockState(p);
                if (!cur.canBeReplaced() && cur.getFluidState().isEmpty() && cur.isSolid()) break;
            }
            set(level, clip, wx, y + dy, wz, pal.foundationAlt(), flags);
        }
        // Main stone wall body
        for (int dy = 1; dy <= wallHeight; dy++) {
            BlockState st = (dy == wallHeight) ? pal.foundationAlt() : pal.foundation(rng);
            set(level, clip, wx, y + dy, wz, st, flags);
        }
        // Outer battlement crenelations on edge wall tiles
        byte tileKind = plan.tileAt(wx, wz);
        boolean outerEdge = plan.tileAt(wx + 1, wz) != tileKind
                || plan.tileAt(wx - 1, wz) != tileKind
                || plan.tileAt(wx, wz + 1) != tileKind
                || plan.tileAt(wx, wz - 1) != tileKind;
        if (outerEdge && ((wx + wz) & 1) == 0) {
            set(level, clip, wx, y + wallHeight + 1, wz, pal.foundationAlt(), flags);
        } else {
            set(level, clip, wx, y + wallHeight + 1, wz, Blocks.AIR.defaultBlockState(), flags);
        }
        set(level, clip, wx, y + wallHeight + 2, wz, Blocks.AIR.defaultBlockState(), flags);
    }

    // ------------------------------------------------------------------ Square & yard props

    private static void buildWell(LevelAccessor level, BiomeCivPalette pal, BlockPos pos,
                                  @Nullable BoundingBox clip, int flags) {
        int ox = pos.getX(), oy = findNaturalGroundY(level, pos.getX(), pos.getZ(), pos.getY()), oz = pos.getZ();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean rim = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                set(level, clip, ox + dx, oy, oz + dz, rim ? pal.foundationAlt() : Blocks.WATER.defaultBlockState(), flags);
                set(level, clip, ox + dx, oy - 1, oz + dz, rim ? pal.foundationAlt() : Blocks.WATER.defaultBlockState(), flags);
                set(level, clip, ox + dx, oy - 2, oz + dz, pal.foundationAlt(), flags);
                if (rim) {
                    set(level, clip, ox + dx, oy + 1, oz + dz, pal.chimneyWall(), flags);
                } else {
                    set(level, clip, ox + dx, oy + 1, oz + dz, Blocks.AIR.defaultBlockState(), flags);
                }
            }
        }
        set(level, clip, ox - 1, oy + 2, oz - 1, pal.fenceBlock().defaultBlockState(), flags);
        set(level, clip, ox + 1, oy + 2, oz - 1, pal.fenceBlock().defaultBlockState(), flags);
        set(level, clip, ox - 1, oy + 2, oz + 1, pal.fenceBlock().defaultBlockState(), flags);
        set(level, clip, ox + 1, oy + 2, oz + 1, pal.fenceBlock().defaultBlockState(), flags);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, clip, ox + dx, oy + 3, oz + dz, pal.roofSlabA().defaultBlockState()
                        .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
            }
        }
    }

    private static void buildNoticeBoard(LevelAccessor level, BiomeCivPalette pal, BlockPos pos,
                                         @Nullable BoundingBox clip, int flags) {
        int ox = pos.getX(), oy = findNaturalGroundY(level, pos.getX(), pos.getZ(), pos.getY()), oz = pos.getZ();
        set(level, clip, ox, oy + 1, oz, pal.frameLog(), flags);
        set(level, clip, ox, oy + 2, oz, pal.frameLog(), flags);
        set(level, clip, ox + 2, oy + 1, oz, pal.frameLog(), flags);
        set(level, clip, ox + 2, oy + 2, oz, pal.frameLog(), flags);
        set(level, clip, ox + 1, oy + 2, oz, pal.wallPrimary(), flags);
        set(level, clip, ox + 1, oy + 2, oz - 1, Blocks.OAK_WALL_SIGN.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), flags);
        for (int dx = 0; dx <= 2; dx++) {
            set(level, clip, ox + dx, oy + 3, oz, pal.roofSlabA().defaultBlockState()
                    .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
        }
        set(level, clip, ox + 1, oy + 1, oz, Blocks.LANTERN.defaultBlockState(), flags);
    }

    private static void buildStreetLamp(LevelAccessor level, BiomeCivPalette pal, BlockPos pos,
                                        @Nullable BoundingBox clip, int flags) {
        int ox = pos.getX(), oy = findNaturalGroundY(level, pos.getX(), pos.getZ(), pos.getY()), oz = pos.getZ();
        set(level, clip, ox, oy + 1, oz, pal.chimneyWall(), flags);
        set(level, clip, ox, oy + 2, oz, pal.fenceBlock().defaultBlockState(), flags);
        set(level, clip, ox, oy + 3, oz, pal.fenceBlock().defaultBlockState(), flags);
        set(level, clip, ox, oy + 4, oz, Blocks.LANTERN.defaultBlockState(), flags);
    }

    private static void buildBench(LevelAccessor level, BiomeCivPalette pal, BlockPos pos, BlockPos faceTarget,
                                   @Nullable BoundingBox clip, int flags) {
        int ox = pos.getX(), oy = findNaturalGroundY(level, pos.getX(), pos.getZ(), pos.getY()), oz = pos.getZ();
        Direction face = Math.abs(faceTarget.getX() - ox) >= Math.abs(faceTarget.getZ() - oz)
                ? (faceTarget.getX() >= ox ? Direction.EAST : Direction.WEST)
                : (faceTarget.getZ() >= oz ? Direction.SOUTH : Direction.NORTH);
        Direction side = face.getClockWise();
        BlockState seat = pal.roofStairsB().defaultBlockState()
                .setValue(StairBlock.FACING, face.getOpposite())
                .setValue(StairBlock.HALF, Half.BOTTOM);
        set(level, clip, ox, oy + 1, oz, seat, flags);
        set(level, clip, ox + side.getStepX(), oy + 1, oz + side.getStepZ(), seat, flags);
    }

    private static void buildCartYardProps(LevelAccessor level, BiomeCivPalette pal, BlockPos pos,
                                           @Nullable BoundingBox clip, int flags) {
        int ox = pos.getX(), oy = findNaturalGroundY(level, pos.getX(), pos.getZ(), pos.getY()), oz = pos.getZ();
        // Ground apron + wooden cargo wagon with wheels, barrels, and hay bales
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                set(level, clip, ox + dx, oy, oz + dz, Blocks.COARSE_DIRT.defaultBlockState(), flags);
                clearRoadHeadroom(level, clip, ox + dx, oy, oz + dz, 3, flags);
            }
        }
        // Wagon wheels & bed
        set(level, clip, ox - 1, oy + 1, oz - 1, Blocks.DARK_OAK_LOG.defaultBlockState(), flags);
        set(level, clip, ox + 1, oy + 1, oz - 1, Blocks.DARK_OAK_LOG.defaultBlockState(), flags);
        set(level, clip, ox - 1, oy + 1, oz + 1, Blocks.DARK_OAK_LOG.defaultBlockState(), flags);
        set(level, clip, ox + 1, oy + 1, oz + 1, Blocks.DARK_OAK_LOG.defaultBlockState(), flags);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, clip, ox + dx, oy + 2, oz + dz, pal.roofSlabB().defaultBlockState()
                        .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
            }
        }
        set(level, clip, ox, oy + 3, oz, Blocks.HAY_BLOCK.defaultBlockState(), flags);
        set(level, clip, ox + 1, oy + 3, oz, Blocks.BARREL.defaultBlockState(), flags);
        set(level, clip, ox - 2, oy + 1, oz + 2, Blocks.HAY_BLOCK.defaultBlockState(), flags);
        set(level, clip, ox + 2, oy + 1, oz - 2, pal.fenceBlock().defaultBlockState(), flags);
    }

    private static void fillUnder(LevelAccessor level, @Nullable BoundingBox clip, int wx, int y, int wz,
                                  BlockState fill, int flags) {
        for (int dy = -1; dy >= -5; dy--) {
            BlockPos p = new BlockPos(wx, y + dy, wz);
            if (clip != null && !clip.isInside(p)) continue;
            BlockState cur = level.getBlockState(p);
            if (!cur.canBeReplaced() && cur.getFluidState().isEmpty() && cur.isSolid()) break;
            set(level, clip, wx, y + dy, wz, fill, flags);
        }
    }

    private static void clearRoadHeadroom(LevelAccessor level, @Nullable BoundingBox clip, int wx, int y, int wz,
                                          int height, int flags) {
        for (int dy = 1; dy <= height; dy++) {
            BlockPos p = new BlockPos(wx, y + dy, wz);
            if (clip != null && !clip.isInside(p)) continue;
            BlockState cur = level.getBlockState(p);
            if (!cur.isAir() && !cur.is(ModBlocks.AWAKENING_CRYSTAL.get()) && !cur.is(ModBlocks.WAYPOINT_STONE.get())) {
                set(level, clip, wx, y + dy, wz, Blocks.AIR.defaultBlockState(), flags);
            }
        }
    }

    private static void set(LevelAccessor level, @Nullable BoundingBox clip, int x, int y, int z,
                            BlockState state, int flags) {
        if (clip != null && !clip.isInside(x, y, z)) return;
        level.setBlock(new BlockPos(x, y, z), state, flags);
    }
}
