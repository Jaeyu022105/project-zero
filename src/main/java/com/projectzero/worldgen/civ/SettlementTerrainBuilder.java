package com.projectzero.worldgen.civ;

import com.projectzero.city.RoadMarkingBlock;
import com.projectzero.city.StreetLightBlock;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModCity;
import net.minecraft.world.level.block.PipeBlock;
import com.projectzero.city.PromenadeLampPostBlock;
import com.projectzero.city.QuayRibBlock;
import com.projectzero.city.FacingPropBlock;
import com.projectzero.city.WagonBedBlock;
import com.projectzero.registry.ModStreetscape;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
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
                if (plan.stationStreet.containsKey(SettlementPlan.columnKey(wx, wz))) continue; // Paved below, on its own slope.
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
                    case SettlementPlan.TILE_FOOTPATH -> placeFootpathColumn(level, plan, pal, wx, wz, clip, rng, flags);
                    case SettlementPlan.TILE_TERRACE_WALL -> placeTerraceWallColumn(level, plan, pal, wx, wz, clip, rng, flags);
                    case SettlementPlan.TILE_STAIR_LANE -> placeStairLaneColumn(level, plan, pal, wx, wz, clip, rng, flags);
                    case SettlementPlan.TILE_QUAY_PROMENADE -> placeQuayPromenadeColumn(level, plan, pal, wx, wz, clip, rng, flags);
                    default -> {}
                }
            }
        }

        // 1a. The street from the station's entrance into town.
        placeStationStreet(level, plan, pal, clip, flags);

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

        // 1c. Trees the townsfolk planted (square, street verges, yards); crowns reach into neighbouring chunks.
        placePlantedTrees(level, plan, pal, clip, flags);

        // 1d. Railings on harbour walls, terrace walls and street edges above a drop (Tier 3-4, §34).
        if (plan.paved()) {
            for (int wz = minZ; wz <= maxZ; wz++) for (int wx = minX; wx <= maxX; wx++) placeRailing(level, plan, wx, wz, clip, flags);
        }

        // 2. Square landmarks: Well, Notice Board, Benches, Lamps, Cart Yard wagon
        //    Each prop reads the ground height at its own spot, so only build the ones that touch this chunk.
        //    A worldgen region can only read a few chunks around the one being decorated; a City's road lamps
        //    reach hundreds of blocks out, and reading one of those crashed world creation (2026-12-13).
        int settingR = SettlementPlan.crystalSettingRadius(plan.tier);
        if (touchesClip(clip, plan.squareCenter, settingR + 1)) buildCrystalSetting(level, plan, pal, clip, flags);
        if (touchesClip(clip, plan.wellPos, 2)) buildWell(level, pal, plan.wellPos, clip, flags);
        if (touchesClip(clip, plan.noticeBoardPos, 3)) buildNoticeBoard(level, pal, plan.noticeBoardPos, clip, flags);
        if (touchesClip(clip, plan.cartYardCenter, 4)) buildCartYardProps(level, pal, plan.cartYardCenter, clip, flags);

        for (BlockPos lamp : plan.lampSpots) {
            if (touchesClip(clip, lamp, 1)) buildStreetLamp(level, plan, pal, lamp, clip, flags);
        }
        for (BlockPos bench : plan.benchSpots) {
            if (touchesClip(clip, bench, 2)) buildBench(level, pal, bench, plan.squareCenter, clip, flags);
        }
        // Tier 3-4 city entry arches and plaza/street props (strictly clip-checked for 3x3 chunk safety)
        for (SettlementPlan.StreetArch arch : plan.streetArches) {
            if (touchesClip(clip, new BlockPos(arch.x(), arch.y(), arch.z()), 7)) {
                buildStreetArch(level, pal, arch, clip, flags);
            }
        }
        for (SettlementPlan.PlazaProp prop : plan.plazaProps) {
            int r = (prop.kind() == SettlementPlan.PropKind.FOUNTAIN) ? 3 : 2;
            if (touchesClip(clip, new BlockPos(prop.x(), prop.y(), prop.z()), r)) {
                buildPlazaProp(level, pal, prop, clip, flags);
            }
        }
        SkywalkPlanner.place(level, plan, clip);
    }

    /** True when a prop of half-size {@code r} around {@code pos} overlaps {@code clip} (null = live build). */
    private static boolean touchesClip(@Nullable BoundingBox clip, @Nullable BlockPos pos, int r) {
        if (pos == null) return false;
        if (clip == null) return true;
        return pos.getX() + r >= clip.minX() && pos.getX() - r <= clip.maxX()
                && pos.getZ() + r >= clip.minZ() && pos.getZ() - r <= clip.maxZ();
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
            // Mycelium, clay, tuff and the like are ground too, and so is a tree's root lying in the soil: going past
            // them put the road one block down there, a pit in every patch (owner playtest 2026-12-24).
            if (y <= fallbackY + 1 && (TreeGround.isNaturalGround(st) || TreeGround.isRoot(level, m, st, p -> true))) return y;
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
                || st.is(Blocks.FARMLAND) || st.is(Blocks.MOSS_BLOCK)
                || st.is(ModCity.ASPHALT.get()) || st.is(ModCity.ASPHALT_LINE.get()) || st.is(ModCity.PAVING_SLABS.get())
                || st.is(ModStreetscape.QUAY_CONCRETE.get());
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
        if (placeBridgeLanding(level, plan, pal, wx, wz, mainRoad || approachFade, clip, flags)) return;
        if (approachFade) {
            double dist = Math.hypot(wx - plan.squareCenter.getX(), wz - plan.squareCenter.getZ());
            double fadeProb = Math.max(0.15, 1.0 - (dist - (plan.plannedRadius - 6)) / 24.0);
            if (rng.nextDouble() > fadeProb) return; // Organic fade into dirt/grass!
        }

        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        if (level.getBlockState(new BlockPos(wx, y, wz)).getFluidState().isSource()) return;

        // Tier 3-4 streets (§16j mid-century city): asphalt carriageway with a dashed centre line, raised paving
        // along the kerb edge; lanes are plain asphalt. Slopes step with asphalt slabs instead of full blocks.
        if (plan.paved() && !approachFade) {
            if (isBroadWater(level, wx, wz)) return; // the street stops at the harbour wall, not on the seabed
            boolean kerbEdge = mainRoad && isMainRoadKerbEdge(plan, wx, wz);
            BlockState citySurface;
            if (kerbEdge) {
                citySurface = (plan.modern ? ModCity.PAVING_SLABS.get() : Blocks.POLISHED_ANDESITE).defaultBlockState();
            } else if (!plan.modern) {
                citySurface = setts(rng); // the kingdom's streets: worn stone setts (§36c)
            } else {
                Direction.Axis line = mainRoad ? centreLineAxis(plan, wx, wz) : null;
                citySurface = line != null
                        ? ModCity.ASPHALT_LINE.get().defaultBlockState().setValue(RoadMarkingBlock.AXIS, line)
                        : ModCity.ASPHALT.get().defaultBlockState();
            }
            set(level, clip, wx, y, wz, citySurface, flags);
            fillUnder(level, clip, wx, y, wz, Blocks.COBBLESTONE.defaultBlockState(), flags);
            clearRoadHeadroom(level, clip, wx, y, wz, 5, flags);
            if (kerbEdge && !nearCrossingOrDoor(plan, wx, wz)) {
                set(level, clip, wx, y + 1, wz, (plan.modern ? ModCity.PAVING_SLAB.get() : Blocks.POLISHED_ANDESITE_SLAB).defaultBlockState()
                        .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
            } else if (!kerbEdge) {
                Direction[] dirs = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
                for (Direction dir : dirs) {
                    int nx = wx + dir.getStepX();
                    int nz = wz + dir.getStepZ();
                    byte nt = plan.tileAt(nx, nz);
                    if (nt == SettlementPlan.TILE_MAIN_ROAD || nt == SettlementPlan.TILE_LANE || nt == SettlementPlan.TILE_SQUARE
                            || (plan.modern && plan.tier >= 3 && (nt == SettlementPlan.TILE_STAIR_LANE || nt == SettlementPlan.TILE_FOOTPATH))) {
                        Integer tHalf = (plan.modern && plan.tier >= 3) ? plan.terraceHeights.get(SettlementPlan.columnKey(nx, nz)) : null;
                        int ny = tHalf != null ? Math.floorDiv(tHalf, 2)
                                : (plan.modern && plan.tier >= 3 ? findNaturalGroundY(level, nx, nz, plan.heightAt(nx, nz)) : plan.heightAt(nx, nz));
                        if (ny == y + 1 || (tHalf != null && tHalf == y * 2 + 1)) {
                            set(level, clip, wx, y + 1, wz, (plan.modern ? ModCity.ASPHALT_SLAB.get() : Blocks.STONE_BRICK_SLAB).defaultBlockState()
                                    .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
                            break;
                        }
                    }
                }
            }
            return;
        }

        BlockState surface = approachFade
                ? (rng.nextBoolean() ? pal.roadWear() : pal.roadMain())
                : pal.roadBlock(rng, mainRoad);
        set(level, clip, wx, y, wz, surface, flags);
        fillUnder(level, clip, wx, y, wz, Blocks.DIRT.defaultBlockState(), flags);
        clearRoadHeadroom(level, clip, wx, y, wz, 4, flags);

        // A modern city's approach road climbs in half steps too, so its bicycles never meet a kerb of a whole block.
        if (approachFade && plan.modern && plan.tier >= 3) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int nx = wx + dir.getStepX(), nz = wz + dir.getStepZ();
                byte nt = plan.tileAt(nx, nz);
                if (nt != SettlementPlan.TILE_APPROACH_ROAD && nt != SettlementPlan.TILE_MAIN_ROAD && nt != SettlementPlan.TILE_LANE) continue;
                if (findNaturalGroundY(level, nx, nz, plan.heightAt(nx, nz)) == y + 1) {
                    set(level, clip, wx, y + 1, wz, pal.slabStepBlock().defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
                    break;
                }
            }
        }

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

    /**
     * Paves one column where a street or path meets a bridge, at the height the plan ramps it to (see
     * {@link SettlementPlan#bridgeLandings}), so stepping onto the deck never takes a jump. Returns false if this
     * column is not part of a landing.
     */
    private static boolean placeBridgeLanding(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal, int wx, int wz,
                                              boolean mainRoad, @Nullable BoundingBox clip, int flags) {
        Integer half = plan.bridgeLandings.get(SettlementPlan.columnKey(wx, wz));
        if (half == null) return false;
        RandomSource rng = RandomSource.create(plan.seed ^ ((long) wx * 341873128712L) ^ ((long) wz * 132897987541L));
        BlockState surface = plan.tileAt(wx, wz) == SettlementPlan.TILE_CRAFT_SQUARE ? pal.plazaStone(rng) : streetSurface(plan, pal, rng, mainRoad);
        paveAt(level, plan, pal, wx, wz, half, findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz)), surface, clip, flags);
        return true;
    }

    private static BlockState streetSurface(SettlementPlan plan, BiomeCivPalette pal, RandomSource rng, boolean mainRoad) {
        return !plan.paved() ? pal.roadBlock(rng, mainRoad) : plan.modern ? ModCity.ASPHALT.get().defaultBlockState() : setts(rng);
    }

    /** Paves one column at a planned height in half blocks, filling under it and clearing the land {@code natY} above it. */
    private static void paveAt(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal, int wx, int wz, int half, int natY,
                               BlockState surface, @Nullable BoundingBox clip, int flags) {
        int y = Math.floorDiv(half, 2);
        set(level, clip, wx, y, wz, surface, flags);
        fillUnder(level, clip, wx, y, wz, (plan.paved() ? Blocks.COBBLESTONE : Blocks.DIRT).defaultBlockState(), flags);
        clearRoadHeadroom(level, clip, wx, y, wz, Math.max(4, natY - y + 3), flags);
        if (Math.floorMod(half, 2) == 1) {
            set(level, clip, wx, y + 1, wz, (plan.modern ? ModCity.ASPHALT_SLAB.get() : pal.slabStepBlock()).defaultBlockState()
                    .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
        }
    }

    /**
     * The street from the station into town ({@link SettlementPlan#stationStreet}): paved at its planned heights, with
     * the land beside it eased up or down to it one block per step.
     */
    private static void placeStationStreet(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                           @Nullable BoundingBox clip, int flags) {
        int reach = SettlementPlan.STREET_VERGE;
        java.util.Map<Long, int[]> verge = new java.util.HashMap<>();
        for (var e : plan.stationStreet.entrySet()) {
            int x = SettlementPlan.columnX(e.getKey()), z = SettlementPlan.columnZ(e.getKey());
            if (clip != null && (x < clip.minX() - reach || x > clip.maxX() + reach
                    || z < clip.minZ() - reach || z > clip.maxZ() + reach)) continue;
            for (int dz = -reach; dz <= reach; dz++) {
                for (int dx = -reach; dx <= reach; dx++) {
                    int d = Math.max(Math.abs(dx), Math.abs(dz)), wx = x + dx, wz = z + dz;
                    if (clip != null && (wx < clip.minX() || wx > clip.maxX() || wz < clip.minZ() || wz > clip.maxZ())) continue;
                    long key = SettlementPlan.columnKey(wx, wz);
                    int y = Math.floorDiv(e.getValue(), 2);
                    if (d == 0) {
                        verge.put(key, new int[]{0, y, y, e.getValue()});
                        continue;
                    }
                    int[] v = verge.get(key);
                    if (v == null || d < v[0]) verge.put(key, new int[]{d, y, y, 0});
                    else if (d == v[0]) {
                        v[1] = Math.min(v[1], y);
                        v[2] = Math.max(v[2], y);
                    }
                }
            }
        }
        BlockState bed = (plan.paved() ? Blocks.STONE_BRICKS.defaultBlockState() : pal.roadCobble());
        for (var e : verge.entrySet()) {
            int wx = SettlementPlan.columnX(e.getKey()), wz = SettlementPlan.columnZ(e.getKey());
            int[] v = e.getValue();
            int natY = findNaturalGroundY(level, wx, wz, v[1]);
            if (v[0] == 0) {
                RandomSource rng = RandomSource.create(plan.seed ^ ((long) wx * 341873128712L) ^ ((long) wz * 132897987541L));
                BlockState surface = streetSurface(plan, pal, rng, true);
                // The station's banks are graded afterwards and would take gravel or bare rock for wild ground.
                if (surface.is(Blocks.GRAVEL) || TreeGround.isNaturalGround(surface)) surface = bed;
                paveAt(level, plan, pal, wx, wz, v[3], natY, surface, clip, flags);
                continue;
            }
            if (plan.tileAt(wx, wz) != SettlementPlan.TILE_NONE || insideAnyLotRect(plan, wx, wz)) continue;
            BlockState top = level.getBlockState(new BlockPos(wx, natY, wz));
            if (!isTerrainGround(top) && !TreeGround.isNaturalGround(top)) continue;
            if (!level.getFluidState(new BlockPos(wx, natY + 1, wz)).isEmpty()) continue;
            int target = Math.max(v[1] - v[0], Math.min(v[2] + v[0], natY));
            if (target != natY) SettlementGrading.shape(level, clip, wx, wz, natY, target, top, flags);
        }
    }

    /**
     * One column of a real bridge (see {@link SettlementPlan.BridgeSpan}). The deck runs straight from bank to bank,
     * easing between the two bank heights with a gentle arch (half steps become slabs). Lanes get a timber trestle
     * bridge: log curbs, fence railings, log posts every 4 blocks, cross beams and log legs down to the riverbed every
     * 5. Main roads get a stone bridge: brick deck with weathered bricks mixed in, wall parapets, chiselled posts with
     * lanterns, and full-width stone piers with stepped corbels every 6. Both ends are buttressed down to the ground.
     */
    private static void placeBridgeColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                          int wx, int wz, @Nullable BoundingBox clip, int flags) {
        SettlementPlan.BridgeSpan b = plan.bridgeAt(wx, wz);
        if (b == null) return;
        // Straight level rows across the main axis (see BridgeSpan.frame): no ragged slab checkerboard on diagonals.
        SettlementPlan.Frame f = b.frame(wx, wz);
        double len = f.len();
        double along = f.along();
        boolean deck = f.deck();
        boolean rail = f.rail();
        if (!deck && !rail) return;
        boolean onSpan = f.onSpan();
        if (rail && !onSpan) {
            placeBridgeLanding(level, plan, pal, wx, wz, b.stone(), clip, flags);
            return;
        }

        int half2 = plan.bridgeLandings.getOrDefault(SettlementPlan.columnKey(wx, wz), b.deckHalf((int) Math.round(along)));
        int yb = Math.floorDiv(half2, 2);
        boolean halfStep = (half2 & 1) == 1;
        int top = halfStep ? yb + 1 : yb; // Block the walking surface sits in (a bottom slab when halfStep).
        int step = (int) Math.floor(along);
        long h = ((long) wx * 734287L) ^ ((long) wz * 912931L) ^ plan.seed;
        Direction.Axis lengthAxis = f.alongX() ? Direction.Axis.X : Direction.Axis.Z;
        Direction.Axis crossAxis = lengthAxis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        boolean stone = b.stone();

        BlockState deckBlock = stone ? stoneDeck(h) : pal.bridgePlanks();
        BlockState deckSlab = stone ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : slabFor(pal.bridgePlanks());
        BlockState beamLog = axis(pal.trimLog(), lengthAxis);
        BlockState crossLog = axis(pal.trimLog(), crossAxis);
        BlockState pier = stone ? Blocks.STONE_BRICKS.defaultBlockState() : axis(pal.trimLog(), Direction.Axis.Y);

        if (deck) {
            set(level, clip, wx, yb, wz, deckBlock, flags);
            if (halfStep) set(level, clip, wx, yb + 1, wz, deckSlab.setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
            clearRoadHeadroom(level, clip, wx, top, wz, 4, flags);
        } else {
            // Curb under the railing, flush with the walking surface.
            set(level, clip, wx, top, wz, stone ? Blocks.STONE_BRICKS.defaultBlockState() : beamLog, flags);
            if (halfStep && !stone) set(level, clip, wx, yb, wz, deckBlock, flags);
            boolean post = Math.floorMod(step, stone ? 5 : 4) == 0 || along < 0.6 || along > len - 0.6;
            // Lanterns on the end posts (and the middle of a long bridge), not on every post.
            boolean lamp = post && (Math.abs(along) < 0.5 || Math.abs(along - len) < 0.5
                    || (len >= 14 && Math.abs(along - Math.round(len / 2.0)) < 0.5));
            clearRoadHeadroom(level, clip, wx, top, wz, 4, flags);
            if (post) {
                BlockState postBlock = stone ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : axis(pal.trimLog(), Direction.Axis.Y);
                set(level, clip, wx, top + 1, wz, postBlock, flags);
                if (lamp) set(level, clip, wx, top + 2, wz, Blocks.LANTERN.defaultBlockState(), flags);
                else if (stone) set(level, clip, wx, top + 2, wz, Blocks.STONE_BRICK_SLAB.defaultBlockState(), flags);
            } else {
                set(level, clip, wx, top + 1, wz, stone ? Blocks.STONE_BRICK_WALL.defaultBlockState() : pal.bridgeFence(), flags);
            }
        }

        // Ends: buttress the deck down to the ground so neither end floats over a dip in the bank.
        boolean nearEnd = along < 2.5 || along > len - 2.5;
        // Supports under the span.
        boolean pierRow = onSpan && !nearEnd && Math.floorMod(step, stone ? 6 : 5) == (stone ? 3 : 2);
        boolean corbelRow = stone && onSpan && !nearEnd && (Math.floorMod(step, 6) == 2 || Math.floorMod(step, 6) == 4);
        int under = yb - 1;
        if (nearEnd) {
            fillDown(level, clip, wx, under, wz, stone ? Blocks.STONE_BRICKS.defaultBlockState() : pal.foundationMain(), 12, flags);
        } else if (pierRow) {
            if (stone) {
                fillDown(level, clip, wx, under, wz, (h & 7) == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : pier, 24, flags);
            } else {
                set(level, clip, wx, under, wz, crossLog, flags);
                if (rail || f.lat() < 0.5) fillDown(level, clip, wx, under - 1, wz, pier, 24, flags);
            }
        } else if (corbelRow) {
            set(level, clip, wx, under, wz, Blocks.STONE_BRICKS.defaultBlockState(), flags);
        } else if (rail && !stone) {
            // Timber stringer under the curb.
            set(level, clip, wx, under, wz, beamLog, flags);
        }
    }

    private static BlockState stoneDeck(long h) {
        int r = (int) ((h >>> 7) & 15);
        if (r == 0) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (r <= 2) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        return Blocks.STONE_BRICKS.defaultBlockState();
    }

    private static BlockState axis(BlockState log, Direction.Axis a) {
        return log.hasProperty(net.minecraft.world.level.block.RotatedPillarBlock.AXIS)
                ? log.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, a) : log;
    }

    /** The slab of the same wood as {@code planks} (spruce if unknown). */
    static BlockState slabFor(BlockState planks) {
        if (planks.is(Blocks.OAK_PLANKS)) return Blocks.OAK_SLAB.defaultBlockState();
        if (planks.is(Blocks.DARK_OAK_PLANKS)) return Blocks.DARK_OAK_SLAB.defaultBlockState();
        if (planks.is(Blocks.ACACIA_PLANKS)) return Blocks.ACACIA_SLAB.defaultBlockState();
        if (planks.is(Blocks.BIRCH_PLANKS)) return Blocks.BIRCH_SLAB.defaultBlockState();
        if (planks.is(Blocks.JUNGLE_PLANKS)) return Blocks.JUNGLE_SLAB.defaultBlockState();
        if (planks.is(Blocks.MANGROVE_PLANKS)) return Blocks.MANGROVE_SLAB.defaultBlockState();
        if (planks.is(Blocks.CHERRY_PLANKS)) return Blocks.CHERRY_SLAB.defaultBlockState();
        return Blocks.SPRUCE_SLAB.defaultBlockState();
    }

    /** Fills from {@code y} downward through air and water until solid ground (at most {@code max} blocks). */
    private static void fillDown(LevelAccessor level, @Nullable BoundingBox clip, int wx, int y, int wz,
                                 BlockState fill, int max, int flags) {
        for (int dy = 0; dy < max; dy++) {
            BlockPos p = new BlockPos(wx, y - dy, wz);
            if (clip != null && !clip.isInside(p)) continue;
            BlockState cur = level.getBlockState(p);
            if (cur.isSolid() && cur.getFluidState().isEmpty() && !cur.is(net.minecraft.tags.BlockTags.LEAVES)) break;
            set(level, clip, wx, y - dy, wz, fill, flags);
        }
    }

    /** A garden path: trodden dirt with worn patches, following the ground. */
    private static void placeFootpathColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                            int wx, int wz, @Nullable BoundingBox clip, RandomSource rng, int flags) {
        if (placeBridgeLanding(level, plan, pal, wx, wz, false, clip, flags)) return;
        Integer tHalf = (plan.modern && plan.tier >= 3) ? plan.terraceHeights.get(SettlementPlan.columnKey(wx, wz)) : null;
        if (tHalf != null) {
            int y = Math.floorDiv(tHalf, 2);
            int natY = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
            set(level, clip, wx, y, wz, ModCity.PAVING_SLABS.get().defaultBlockState(), flags);
            fillUnder(level, clip, wx, y, wz, Blocks.COBBLESTONE.defaultBlockState(), flags);
            clearRoadHeadroom(level, clip, wx, y, wz, Math.max(4, natY - y + 3), flags);
            if ((tHalf & 1) == 1) {
                set(level, clip, wx, y + 1, wz, ModCity.PAVING_SLAB.get().defaultBlockState()
                        .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
            }
            return;
        }
        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        BlockPos p = new BlockPos(wx, y, wz);
        if (!level.getFluidState(p).isEmpty() || !level.getFluidState(p.above()).isEmpty()) return;
        int roll = rng.nextInt(10);
        BlockState surface = roll < 7 ? pal.roadMain() : roll < 9 ? pal.roadWear() : pal.roadCobble();
        set(level, clip, wx, y, wz, surface, flags);
        fillUnder(level, clip, wx, y, wz, Blocks.DIRT.defaultBlockState(), flags);
        clearRoadHeadroom(level, clip, wx, y, wz, 3, flags);
        if (plan.modern && plan.tier >= 3) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int nx = wx + dir.getStepX(), nz = wz + dir.getStepZ();
                byte nt = plan.tileAt(nx, nz);
                if (nt == SettlementPlan.TILE_NONE && !insideAnyLotRect(plan, nx, nz)) continue;
                Integer nHalf = plan.terraceHeights.get(SettlementPlan.columnKey(nx, nz));
                int ny = nHalf != null ? Math.floorDiv(nHalf, 2) : findNaturalGroundY(level, nx, nz, plan.heightAt(nx, nz));
                if (ny == y + 1) {
                    set(level, clip, wx, y + 1, wz, ModCity.PAVING_SLAB.get().defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
                    break;
                }
            }
        }
    }

    // ------------------------------------------------------------------ trees the townsfolk planted

    /** Species index for a town: 0 cherry, 1 blossom (azalea), 2 silver birch, 3 linden (dark oak + oak leaves). */
    private static int plantedSpecies(SettlementPlan plan, BiomeCivPalette pal) {
        int sp = plan.plantedSpecies;
        // Never the biome's own tree: skip a species whose leaves match the palette's wild-tree leaves.
        for (int i = 0; i < 4; i++) {
            BlockState leaves = speciesLeaves((sp + i) % 4, 0);
            if (!leaves.is(pal.treeLeaves().getBlock())) return (sp + i) % 4;
        }
        return sp;
    }

    private static BlockState speciesLog(int sp) {
        return switch (sp) {
            case 0 -> Blocks.CHERRY_LOG.defaultBlockState();
            case 2 -> Blocks.BIRCH_LOG.defaultBlockState();
            case 3 -> Blocks.DARK_OAK_LOG.defaultBlockState();
            default -> Blocks.OAK_LOG.defaultBlockState();
        };
    }

    private static BlockState speciesLeaves(int sp, long h) {
        BlockState l = switch (sp) {
            case 0 -> Blocks.CHERRY_LEAVES.defaultBlockState();
            case 1 -> (h & 3) == 0 ? Blocks.AZALEA_LEAVES.defaultBlockState() : Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState();
            case 2 -> Blocks.BIRCH_LEAVES.defaultBlockState();
            default -> Blocks.OAK_LEAVES.defaultBlockState();
        };
        return l.hasProperty(LeavesBlock.PERSISTENT) ? l.setValue(LeavesBlock.PERSISTENT, true) : l;
    }

    /** Ground height a planted tree stands on, from the plan alone so every chunk agrees on it. */
    private static int plantedBaseY(SettlementPlan plan, SettlementPlan.PlantedTree t) {
        int planH = plan.heightAt(t.x(), t.z());
        if (t.kind() != SettlementPlan.TreeKind.SQUARE) return planH;
        int sy = plan.squareCenter.getY();
        double d = Math.hypot(t.x() - plan.squareCenter.getX(), t.z() - plan.squareCenter.getZ());
        return d <= 8.0 ? sy : (int) Math.round(sy + (planH - sy) * Math.min(1.0, (d - 8.0) / 8.0));
    }

    private static void placePlantedTrees(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                          @Nullable BoundingBox clip, int flags) {
        if (plan.plantedTrees.isEmpty()) return;
        int sp = plantedSpecies(plan, pal);
        for (SettlementPlan.PlantedTree t : plan.plantedTrees) {
            if (clip != null && (t.x() + 4 < clip.minX() || t.x() - 4 > clip.maxX()
                    || t.z() + 4 < clip.minZ() || t.z() - 4 > clip.maxZ())) continue;
            placePlantedTree(level, plan, pal, t, sp, clip, flags);
        }
    }

    private static void placePlantedTree(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                         SettlementPlan.PlantedTree t, int sp, @Nullable BoundingBox clip, int flags) {
        int x = t.x(), z = t.z();
        int y = plantedBaseY(plan, t);
        RandomSource rng = RandomSource.create(plan.seed ^ ((long) x * 49157L) ^ ((long) z * 1572869L));
        int trunk = switch (t.kind()) {
            case YARD -> 4 + rng.nextInt(2);
            default -> 5;
        };
        if (sp == 2) trunk += 1; // Birches grow tall and narrow.

        // Ground: a planter in the square, a mossy root patch on the street verge, plain grass in a yard.
        setGround(level, clip, x, y, z, Blocks.ROOTED_DIRT.defaultBlockState(), flags);
        fillDown(level, clip, x, y - 1, z, Blocks.DIRT.defaultBlockState(), 6, flags);
        if (t.kind() == SettlementPlan.TreeKind.SQUARE) {
            BlockState rim = pal.slabStepBlock().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (dx == 0 && dz == 0) continue;
                    setGround(level, clip, x + dx, y, z + dz, Blocks.GRASS_BLOCK.defaultBlockState(), flags);
                    set(level, clip, x + dx, y + 1, z + dz, rim, flags);
                }
            }
        } else if (t.kind() == SettlementPlan.TreeKind.STREET) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if ((dx != 0 || dz != 0) && rng.nextInt(3) == 0) {
                        setGround(level, clip, x + dx, y, z + dz, Blocks.MOSS_BLOCK.defaultBlockState(), flags);
                    }
                }
            }
        }
        for (int dy = 1; dy <= trunk; dy++) set(level, clip, x, y + dy, z, speciesLog(sp), flags);

        // Crown.
        int c = y + trunk; // Top trunk block.
        if (sp == 2) {
            // Silver birch: a narrow column crown.
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        if (dx == 0 && dz == 0 && dy <= 0) continue;
                        boolean corner = dx != 0 && dz != 0;
                        if (corner && (dy == 2 || dy == -2 || rng.nextInt(3) == 0)) continue;
                        leaf(level, clip, x + dx, c + dy, z + dz, sp, flags);
                    }
                }
            }
            leaf(level, clip, x, c + 3, z, sp, flags);
            return;
        }
        int wide = sp == 0 ? 3 : 2; // Cherries spread wider.
        for (int dy = -1; dy <= 2; dy++) {
            int r = dy <= 0 ? wide : (dy == 1 ? 2 : 1);
            if (sp == 0 && dy == -1) r = 2;
            for (int dz = -r; dz <= r; dz++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (dx == 0 && dz == 0 && dy <= 0) continue;
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > r + 0.35) continue;
                    if (d > r - 0.5 && rng.nextInt(4) == 0) continue; // Ragged, hand-pruned edge.
                    if (dy == 2 && d > 0.5 && rng.nextInt(2) == 0) continue;
                    leaf(level, clip, x + dx, c + dy, z + dz, sp, flags);
                }
            }
        }
        if (sp == 0) {
            // Cherry blossom drapes: a few hanging leaves under the wide rim.
            for (int k = 0; k < 6; k++) {
                double a = rng.nextDouble() * Math.PI * 2.0;
                int dx = (int) Math.round(Math.cos(a) * 3), dz = (int) Math.round(Math.sin(a) * 3);
                leaf(level, clip, x + dx, c - 1, z + dz, sp, flags);
            }
        }
    }

    private static void leaf(LevelAccessor level, @Nullable BoundingBox clip, int x, int y, int z, int sp, int flags) {
        if (clip != null && !clip.isInside(x, y, z)) return;
        BlockPos p = new BlockPos(x, y, z);
        BlockState cur = level.getBlockState(p);
        if (!cur.isAir() && !(cur.canBeReplaced() && cur.getFluidState().isEmpty())) return;
        long h = ((long) x * 31L) ^ ((long) y * 17L) ^ ((long) z * 7L);
        level.setBlock(p, speciesLeaves(sp, h), flags);
    }

    /** Replaces a ground block only where it is natural soil or plain paving (never a wall or a road edge prop). */
    private static void setGround(LevelAccessor level, @Nullable BoundingBox clip, int x, int y, int z, BlockState st, int flags) {
        if (clip != null && !clip.isInside(x, y, z)) return;
        BlockState cur = level.getBlockState(new BlockPos(x, y, z));
        if (cur.isAir() || isTerrainGround(cur) || cur.is(Blocks.ANDESITE) || cur.is(Blocks.MOSSY_COBBLESTONE)
                || cur.is(Blocks.MOSSY_STONE_BRICKS) || cur.is(Blocks.DIRT_PATH)) {
            level.setBlock(new BlockPos(x, y, z), st, flags);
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
        if (placeBridgeLanding(level, plan, pal, wx, wz, true, clip, flags)) return;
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

    /**
     * The Awakening Crystal's setting in the square (owner 2026-12-14: "on a pedestal or on a fountain etc, just to
     * change things up"). The crystal itself is grown later by SettlementBuilder at {@link SettlementPlan#crystalBase}.
     * Only writes blocks around the square centre, whose paving sits at squareCenter.y.
     */
    private static void buildCrystalSetting(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                            @Nullable BoundingBox clip, int flags) {
        SettlementPlan.CrystalSetting setting = plan.crystalSetting();
        if (setting == SettlementPlan.CrystalSetting.MARKET_RING) return;
        int cx = plan.squareCenter.getX(), cy = plan.squareCenter.getY(), cz = plan.squareCenter.getZ();
        int r = SettlementPlan.crystalSettingRadius(plan.tier);
        RandomSource rng = RandomSource.create(plan.seed ^ 0xC2157A1L);
        for (int dz = -r; dz <= r; dz++) {
            for (int dx = -r; dx <= r; dx++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > r + 0.4) continue;
                int x = cx + dx, z = cz + dz;
                boolean rim = d > r - 0.6;
                switch (setting) {
                    case PEDESTAL -> {
                        // Round stepped plinth; each step one block in from the one below, stairs on the straight runs.
                        int h = SettlementPlan.pedestalHeight(plan.tier);
                        for (int k = 0; k < h; k++) {
                            double stepR = r - k * 1.2;
                            if (d > stepR + 0.4) break;
                            boolean edge = d > stepR - 0.6;
                            BlockState st = k == h - 1 && !edge ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                                    : (k % 2 == 0 ? pal.foundationAlt() : pal.foundationMain());
                            if (edge && Math.abs(Math.abs(dx) - Math.abs(dz)) >= 2) {
                                Direction in = Math.abs(dx) > Math.abs(dz)
                                        ? (dx > 0 ? Direction.WEST : Direction.EAST)
                                        : (dz > 0 ? Direction.NORTH : Direction.SOUTH);
                                st = pal.stairStepBlock().defaultBlockState()
                                        .setValue(StairBlock.FACING, in).setValue(StairBlock.HALF, Half.BOTTOM);
                            }
                            set(level, clip, x, cy + 1 + k, z, st, flags);
                        }
                        // Lanterns stand on the bottom step at the four diagonals.
                        if (Math.abs(dx) == Math.abs(dz) && rim && dx != 0) {
                            set(level, clip, x, cy + 2, z, Blocks.LANTERN.defaultBlockState(), flags);
                        }
                    }
                    case FOUNTAIN -> {
                        // Sunken basin with a low rim; the crystal rises from a stone island in the middle.
                        if (rim) {
                            set(level, clip, x, cy, z, pal.foundationAlt(), flags);
                            set(level, clip, x, cy + 1, z, pal.foundationAlt(), flags);
                        } else if (d <= 1.6) {
                            set(level, clip, x, cy, z, pal.foundationAlt(), flags);
                        } else {
                            set(level, clip, x, cy - 1, z, pal.foundationAlt(), flags);
                            set(level, clip, x, cy, z, Blocks.WATER.defaultBlockState(), flags);
                            if (d > 2.5 && rng.nextInt(9) == 0) {
                                set(level, clip, x, cy + 1, z, Blocks.LILY_PAD.defaultBlockState(), flags);
                            }
                        }
                    }
                    case GARDEN -> {
                        // Raised flower bed in a stone curb with four gaps; the crystal grows out of the grass.
                        boolean gap = Math.abs(dx) <= 0 || Math.abs(dz) <= 0;
                        if (rim) {
                            set(level, clip, x, cy, z, pal.foundationAlt(), flags);
                            if (!gap) set(level, clip, x, cy + 1, z, pal.stairStepBlock().defaultBlockState()
                                    .setValue(StairBlock.FACING, Math.abs(dx) > Math.abs(dz)
                                            ? (dx > 0 ? Direction.WEST : Direction.EAST)
                                            : (dz > 0 ? Direction.NORTH : Direction.SOUTH))
                                    .setValue(StairBlock.HALF, Half.TOP), flags);
                        } else {
                            set(level, clip, x, cy, z, Blocks.GRASS_BLOCK.defaultBlockState(), flags);
                            if (gap) {
                                set(level, clip, x, cy, z, Blocks.MOSSY_COBBLESTONE.defaultBlockState(), flags);
                            } else if (d > 2.2) {
                                int roll = rng.nextInt(6);
                                BlockState plant = roll < 2 ? pal.flowerA() : roll < 4 ? pal.flowerB()
                                        : roll == 4 ? Blocks.FLOWERING_AZALEA.defaultBlockState()
                                        : Blocks.SHORT_GRASS.defaultBlockState();
                                set(level, clip, x, cy + 1, z, plant, flags);
                            }
                        }
                    }
                    default -> { }
                }
            }
        }
    }

    /** One stone of a kingdom city's street. */
    private static BlockState setts(RandomSource rng) {
        int roll = rng.nextInt(10);
        return (roll < 5 ? Blocks.STONE_BRICKS : roll < 8 ? Blocks.ANDESITE : roll < 9 ? Blocks.CRACKED_STONE_BRICKS
                : Blocks.COBBLESTONE).defaultBlockState();
    }

    private static void buildStreetLamp(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal, BlockPos pos,
                                        @Nullable BoundingBox clip, int flags) {
        int tier = plan.tier;
        int ox = pos.getX(), oy = findNaturalGroundY(level, pos.getX(), pos.getZ(), pos.getY()), oz = pos.getZ();
        fillDown(level, clip, ox, oy, oz, pal.foundationMain(), 4, flags);
        if (plan.modern) {
            // Tier 3-4 electric street light (§16j): painted steel pole, arm and lit shade out over the street.
            Direction toStreet = null;
            for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
                byte t = plan.tileAt(ox + d.getStepX(), oz + d.getStepZ());
                if (t == SettlementPlan.TILE_MAIN_ROAD || t == SettlementPlan.TILE_LANE || t == SettlementPlan.TILE_SQUARE) {
                    toStreet = d;
                    if (t == SettlementPlan.TILE_MAIN_ROAD) break;
                }
            }
            if (toStreet != null && plan.tileAt(ox + toStreet.getStepX(), oz + toStreet.getStepZ()) == SettlementPlan.TILE_SQUARE) {
                buildPromenadeLamp(level, ox, oy + 1, oz, clip, flags); // the square keeps the old cast-iron lamps
                return;
            }
            int poleTop = oy + 6;
            for (int y = oy + 1; y <= poleTop; y++) {
                set(level, clip, ox, y, oz, ModCity.LAMP_POLE.get().defaultBlockState(), flags);
            }
            if (toStreet == null) toStreet = Direction.NORTH;
            {
                int hx = ox + toStreet.getStepX(), hz = oz + toStreet.getStepZ();
                if (level.getBlockState(new BlockPos(hx, poleTop, hz)).isAir()) {
                    set(level, clip, hx, poleTop, hz, ModCity.STREET_LIGHT.get().defaultBlockState()
                            .setValue(StreetLightBlock.FACING, toStreet), flags);
                }
            }
            return;
        }
        if (tier >= 2) {
            // Tier 2 and kingdom city iron lamp post (§16j): a stone foot, a dark iron column and a lantern on a cap.
            set(level, clip, ox, oy + 1, oz, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState(), flags);
            set(level, clip, ox, oy + 2, oz, Blocks.IRON_BARS.defaultBlockState(), flags);
            set(level, clip, ox, oy + 3, oz, Blocks.IRON_BARS.defaultBlockState(), flags);
            set(level, clip, ox, oy + 4, oz, Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState(), flags);
            set(level, clip, ox, oy + 5, oz, Blocks.LANTERN.defaultBlockState(), flags);
            return;
        }
        set(level, clip, ox, oy + 1, oz, pal.chimneyWall(), flags);
        set(level, clip, ox, oy + 2, oz, pal.fenceBlock().defaultBlockState(), flags);
        set(level, clip, ox, oy + 3, oz, pal.fenceBlock().defaultBlockState(), flags);
        set(level, clip, ox, oy + 4, oz, Blocks.LANTERN.defaultBlockState(), flags);
    }

    // ------------------------------------------------------------------ Tier 3-4 City Looks (§15b)

    /**
     * Axis of the dashed centre line if this main-road tile is the middle of an odd-width carriageway (kerbs
     * excluded), every other block along the road; null elsewhere and at junctions.
     */
    private static @Nullable Direction.Axis centreLineAxis(SettlementPlan plan, int wx, int wz) {
        int w = runLength(plan, wx, wz, -1, 0), e = runLength(plan, wx, wz, 1, 0);
        int n = runLength(plan, wx, wz, 0, -1), so = runLength(plan, wx, wz, 0, 1);
        boolean acrossX = w + e + 1 <= 11 && n + so >= 8;   // road runs north-south, narrow across x
        boolean acrossZ = n + so + 1 <= 11 && w + e >= 8;   // road runs east-west
        if (acrossX == acrossZ) return null;
        if (acrossX) return (w == e && w >= 2 && (wz & 1) == 0) ? Direction.Axis.Z : null;
        return (n == so && n >= 2 && (wx & 1) == 0) ? Direction.Axis.X : null;
    }

    /** Main-road tiles beyond this one in a direction, kerb tiles not counted, up to 12. */
    private static int runLength(SettlementPlan plan, int wx, int wz, int dx, int dz) {
        int k = 0;
        for (int i = 1; i <= 12; i++) {
            int x = wx + dx * i, z = wz + dz * i;
            if (plan.tileAt(x, z) != SettlementPlan.TILE_MAIN_ROAD || isMainRoadKerbEdge(plan, x, z)) break;
            k++;
        }
        return k;
    }

    private static boolean isMainRoadKerbEdge(SettlementPlan plan, int wx, int wz) {
        int[] dx = {1, -1, 0, 0};
        int[] dz = {0, 0, 1, -1};
        boolean touchesEdge = false;
        for (int i = 0; i < 4; i++) {
            byte nt = plan.tileAt(wx + dx[i], wz + dz[i]);
            if (nt == SettlementPlan.TILE_NONE || nt == SettlementPlan.TILE_TERRACE_WALL
                    || nt == SettlementPlan.TILE_HEDGE || nt == SettlementPlan.TILE_STONE_WALL) {
                touchesEdge = true;
            }
        }
        return touchesEdge;
    }

    private static boolean isAdjacentToMainRoadKerb(SettlementPlan plan, int wx, int wz) {
        int[] dx = {1, -1, 0, 0};
        int[] dz = {0, 0, 1, -1};
        for (int i = 0; i < 4; i++) {
            int nx = wx + dx[i], nz = wz + dz[i];
            if (plan.tileAt(nx, nz) == SettlementPlan.TILE_MAIN_ROAD && isMainRoadKerbEdge(plan, nx, nz)) {
                return true;
            }
        }
        return false;
    }

    /** True if a kerb slab here would block a crossing, footpath, bridge, square, or nearby door. */
    private static boolean nearCrossingOrDoor(SettlementPlan plan, int wx, int wz) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                byte nt = plan.tileAt(wx + dx, wz + dz);
                if (nt == SettlementPlan.TILE_FOOTPATH || nt == SettlementPlan.TILE_LANE
                        || nt == SettlementPlan.TILE_STAIR_LANE || nt == SettlementPlan.TILE_BRIDGE
                        || nt == SettlementPlan.TILE_SQUARE || nt == SettlementPlan.TILE_CRAFT_SQUARE
                        || nt == SettlementPlan.TILE_QUAY_PROMENADE || nt == SettlementPlan.TILE_APPROACH_ROAD) {
                    return true;
                }
            }
        }
        for (SettlementPlan.BuildingLot lot : plan.lots) {
            if (!lot.type().isTransportLot() // A long lot's door can be far from its middle.
                    && (Math.abs(lot.centerX() - wx) > 20 || Math.abs(lot.centerZ() - wz) > 20)) continue;
            int[] dl = lot.type().doorOutsideLocal(lot.width(), lot.depth());
            BlockPos door = lot.toWorld(dl[0], 0, dl[1]);
            if (Math.abs(door.getX() - wx) <= 2 && Math.abs(door.getZ() - wz) <= 2) return true;
        }
        return false;
    }

    /** Hillside terrace retaining wall stepping up sloped Tier 3-4 city districts. TODO(claude-art) */
    private static void placeTerraceWallColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                               int wx, int wz, @Nullable BoundingBox clip, RandomSource rng, int flags) {
        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        if (!level.getFluidState(new BlockPos(wx, y, wz)).isEmpty()) return;
        // The wall retains the terrace of the lot it rings (planner puts it 2 blocks outside that lot):
        // its cap sits flush with that lot's floor, and the 1-block strip between wall and building is
        // filled to the same level, so the building stands on a real terrace instead of beside a trench.
        SettlementPlan.BuildingLot owner = terraceOwner(plan, wx, wz);
        if (owner == null) return;
        int[] ownerRect = lotRectOf(owner);
        int wallTop = owner.floorY();
        if (wallTop - y < 1) return; // no drop here after all
        fillDown(level, clip, wx, y, wz, pal.foundationMain(), 5, flags);
        for (int wy = y + 1; wy <= wallTop; wy++) {
            BlockState st = (wy == wallTop) ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                    : (rng.nextInt(4) == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
            set(level, clip, wx, wy, wz, st, flags);
        }
        set(level, clip, wx, wallTop + 1, wz, Blocks.STONE_BRICK_SLAB.defaultBlockState()
                .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
        clearRoadHeadroom(level, clip, wx, wallTop + 1, wz, 2, flags);

        // Fill the strip between this wall column and the building up to the terrace level.
        int ix = wx == ownerRect[0] - 2 ? 1 : (wx == ownerRect[2] + 2 ? -1 : 0);
        int iz = wz == ownerRect[1] - 2 ? 1 : (wz == ownerRect[3] + 2 ? -1 : 0);
        int gx = wx + ix, gz = wz + iz;
        if ((ix != 0 || iz != 0) && plan.tileAt(gx, gz) == SettlementPlan.TILE_NONE && !insideAnyLotRect(plan, gx, gz)) {
            int gy = findNaturalGroundY(level, gx, gz, plan.heightAt(gx, gz));
            if (gy < wallTop && level.getFluidState(new BlockPos(gx, gy, gz)).isEmpty()) {
                BlockState natural = level.getBlockState(new BlockPos(gx, gy, gz));
                boolean grassy = natural.is(Blocks.GRASS_BLOCK) || natural.is(Blocks.PODZOL) || natural.is(Blocks.MYCELIUM);
                BlockState fill = grassy || natural.is(net.minecraft.tags.BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : natural;
                for (int fy = gy; fy < wallTop; fy++) set(level, clip, gx, fy, gz, fill, flags);
                set(level, clip, gx, wallTop, gz, grassy ? Blocks.GRASS_BLOCK.defaultBlockState() : natural, flags);
            }
        }
    }

    private static int[] lotRectOf(SettlementPlan.BuildingLot lot) {
        BlockPos a = lot.toWorld(0, 0, 0);
        BlockPos b = lot.toWorld(lot.width() - 1, 0, lot.depth() - 1);
        return new int[]{Math.min(a.getX(), b.getX()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), Math.max(a.getZ(), b.getZ())};
    }

    private static boolean insideAnyLotRect(SettlementPlan plan, int x, int z) {
        for (SettlementPlan.BuildingLot lot : plan.lots) {
            int[] r = lotRectOf(lot);
            if (x >= r[0] && x <= r[2] && z >= r[1] && z <= r[3]) return true;
        }
        return false;
    }

    /** True when (x, z) is within {@code radius} (Chebyshev) of any building's front-door step. */
    private static boolean nearAnyDoor(SettlementPlan plan, int x, int z, int radius) {
        for (SettlementPlan.BuildingLot lot : plan.lots) {
            if (!lot.type().isTransportLot() // A long lot's door can be far from its middle.
                    && (Math.abs(lot.centerX() - x) > 24 || Math.abs(lot.centerZ() - z) > 24)) continue;
            int[] dl = lot.type().doorOutsideLocal(lot.width(), lot.depth());
            BlockPos door = lot.toWorld(dl[0], 0, dl[1]);
            if (Math.abs(door.getX() - x) <= radius && Math.abs(door.getZ() - z) <= radius) return true;
        }
        return false;
    }

    /** Stepped stone stair lane connecting lower and upper hillside terraces in Tier 3-4 cities. TODO(claude-art) */
    private static void placeStairLaneColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                             int wx, int wz, @Nullable BoundingBox clip, RandomSource rng, int flags) {
        if (placeBridgeLanding(level, plan, pal, wx, wz, false, clip, flags)) return;
        Integer tHalf = (plan.modern && plan.tier >= 3) ? plan.terraceHeights.get(SettlementPlan.columnKey(wx, wz)) : null;
        if (tHalf != null) {
            int y = Math.floorDiv(tHalf, 2);
            int natY = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
            set(level, clip, wx, y, wz, ModCity.PAVING_SLABS.get().defaultBlockState(), flags);
            fillUnder(level, clip, wx, y, wz, Blocks.COBBLESTONE.defaultBlockState(), flags);
            clearRoadHeadroom(level, clip, wx, y, wz, Math.max(5, natY - y + 4), flags);
            if ((tHalf & 1) == 1) {
                Direction uphill = null;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    Integer higher = plan.terraceHeights.get(SettlementPlan.columnKey(wx + d.getStepX(), wz + d.getStepZ()));
                    Integer lower = plan.terraceHeights.get(SettlementPlan.columnKey(wx - d.getStepX(), wz - d.getStepZ()));
                    if (higher != null && lower != null && higher > tHalf && lower < tHalf) {
                        uphill = d;
                        break;
                    }
                }
                if (uphill != null) {
                    set(level, clip, wx, y + 1, wz, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                            .setValue(StairBlock.FACING, uphill).setValue(StairBlock.HALF, Half.BOTTOM), flags);
                } else {
                    set(level, clip, wx, y + 1, wz, ModCity.PAVING_SLAB.get().defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
                }
            }
            return;
        }
        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        if (!level.getFluidState(new BlockPos(wx, y, wz)).isEmpty()) return;
        set(level, clip, wx, y, wz, Blocks.STONE_BRICKS.defaultBlockState(), flags);
        fillUnder(level, clip, wx, y, wz, Blocks.COBBLESTONE.defaultBlockState(), flags);
        clearRoadHeadroom(level, clip, wx, y, wz, 5, flags);

        // Find uphill direction along the lane so stairs climb cleanly toward upper terraces
        Direction uphill = null;
        int bestDelta = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int nx = wx + d.getStepX(), nz = wz + d.getStepZ();
            byte nt = plan.tileAt(nx, nz);
            if (nt == SettlementPlan.TILE_STAIR_LANE || nt == SettlementPlan.TILE_LANE
                    || nt == SettlementPlan.TILE_MAIN_ROAD || nt == SettlementPlan.TILE_SQUARE) {
                int delta = plan.heightAt(nx, nz) - y;
                if (delta > bestDelta) {
                    bestDelta = delta;
                    uphill = d;
                }
            }
        }
        if (uphill != null && bestDelta >= 1) {
            set(level, clip, wx, y + 1, wz, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, uphill).setValue(StairBlock.HALF, Half.BOTTOM), flags);
        }
    }

    /** The lot whose terrace this wall column holds up, or null. */
    private static @Nullable SettlementPlan.BuildingLot terraceOwner(SettlementPlan plan, int wx, int wz) {
        SettlementPlan.BuildingLot owner = null;
        for (SettlementPlan.BuildingLot lot : plan.lots) {
            int[] r = lotRectOf(lot);
            boolean onRim = wx >= r[0] - 2 && wx <= r[2] + 2 && wz >= r[1] - 2 && wz <= r[3] + 2
                    && (wx == r[0] - 2 || wx == r[2] + 2 || wz == r[1] - 2 || wz == r[3] + 2);
            if (onRim && (owner == null || lot.floorY() > owner.floorY())) owner = lot;
        }
        return owner;
    }

    // ------------------------------------------------------------------ waterfront streets (§34)

    /** A railing standing at height {@code y}. */
    private record Rail(int y, Block block) {}

    /**
     * The railing this column carries, or null: cream iron along the harbour wall and on street edges with water or a
     * three-block drop beside them, pierced stone on terrace walls two or more blocks high. Asked for a column and its
     * neighbours, so the pieces join across chunk borders without shape updates.
     */
    private static @Nullable Rail railAt(LevelAccessor level, SettlementPlan plan, int wx, int wz) {
        byte tile = plan.tileAt(wx, wz);
        if (tile == SettlementPlan.TILE_TERRACE_WALL) {
            SettlementPlan.BuildingLot owner = terraceOwner(plan, wx, wz);
            if (owner == null || owner.floorY() - plan.heightAt(wx, wz) < 2 || nearCrossingOrDoor(plan, wx, wz)) return null;
            return new Rail(owner.floorY() + 1, ModStreetscape.STONE_BALUSTRADE.get());
        }
        if (tile == SettlementPlan.TILE_QUAY_PROMENADE) {
            if (isOpenWater(level, wx, wz) || !onQuayEdge(level, plan, wx, wz) || insideAnyLotRect(plan, wx, wz) || nearAnyDoor(plan, wx, wz, 2)) return null;
            return new Rail(quayTop(level, plan, wx, wz) + 1, ModStreetscape.PROMENADE_RAILING.get());
        }
        if ((tile == SettlementPlan.TILE_MAIN_ROAD || tile == SettlementPlan.TILE_LANE) && !isOpenWater(level, wx, wz)
                && !plan.bridgeLandings.containsKey(SettlementPlan.columnKey(wx, wz))) {
            for (int i = 0; i < 9; i++) { // where a street runs out at the shore
                int nx = wx + i % 3 - 1, nz = wz + i / 3 - 1;
                if (plan.tileAt(nx, nz) != SettlementPlan.TILE_BRIDGE && !insideAnyLotRect(plan, nx, nz) && isBroadWater(level, nx, nz)) {
                    return new Rail(findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz)) + 1, ModStreetscape.PROMENADE_RAILING.get());
                }
            }
        }
        if (tile != SettlementPlan.TILE_MAIN_ROAD || !isMainRoadKerbEdge(plan, wx, wz) || nearCrossingOrDoor(plan, wx, wz)
                || plan.bridgeLandings.containsKey(SettlementPlan.columnKey(wx, wz))) return null;
        int y = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int nx = wx + d.getStepX(), nz = wz + d.getStepZ();
            if (plan.tileAt(nx, nz) != SettlementPlan.TILE_NONE || insideAnyLotRect(plan, nx, nz)) continue;
            if (plan.heightAt(nx, nz) <= y - 3 || isOpenWater(level, nx, nz)) return new Rail(y + 1, ModStreetscape.PROMENADE_RAILING.get());
        }
        return null;
    }

    private static void placeRailing(LevelAccessor level, SettlementPlan plan, int wx, int wz, @Nullable BoundingBox clip, int flags) {
        Rail rail = railAt(level, plan, wx, wz);
        if (rail == null) return;
        BlockState st = rail.block().defaultBlockState();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (rail.equals(railAt(level, plan, wx + d.getStepX(), wz + d.getStepZ()))) {
                st = st.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), true);
            }
        }
        BlockState below = level.getBlockState(new BlockPos(wx, rail.y() - 1, wz));
        if (clip != null && !clip.isInside(wx, rail.y(), wz) || !below.isSolid()) return;
        set(level, clip, wx, rail.y(), wz, st, flags);
    }

    /** Water at the sea surface in this column, in the world itself (the plan's own water map is a coarse grid). */
    private static boolean isOpenWater(LevelAccessor level, int wx, int wz) {
        BlockPos p = new BlockPos(wx, 62, wz);
        // A harbour wall's ribs hold water too, but they are the wall.
        return level.getFluidState(p).getType().isSame(net.minecraft.world.level.material.Fluids.WATER)
                && !level.getBlockState(p).is(ModStreetscape.QUAY_RIB.get());
    }

    /** Open water that goes on for a few blocks at least two ways: a shore, not a puddle a street may simply cross. */
    private static boolean isBroadWater(LevelAccessor level, int wx, int wz) {
        if (!isOpenWater(level, wx, wz)) return false;
        int wide = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) if (isOpenWater(level, wx + d.getStepX() * 6, wz + d.getStepZ() * 6)) wide++;
        return wide >= 2;
    }

    /** The side of a promenade column that faces open water, or null inland. */
    private static @Nullable Direction waterSide(LevelAccessor level, SettlementPlan plan, int wx, int wz) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int nx = wx + d.getStepX(), nz = wz + d.getStepZ();
            byte t = plan.tileAt(nx, nz); // the planned band runs out over the water; a bridge or road there is no edge
            if ((t == SettlementPlan.TILE_NONE || t == SettlementPlan.TILE_QUAY_PROMENADE) && isOpenWater(level, nx, nz)) return d;
        }
        return null;
    }

    /**
     * True where the promenade's rail runs: beside open water, or touching it only at a corner, so the rail turns the
     * diagonal steps of a shore without a gap.
     */
    private static boolean onQuayEdge(LevelAccessor level, SettlementPlan plan, int wx, int wz) {
        if (waterSide(level, plan, wx, wz) != null) return true;
        for (int dx = -1; dx <= 1; dx += 2) for (int dz = -1; dz <= 1; dz += 2) {
            byte t = plan.tileAt(wx + dx, wz + dz);
            if ((t == SettlementPlan.TILE_NONE || t == SettlementPlan.TILE_QUAY_PROMENADE) && isOpenWater(level, wx + dx, wz + dz)) return true;
        }
        return false;
    }

    private static boolean onPromenade(LevelAccessor level, SettlementPlan plan, int wx, int wz) {
        return plan.tileAt(wx, wz) == SettlementPlan.TILE_QUAY_PROMENADE && waterDistance(level, wx, wz) > 0;
    }

    /** Blocks to the nearest open water, 1 to {@link #PROMENADE_WIDTH}; 0 in the water, -1 if none is that near. */
    private static int waterDistance(LevelAccessor level, int wx, int wz) {
        if (isOpenWater(level, wx, wz)) return 0;
        for (int k = 1; k <= PROMENADE_WIDTH; k++) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && isOpenWater(level, wx + dx * k, wz + dz * k)) return k;
            }
        }
        return -1;
    }

    private static final int PROMENADE_WIDTH = 5;

    /**
     * Height of the promenade: level at two above the sea for the outer three blocks, then up a step a block to meet
     * the bank. A high bank keeps its own height, and near a street the walk rises to meet it.
     */
    private static int quayTop(LevelAccessor level, SettlementPlan plan, int wx, int wz) {
        int ground = findNaturalGroundY(level, wx, wz, plan.heightAt(wx, wz));
        if (ground > 68) return ground;
        int top = Math.min(Math.max(64, ground), 64 + Math.max(0, waterDistance(level, wx, wz) - 3));
        for (int dz = -4; dz <= 4; dz++) for (int dx = -4; dx <= 4; dx++) {
            byte t = plan.tileAt(wx + dx, wz + dz);
            if (t != SettlementPlan.TILE_MAIN_ROAD && t != SettlementPlan.TILE_LANE) continue;
            top = Math.max(top, Math.min(ground, plan.heightAt(wx + dx, wz + dz) - Math.max(Math.abs(dx), Math.abs(dz)) + 1));
        }
        return top;
    }

    /** Cast-iron promenade lamp: plinth, three lengths of column and the lantern; {@code y} is its lowest block. */
    private static void buildPromenadeLamp(LevelAccessor level, int x, int y, int z, @Nullable BoundingBox clip, int flags) {
        BlockState post = ModStreetscape.PROMENADE_LAMP_POST.get().defaultBlockState();
        for (int k = 0; k < 4; k++) set(level, clip, x, y + k, z, post.setValue(PromenadeLampPostBlock.BASE, k == 0), flags);
        set(level, clip, x, y + 4, z, ModStreetscape.PROMENADE_LANTERN.get().defaultBlockState(), flags);
    }

    /**
     * Harbour promenade along the shoreline of Tier 3-4 cities (§34): a paved walk on a ribbed concrete harbour wall,
     * with a dark kerb and railing at the edge, a cast-iron lamp every nine blocks one step in from the rail, and a pair
     * of iron chairs facing the water between lamps. The railing itself goes on in {@link #placeRailing}.
     */
    private static void placeQuayPromenadeColumn(LevelAccessor level, SettlementPlan plan, BiomeCivPalette pal,
                                                 int wx, int wz, @Nullable BoundingBox clip, RandomSource rng, int flags) {
        if (waterDistance(level, wx, wz) <= 0) return; // open water, or the planned band's spare width
        int y = quayTop(level, plan, wx, wz);
        Direction out = waterSide(level, plan, wx, wz);
        boolean edge = onQuayEdge(level, plan, wx, wz);
        set(level, clip, wx, y, wz, (edge ? ModStreetscape.QUAY_CONCRETE : ModCity.PAVING_SLABS).get().defaultBlockState(), flags);
        fillDown(level, clip, wx, y - 1, wz, ModStreetscape.QUAY_CONCRETE.get().defaultBlockState(), 10, flags);
        clearRoadHeadroom(level, clip, wx, y, wz, 6, flags);
        boolean open = !insideAnyLotRect(plan, wx, wz) && !nearAnyDoor(plan, wx, wz, 2);
        if (out != null) {
            // The face is concrete from the kerb to the bed, and every other column of it is a rib. A corner stays plain.
            boolean corner = isOpenWater(level, wx + out.getClockWise().getStepX(), wz + out.getClockWise().getStepZ())
                    || isOpenWater(level, wx + out.getCounterClockWise().getStepX(), wz + out.getCounterClockWise().getStepZ());
            int along = out.getAxis() == Direction.Axis.Z ? wx : wz;
            boolean rib = !corner && Math.floorMod(along, 2) == 0;
            for (int wy = y - 1; wy >= y - 10; wy--) {
                boolean wet = level.getFluidState(new BlockPos(wx + out.getStepX(), wy, wz + out.getStepZ())).getType().isSame(net.minecraft.world.level.material.Fluids.WATER);
                if (wy <= 62 && !wet) break; // the seabed
                set(level, clip, wx, wy, wz, rib ? ModStreetscape.QUAY_RIB.get().defaultBlockState()
                        .setValue(FacingPropBlock.FACING, out).setValue(QuayRibBlock.WATERLOGGED, wet)
                        : ModStreetscape.QUAY_CONCRETE.get().defaultBlockState(), flags);
            }
            return;
        }
        if (edge || !open) return;
        // Half steps, so the walk is entered and climbed without a jump: down to the street or lawn, up to a higher bank.
        BlockState half = ModCity.PAVING_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int nx = wx + d.getStepX(), nz = wz + d.getStepZ();
            if (insideAnyLotRect(plan, nx, nz)) continue;
            if (onPromenade(level, plan, nx, nz)) {
                if (quayTop(level, plan, nx, nz) != y + 1) continue;
                set(level, clip, wx, y + 1, wz, half, flags);
                return;
            }
            if (isOpenWater(level, nx, nz) || findNaturalGroundY(level, nx, nz, plan.heightAt(nx, nz)) != y - 1) continue;
            set(level, clip, wx, y, wz, half, flags);
            set(level, clip, wx, y - 1, wz, ModCity.PAVING_SLABS.get().defaultBlockState(), flags);
            return;
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int ex = wx + d.getStepX(), ez = wz + d.getStepZ();
            if (plan.tileAt(ex, ez) != SettlementPlan.TILE_QUAY_PROMENADE || waterSide(level, plan, ex, ez) != d) continue;
            int spot = Math.floorMod(d.getAxis() == Direction.Axis.Z ? wx : wz, 9);
            if (spot == 0) {
                buildPromenadeLamp(level, wx, y + 1, wz, clip, flags);
            } else if (spot == 4 || spot == 5) {
                set(level, clip, wx, y + 1, wz, ModStreetscape.CAFE_CHAIR.get().defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING, d), flags);
            }
            return;
        }
    }

    /**
     * Stone city entry arch spanning a Tier 3-4 main avenue where it enters the city (DESIGN-DOCUMENT §15b).
     * Grounded piers straddle the carriageway with 5 blocks of clear headroom underneath.
     * TODO(claude-art): restyle arch voussoirs, city crest keystone, and flanking lanterns.
     */
    private static void buildStreetArch(LevelAccessor level, BiomeCivPalette pal,
                                        SettlementPlan.StreetArch arch, @Nullable BoundingBox clip, int flags) {
        int ox = arch.x(), oz = arch.z();
        int oy = findNaturalGroundY(level, ox, oz, arch.y());
        // Span perpendicular to the road axis so traffic rides straight through the opening.
        int sx = arch.roadAxis() == Direction.Axis.Z ? 1 : 0;
        int sz = arch.roadAxis() == Direction.Axis.Z ? 0 : 1;
        int ax = arch.roadAxis() == Direction.Axis.Z ? 0 : 1; // along road
        int az = arch.roadAxis() == Direction.Axis.Z ? 1 : 0;

        int halfSpan = 4; // Piers at +-4..+-5; clear 7-block opening at -3..+3!
        for (int side = -1; side <= 1; side += 2) {
            for (int p = halfSpan; p <= halfSpan + 1; p++) {
                for (int d = -1; d <= 1; d++) {
                    int wx = ox + sx * (side * p) + ax * d;
                    int wz = oz + sz * (side * p) + az * d;
                    fillDown(level, clip, wx, oy, wz, Blocks.STONE_BRICKS.defaultBlockState(), 8, flags);
                    for (int dy = 1; dy <= 7; dy++) {
                        BlockState st = (dy == 1 || dy == 7) ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                                : (d == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState());
                        set(level, clip, wx, oy + dy, wz, st, flags);
                    }
                    set(level, clip, wx, oy + 8, wz, Blocks.STONE_BRICK_SLAB.defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
                }
            }
        }
        // Overhead stone arch spanning across -3..+3 with 5+ blocks headroom
        for (int lat = -(halfSpan - 1); lat <= (halfSpan - 1); lat++) {
            int abs = Math.abs(lat);
            int archBottom = (abs == halfSpan - 1) ? 5 : 6;
            for (int d = -1; d <= 1; d++) {
                int wx = ox + sx * lat + ax * d;
                int wz = oz + sz * lat + az * d;
                // Ensure clear carriageway below the arch
                for (int dy = 1; dy < archBottom; dy++) {
                    set(level, clip, wx, oy + dy, wz, Blocks.AIR.defaultBlockState(), flags);
                }
                for (int dy = archBottom; dy <= 7; dy++) {
                    BlockState st = (lat == 0 && dy == 6) ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                            : (dy == 7 ? Blocks.POLISHED_ANDESITE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                    set(level, clip, wx, oy + dy, wz, st, flags);
                }
                if (Math.abs(d) == 1 && (lat & 1) == 0) {
                    set(level, clip, wx, oy + 8, wz, Blocks.STONE_BRICK_WALL.defaultBlockState(), flags);
                } else {
                    set(level, clip, wx, oy + 8, wz, Blocks.STONE_BRICK_SLAB.defaultBlockState()
                            .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
                }
            }
        }
        // Hanging lantern at the arch crown + two pier lanterns
        set(level, clip, ox, oy + 5, oz, Blocks.LANTERN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), flags);
        set(level, clip, ox + sx * (halfSpan - 1), oy + 4, oz + sz * (halfSpan - 1),
                Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), flags);
        set(level, clip, ox - sx * (halfSpan - 1), oy + 4, oz - sz * (halfSpan - 1),
                Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), flags);
    }

    /**
     * Simple block-arranged Tier 3-4 plaza and street props (fountain, statue, post box, street bin).
     * Grounded via {@link #fillDown} so nothing floats on sloped ground.
     * TODO(claude-art): replace simple block props with bespoke models for statues, post boxes, and bins.
     */
    private static void buildPlazaProp(LevelAccessor level, BiomeCivPalette pal,
                                       SettlementPlan.PlazaProp prop, @Nullable BoundingBox clip, int flags) {
        int ox = prop.x(), oz = prop.z();
        int oy = findNaturalGroundY(level, ox, oz, prop.y());
        switch (prop.kind()) {
            case FOUNTAIN -> {
                // Grounded 5x5 stone basin with central pillar jet and corner lanterns (TODO(claude-art))
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        boolean rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                        boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                        fillDown(level, clip, ox + dx, oy, oz + dz, Blocks.STONE_BRICKS.defaultBlockState(), 5, flags);
                        if (rim) {
                            set(level, clip, ox + dx, oy + 1, oz + dz, corner
                                    ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                                    : Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
                            if (corner) set(level, clip, ox + dx, oy + 2, oz + dz, Blocks.LANTERN.defaultBlockState(), flags);
                        } else {
                            set(level, clip, ox + dx, oy, oz + dz, Blocks.POLISHED_ANDESITE.defaultBlockState(), flags);
                            set(level, clip, ox + dx, oy + 1, oz + dz, Blocks.WATER.defaultBlockState(), flags);
                        }
                    }
                }
                set(level, clip, ox, oy + 1, oz, Blocks.STONE_BRICKS.defaultBlockState(), flags);
                set(level, clip, ox, oy + 2, oz, Blocks.STONE_BRICK_WALL.defaultBlockState(), flags);
                set(level, clip, ox, oy + 3, oz, Blocks.WATER.defaultBlockState(), flags);
            }
            case STATUE -> {
                // Grounded 3x3 stepped plinth + carved stone statue figure (TODO(claude-art))
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        fillDown(level, clip, ox + dx, oy, oz + dz, Blocks.STONE_BRICKS.defaultBlockState(), 5, flags);
                        boolean center = dx == 0 && dz == 0;
                        set(level, clip, ox + dx, oy + 1, oz + dz, center
                                ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                                : Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
                    }
                }
                set(level, clip, ox, oy + 2, oz, Blocks.POLISHED_ANDESITE.defaultBlockState(), flags);
                set(level, clip, ox, oy + 3, oz, Blocks.STONE_BRICK_WALL.defaultBlockState(), flags);
                set(level, clip, ox, oy + 4, oz, Blocks.POLISHED_ANDESITE.defaultBlockState(), flags);
                set(level, clip, ox - 1, oy + 3, oz, Blocks.STONE_BRICK_WALL.defaultBlockState(), flags);
                set(level, clip, ox + 1, oy + 3, oz, Blocks.IRON_BARS.defaultBlockState(), flags);
                set(level, clip, ox + 1, oy + 4, oz, Blocks.LANTERN.defaultBlockState(), flags);
            }
            case POST_BOX -> {
                // Grounded red terracotta post box with slab cap and iron slot (TODO(claude-art))
                fillDown(level, clip, ox, oy, oz, Blocks.STONE_BRICKS.defaultBlockState(), 4, flags);
                set(level, clip, ox, oy + 1, oz, Blocks.RED_TERRACOTTA.defaultBlockState(), flags);
                set(level, clip, ox, oy + 2, oz, Blocks.RED_TERRACOTTA.defaultBlockState(), flags);
                set(level, clip, ox, oy + 3, oz, Blocks.SMOOTH_STONE_SLAB.defaultBlockState()
                        .setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
            }
            case BIN -> {
                // Grounded street bin: cauldron with dark-oak trapdoor lid (TODO(claude-art))
                fillDown(level, clip, ox, oy, oz, Blocks.COBBLESTONE.defaultBlockState(), 4, flags);
                set(level, clip, ox, oy + 1, oz, Blocks.CAULDRON.defaultBlockState(), flags);
                set(level, clip, ox, oy + 2, oz, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState(), flags);
            }
        }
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
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                set(level, clip, ox + dx, oy, oz + dz, Blocks.COARSE_DIRT.defaultBlockState(), flags);
                clearRoadHeadroom(level, clip, ox + dx, oy, oz + dz, 4, flags);
            }
        }
        // A cargo wagon two blocks wide and four long, its shaft resting on the ground to the north. It stands beside
        // the yard's middle, which is the carter's place of work.
        int y = oy + 1;
        for (int dx = 1; dx <= 2; dx++) {
            for (int dz = -1; dz <= 2; dz++) {
                set(level, clip, ox + dx, y, oz + dz, ModStreetscape.WAGON_BED.get().defaultBlockState()
                        .setValue(WagonBedBlock.joined(Direction.WEST), dx == 2)
                        .setValue(WagonBedBlock.joined(Direction.EAST), dx == 1)
                        .setValue(WagonBedBlock.joined(Direction.NORTH), dz > -1)
                        .setValue(WagonBedBlock.joined(Direction.SOUTH), dz < 2), flags);
            }
            set(level, clip, ox + dx, y, oz - 2, facing(ModStreetscape.WAGON_SHAFT.get(), Direction.NORTH), flags);
        }
        for (Direction out : new Direction[]{Direction.WEST, Direction.EAST}) {
            int wx = out == Direction.WEST ? ox : ox + 3;
            set(level, clip, wx, y, oz - 1, facing(ModStreetscape.SMALL_WAGON_WHEEL.get(), out), flags);
            set(level, clip, wx, y, oz + 2, facing(ModStreetscape.WAGON_WHEEL.get(), out), flags);
        }
        BlockState barrel = Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
        BlockState hay = Blocks.HAY_BLOCK.defaultBlockState();
        set(level, clip, ox + 1, y + 1, oz - 1, barrel, flags);
        set(level, clip, ox + 2, y + 1, oz - 1, facing(ModStreetscape.GRAIN_SACKS.get(), Direction.NORTH), flags);
        set(level, clip, ox + 1, y + 1, oz, facing(ModStreetscape.GRAIN_SACKS.get(), Direction.WEST), flags);
        set(level, clip, ox + 2, y + 1, oz, barrel, flags);
        set(level, clip, ox + 2, y + 1, oz + 1, facing(ModStreetscape.GRAIN_SACKS.get(), Direction.EAST), flags);
        set(level, clip, ox + 1, y + 1, oz + 2, hay, flags);
        set(level, clip, ox + 2, y + 1, oz + 2, hay.setValue(BlockStateProperties.AXIS, Direction.Axis.X), flags);
        // Waiting to be loaded, and a rail to tie the horse to.
        set(level, clip, ox - 2, y, oz + 2, hay, flags);
        set(level, clip, ox - 1, y, oz + 2, facing(ModStreetscape.GRAIN_SACKS.get(), Direction.NORTH), flags);
        BlockState rail = pal.fenceBlock().defaultBlockState();
        for (int dz = -2; dz <= 0; dz++) {
            set(level, clip, ox - 2, y, oz + dz, rail.setValue(BlockStateProperties.NORTH, dz > -2)
                    .setValue(BlockStateProperties.SOUTH, dz < 0), flags);
        }
    }

    private static BlockState facing(Block block, Direction dir) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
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
