package com.projectzero.gates.red.world;

import com.projectzero.gates.GateRank;
import com.projectzero.gates.red.MuralTabletBlock;
import com.projectzero.instance.InstanceRules;
import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import static com.projectzero.gates.red.world.DrownedColonnadeDetail.set;

/**
 * Chunk-by-chunk world builder for **The Drowned Colonnade v2** (~1000 blocks across, §9).
 *
 * <p>Builds a single 16×16 chunk cleanly from a cached {@link DrownedColonnadePlan} in ~1–3 ms,
 * sealing every chunk's floor ({@code bound_stone}) and sky ceiling ({@code barrier}). The edge of
 * the world is a dense forest ({@link RedForestEdge}, owner 2026-12-19) instead of a visible wall:
 * an invisible {@code barrier} ring at the radius keeps everyone in, and the forest carries on past
 * it as backdrop so the world looks endless. {@code /pz instance audit} stays clean.
 */
public final class DrownedColonnadeChunkBuilder {
    private DrownedColonnadeChunkBuilder() {}

    public static void buildChunk(ServerLevel level, DrownedColonnadePlan plan, GateRank rank,
                                  RedWorldPalette pal, int chunkX, int chunkZ) {
        int x0 = chunkX << 4;
        int z0 = chunkZ << 4;
        int x1 = x0 + 15;
        int z1 = z0 + 15;

        BlockPos origin = plan.origin;
        int ox = origin.getX();
        int wy = origin.getY();
        int oz = origin.getZ();
        int r = plan.radius;
        int r2 = r * r;
        int floorY = wy - InstanceRules.RED_WORLD_FLOOR_DEPTH;
        int ceilY = wy + InstanceRules.RED_WORLD_CEILING_OFFSET;

        // Quick reject if the entire chunk lies outside the backdrop forest
        int outerR = r + RedForestEdge.DEPTH_OUT;
        int nearestX = Math.max(x0, Math.min(ox, x1));
        int nearestZ = Math.max(z0, Math.min(oz, z1));
        long minDistSq = (long) (nearestX - ox) * (nearestX - ox) + (long) (nearestZ - oz) * (nearestZ - oz);
        if (minDistSq > (long) (outerR + 1) * (outerR + 1)) {
            return;
        }
        int outerR2 = outerR * outerR;
        int bandR = r - RedForestEdge.SHORE_IN;
        long bandR2 = (long) bandR * bandR;

        BoundingBox box = new BoundingBox(x0, Math.max(0, floorY), z0, x1, Math.min(255, ceilY), z1);
        RandomSource rng = RandomSource.create(plan.seed ^ ChunkPos.asLong(chunkX, chunkZ));
        BlockState boundStone = ModBlocks.BOUND_STONE.get().defaultBlockState();
        BlockState barrier = Blocks.BARRIER.defaultBlockState();

        // 1. Watertight lagoon floor, shallow turquoise water, sand bars, coral/kelp & sky cap
        for (int z = z0; z <= z1; z++) {
            int dz = z - oz;
            for (int x = x0; x <= x1; x++) {
                int dx = x - ox;
                int d2 = dx * dx + dz * dz;
                if (d2 > outerR2) continue;

                // Solid unbreakable floor & invisible sky ceiling under the whole world and its forest
                set(level, box, x, floorY, z, boundStone);
                set(level, box, x, ceilY, z, barrier);

                // The beach and the forest band are built by RedForestEdge below
                if (d2 >= bandR2) continue;

                // Organic lagoon seabed height (shallows, sand bars, deeper channels)
                double wave = Math.sin(dx * 0.025) * Math.cos(dz * 0.021)
                        + 0.55 * Math.sin((dx + dz) * 0.045)
                        + 0.35 * Math.cos((dx - dz) * 0.062);
                int bedY = wy - 3 + (int) Math.round(wave * 2.1);
                bedY = Math.max(floorY + 1, Math.min(wy + 1, bedY));

                for (int y = floorY + 1; y <= bedY; y++) {
                    BlockState st;
                    if (y < bedY) {
                        st = pal.lagoonBed();
                    } else if (bedY >= wy) {
                        st = (Math.floorMod(dx * 13 + dz * 7, 5) == 0) ? pal.weatheredMarble(x, y, z) : pal.sandBar();
                    } else {
                        st = (wave > 0.35) ? pal.sandBar() : pal.lagoonBed();
                    }
                    set(level, box, x, y, z, st);
                }

                // Fill turquoise lagoon water up to wy + aquatic flora in shallows
                for (int y = bedY + 1; y <= wy; y++) {
                    set(level, box, x, y, z, pal.water());
                }
                if (bedY < wy - 1) {
                    int h = Math.floorMod(x * 31337 ^ z * 7919, 37);
                    if (h == 0) set(level, box, x, bedY + 1, z, Blocks.SEAGRASS.defaultBlockState());
                    else if (h == 1 && bedY < wy - 2) set(level, box, x, bedY + 1, z, Blocks.KELP_PLANT.defaultBlockState());
                    else if (h == 2) set(level, box, x, bedY + 1, z, Blocks.SEA_PICKLE.defaultBlockState());
                    else if (h == 3) set(level, box, x, bedY + 1, z, Blocks.BRAIN_CORAL_BLOCK.defaultBlockState());
                    else if (h == 4) set(level, box, x, bedY + 1, z, Blocks.TUBE_CORAL_BLOCK.defaultBlockState());
                }
            }
        }

        // 1b. The forest edge: beach, dense forest and the backdrop forest past the barrier
        buildForestEdge(level, box, plan, floorY);

        // 2. Causeways & broken bridges connecting all districts
        buildCauseways(level, box, plan, pal);

        // 3. District 1: The Lagoon Gate (ruined harbour, quays, toppled lighthouse, sunken boats, customs hall)
        if (intersectsCircle(box, DrownedColonnadePlan.DistrictId.LAGOON_GATE.center(origin), 125)) {
            buildLagoonGate(level, box, origin, pal);
        }

        // 4. District 2: The Colonnade Ward (column avenues, statues, fountains, bathhouse, Wardens' Camp)
        if (intersectsCircle(box, DrownedColonnadePlan.DistrictId.COLONNADE_WARD.center(origin), 150)) {
            buildColonnadeWard(level, box, origin, pal);
        }

        // 5. District 3: The Aqueduct Terraces (3-tier arched aqueducts, waterfalls, 3 colossal waterwheels)
        if (intersectsCircle(box, DrownedColonnadePlan.DistrictId.AQUEDUCT_TERRACES.center(origin), 140)) {
            buildAqueductTerraces(level, box, origin, pal);
        }

        // 6. District 4: The Hanging Gardens (overgrown cliff terraces, flowering trees, greenhouse dome)
        if (intersectsCircle(box, DrownedColonnadePlan.DistrictId.HANGING_GARDENS.center(origin), 135)) {
            buildHangingGardens(level, box, origin, pal);
        }

        // 7. District 5: The Temple Tree (shattered temple, roots tearing marble, climbable hollow trunk -> Sky Wards)
        if (intersectsCircle(box, plan.templeTreeCenter, 130)) {
            buildTempleTree(level, box, plan, pal);
        }

        // 8. District 6: The Archive of Weights (arched library, collapsed shelves, giant balance scale-pans)
        if (intersectsCircle(box, DrownedColonnadePlan.DistrictId.ARCHIVE_OF_WEIGHTS.center(origin), 130)) {
            buildArchiveOfWeights(level, box, origin, pal);
        }

        // 9. District 7: The High Court (84+ block cliff city, processional stair, waterfalls, Magistrate's High Hall)
        if (intersectsCircle(box, DrownedColonnadePlan.DistrictId.HIGH_COURT.center(origin), 150)) {
            buildHighCourt(level, box, plan, pal);
        }

        // 10. District 8: The Sky Wards (floating broken city shards + broken sky bridges)
        buildSkyWards(level, box, plan, pal);

        // 11. 8 Hidden Rubble Rooms, 24 Mural Tablets, 25 Loot Caches
        buildInteractiveLandmarks(level, box, plan, rank, pal, rng);

        // 12. Invisible barrier ring at the radius (last, so nothing built above can open a gap)
        buildBarrierRing(level, box, plan, floorY, ceilY);
    }

    // ------------------------------------------------------------------ Forest edge & barrier

    private static void buildForestEdge(ServerLevel level, BoundingBox box, DrownedColonnadePlan plan, int floorY) {
        BlockPos o = plan.origin;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        RedForestEdge.Sink sink = (x, y, z, code, replace) -> {
            if (!box.isInside(x, y, z)) return;
            m.set(x, y, z);
            if (!replace) {
                BlockState cur = level.getBlockState(m);
                if (!cur.isAir() && !cur.canBeReplaced()) return;
                if (!cur.getFluidState().isEmpty()) return;
            }
            BlockState st = forestBlock(code);
            if (st != null) level.setBlock(m, st, Block.UPDATE_CLIENTS);
        };
        RedForestEdge.build(sink, o.getX(), o.getY(), o.getZ(), plan.radius, floorY, plan.seed ^ 0xF0E5L,
                box.minX(), box.minZ(), box.maxX(), box.maxZ());
    }

    /**
     * Closes the world at its radius: every rim column (where a 4-neighbour leaves the disc, the
     * same ring {@code /pz instance audit} checks) gets {@code bound_stone} below the ground and an
     * invisible {@code barrier} wherever a player could otherwise pass. Tree trunks and leaves that
     * cross the ring stay (they block movement and can't be broken here), so no slice is cut
     * through the canopy.
     */
    private static void buildBarrierRing(ServerLevel level, BoundingBox box, DrownedColonnadePlan plan,
                                         int floorY, int ceilY) {
        int ox = plan.origin.getX(), wy = plan.origin.getY(), oz = plan.origin.getZ();
        int r = plan.radius;
        int r2 = r * r;
        long forestSeed = plan.seed ^ 0xF0E5L;
        BlockState boundStone = ModBlocks.BOUND_STONE.get().defaultBlockState();
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int z = box.minZ(); z <= box.maxZ(); z++) {
            int dz = z - oz;
            for (int x = box.minX(); x <= box.maxX(); x++) {
                int dx = x - ox;
                if (dx * dx + dz * dz > r2) continue;
                boolean isRim = ((dx + 1) * (dx + 1) + dz * dz > r2)
                        || ((dx - 1) * (dx - 1) + dz * dz > r2)
                        || (dx * dx + (dz + 1) * (dz + 1) > r2)
                        || (dx * dx + (dz - 1) * (dz - 1) > r2);
                if (!isRim) continue;
                int groundTop = wy + RedForestEdge.groundRel(dx, dz, r, forestSeed);
                for (int y = floorY + 1; y < ceilY; y++) {
                    m.set(x, y, z);
                    if (y < groundTop) {
                        // Hidden under the forest floor: seal the column so nobody can dig around the ring
                        level.setBlock(m, boundStone, Block.UPDATE_CLIENTS);
                    } else if (y > groundTop && !isRingSolid(level.getBlockState(m))) {
                        level.setBlock(m, barrier, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    /** Solid natural blocks that already block movement (logs, leaves, wood) and can stay in the ring. */
    private static boolean isRingSolid(BlockState st) {
        return st.is(net.minecraft.tags.BlockTags.LOGS) || st.is(net.minecraft.tags.BlockTags.LEAVES)
                || st.is(Blocks.BARRIER) || st.getBlock().defaultDestroyTime() < 0.0F;
    }

    /** Maps {@link RedForestEdge} block codes to block states. Leaves are persistent so they never decay. */
    private static BlockState forestBlock(char code) {
        return switch (code) {
            case 'g' -> Blocks.GRASS_BLOCK.defaultBlockState();
            case 'p' -> Blocks.PODZOL.defaultBlockState();
            case 'm' -> Blocks.MOSS_BLOCK.defaultBlockState();
            case 'c' -> Blocks.COARSE_DIRT.defaultBlockState();
            case 'r' -> Blocks.ROOTED_DIRT.defaultBlockState();
            case 'd' -> Blocks.DIRT.defaultBlockState();
            case 's' -> Blocks.STONE.defaultBlockState();
            case 'a' -> Blocks.SAND.defaultBlockState();
            case 'w' -> Blocks.WATER.defaultBlockState();
            case 'T' -> Blocks.DARK_OAK_LOG.defaultBlockState();
            case 'U' -> Blocks.MANGROVE_LOG.defaultBlockState();
            case 'K' -> Blocks.DARK_OAK_WOOD.defaultBlockState();
            case 'x' -> Blocks.DARK_OAK_LOG.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X);
            case 'z' -> Blocks.DARK_OAK_LOG.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z);
            case 'A' -> persistent(Blocks.DARK_OAK_LEAVES.defaultBlockState());
            case 'B' -> persistent(Blocks.AZALEA_LEAVES.defaultBlockState());
            case 'F' -> persistent(Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState());
            case 'f' -> Blocks.FERN.defaultBlockState();
            case 't' -> Blocks.SHORT_GRASS.defaultBlockState();
            case 'o' -> Blocks.MOSS_CARPET.defaultBlockState();
            case 'y' -> Blocks.AZALEA.defaultBlockState();
            case 'Y' -> Blocks.FLOWERING_AZALEA.defaultBlockState();
            case 'h' -> Blocks.CAVE_VINES_PLANT.defaultBlockState();
            case 'H' -> Blocks.CAVE_VINES.defaultBlockState();
            case 'G' -> Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, true);
            default -> null;
        };
    }

    private static BlockState persistent(BlockState leaves) {
        return leaves.hasProperty(LeavesBlock.PERSISTENT) ? leaves.setValue(LeavesBlock.PERSISTENT, true) : leaves;
    }

    // ------------------------------------------------------------------ Causeways

    private static void buildCauseways(ServerLevel level, BoundingBox box, DrownedColonnadePlan plan, RedWorldPalette pal) {
        int wy = plan.origin.getY();
        for (DrownedColonnadePlan.Causeway cw : plan.causeways) {
            int minX = Math.min(cw.from().getX(), cw.to().getX()) - cw.width();
            int maxX = Math.max(cw.from().getX(), cw.to().getX()) + cw.width();
            int minZ = Math.min(cw.from().getZ(), cw.to().getZ()) - cw.width();
            int maxZ = Math.max(cw.from().getZ(), cw.to().getZ()) + cw.width();
            if (maxX < box.minX() || minX > box.maxX() || maxZ < box.minZ() || minZ > box.maxZ()) continue;

            double len = Math.hypot(cw.to().getX() - cw.from().getX(), cw.to().getZ() - cw.from().getZ());
            int steps = Math.max(1, (int) Math.ceil(len));
            int halfW = cw.width() / 2;
            int deckY = wy + cw.deckYOffset();

            for (int i = 0; i <= steps; i++) {
                // Broken bridge gaps every ~44 blocks if broken=true (short swim/jump!)
                if (cw.broken() && i > 18 && i < steps - 18 && (i % 44 >= 20 && i % 44 <= 25)) continue;
                int cx = (int) Math.round(cw.from().getX() + (cw.to().getX() - cw.from().getX()) * (i / (double) steps));
                int cz = (int) Math.round(cw.from().getZ() + (cw.to().getZ() - cw.from().getZ()) * (i / (double) steps));
                if (cx + halfW + 1 < box.minX() || cx - halfW - 1 > box.maxX()
                        || cz + halfW + 1 < box.minZ() || cz - halfW - 1 > box.maxZ()) continue;

                for (int dz = -halfW; dz <= halfW; dz++) {
                    for (int dx = -halfW; dx <= halfW; dx++) {
                        int x = cx + dx, z = cz + dz;
                        boolean edge = Math.abs(dx) == halfW || Math.abs(dz) == halfW;
                        set(level, box, x, deckY, z, edge ? pal.marbleTrim() : pal.weatheredMarble(x, deckY, z));
                        if (edge && i % 10 == 0) {
                            set(level, box, x, deckY + 1, z, pal.marblePillar());
                            set(level, box, x, deckY + 2, z, pal.verdigrisAccent());
                            // Stone arch pier into lagoon
                            for (int y = deckY - 1; y >= wy - 5; y--) {
                                set(level, box, x, y, z, pal.marbleBrick());
                            }
                        } else if (edge && i % 3 == 0) {
                            set(level, box, x, deckY + 1, z, pal.marbleWallBlock().defaultBlockState());
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ District 1: The Lagoon Gate

    /** TODO(claude-art): restyle Lagoon Gate harbour quays, toppled lighthouse, sunken boats &amp; customs hall. */
    private static void buildLagoonGate(ServerLevel level, BoundingBox box, BlockPos origin, RedWorldPalette pal) {
        int ox = origin.getX(), wy = origin.getY(), oz = origin.getZ();

        // Arrival plinth & sweeping curved harbour quays
        for (int z = Math.max(box.minZ(), oz + 320); z <= Math.min(box.maxZ(), oz + 430); z++) {
            for (int x = Math.max(box.minX(), ox - 76); x <= Math.min(box.maxX(), ox + 76); x++) {
                int dx = x - ox;
                int dz = z - (oz + 365);
                double d = Math.hypot(dx, dz);
                // Arrival grand dock platform at z +400..+422
                boolean arrivalDock = Math.abs(dx) <= 18 && z >= oz + 396 && z <= oz + 424;
                // Curved east/west breakwater quays framing the harbour basin
                boolean quayArc = d >= 44 && d <= 56 && z <= oz + 406 && Math.abs(dx) >= 14;
                if (arrivalDock || quayArc) {
                    int topY = arrivalDock ? wy + 1 : wy + 2;
                    for (int y = wy - 4; y <= topY; y++) {
                        set(level, box, x, y, z, y == topY ? pal.weatheredMarble(x, y, z) : pal.marbleBrick());
                    }
                    if (arrivalDock && Math.abs(dx) <= 10 && Math.abs(z - (oz + 412)) <= 8) {
                        set(level, box, x, topY, z, DrownedColonnadeDetail.mosaicFloorAt(pal, x, z, ox, oz + 412));
                    }
                }
            }
        }

        // Welcome gate columns flanking arrival dock + mooring posts
        for (int sx : new int[]{-10, 10}) {
            DrownedColonnadeDetail.placeColumn(level, box, pal, ox + sx, wy + 2, oz + 400, 10, false, true);
            DrownedColonnadeDetail.placeStatue(level, box, pal, ox + sx * 2, wy + 2, oz + 396,
                    sx < 0 ? Direction.EAST : Direction.WEST, true, false);
        }
        // Mooring posts along harbour basin
        for (int z = oz + 332; z <= oz + 392; z += 12) {
            for (int sx : new int[]{-36, 36}) {
                for (int dy = -2; dy <= 3; dy++) set(level, box, ox + sx, wy + dy, z, Blocks.DARK_OAK_LOG.defaultBlockState());
                set(level, box, ox + sx, wy + 4, z, Blocks.LANTERN.defaultBlockState());
            }
        }

        // Toppled Lighthouse on west quay (-48, wy+2, +355): broken circular base + fallen shaft lying eastward!
        int lx = ox - 48, lz = oz + 355;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 6.2) {
                    int h = d >= 4.2 ? 9 - Math.max(0, dx / 2) : 2;
                    for (int y = wy - 3; y <= wy + h; y++) {
                        set(level, box, lx + dx, y, lz + dz, pal.weatheredMarble(lx + dx, y, lz + dz));
                    }
                }
            }
        }
        // Toppled lighthouse cylinder stretching east into the harbour water
        for (int i = 6; i <= 24; i++) {
            int cx = lx + i;
            for (int dy = 0; dy <= 4; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double r = Math.hypot(dy - 2, dz);
                    if (r >= 2.1 && r <= 3.3) {
                        set(level, box, cx, wy + dy, lz + dz, i >= 21 ? pal.verdigris() : pal.weatheredMarble(cx, wy + dy, lz + dz));
                    }
                }
            }
            if (i == 22) set(level, box, cx, wy + 2, lz, pal.lightBlock());
        }

        // Ruined Customs Hall on east quay (+48, wy+2, +348) with stone arches & interior counter
        buildHallShell(level, box, pal, ox + 48, wy + 2, oz + 348, 14, 10, 9, true);

        // Two half-sunk ancient harbour boats
        DrownedColonnadeDetail.placeSunkenBoat(level, box, pal, ox - 20, wy, oz + 358, true);
        DrownedColonnadeDetail.placeSunkenBoat(level, box, pal, ox + 22, wy, oz + 332, false);
    }

    // ------------------------------------------------------------------ District 2: The Colonnade Ward

    /** TODO(claude-art): restyle Colonnade Ward avenues, mosaic bathhouse, fountains &amp; Wardens' Camp shelter. */
    private static void buildColonnadeWard(ServerLevel level, BoundingBox box, BlockPos origin, RedWorldPalette pal) {
        int ox = origin.getX(), wy = origin.getY(), oz = origin.getZ();

        // Central sunken colonnade plaza & grand avenue of fluted columns
        for (int z = Math.max(box.minZ(), oz + 80); z <= Math.min(box.maxZ(), oz + 215); z++) {
            for (int x = Math.max(box.minX(), ox - 115); x <= Math.min(box.maxX(), ox + 105); x++) {
                int dx = x - ox;
                int dz = z - (oz + 145);
                double d = Math.hypot(dx, dz);
                boolean mainPlaza = d <= 42;
                boolean westCampIsland = Math.hypot(x - (ox - 92), z - (oz + 162)) <= 24;
                boolean eastBathhouse = x >= ox + 46 && x <= ox + 90 && z >= oz + 118 && z <= oz + 168;
                if (mainPlaza || westCampIsland || eastBathhouse) {
                    int yTop = westCampIsland ? wy + 2 : wy + 1;
                    for (int y = wy - 3; y <= yTop; y++) {
                        set(level, box, x, y, z, y == yTop ? pal.weatheredMarble(x, y, z) : pal.marbleBrick());
                    }
                    if (mainPlaza && d <= 22) {
                        set(level, box, x, yTop, z, DrownedColonnadeDetail.mosaicFloorAt(pal, x, z, ox, oz + 145));
                    }
                }
            }
        }

        // Double avenue of columns + broken lintel stubs + statues along the Colonnade Plaza
        for (int cz = oz + 92; cz <= oz + 196; cz += 13) {
            for (int sx : new int[]{-24, -12, 12, 24}) {
                boolean snapped = ((cz + sx) & 3) == 1;
                DrownedColonnadeDetail.placeColumn(level, box, pal, ox + sx, wy + 2, cz, 11, snapped, true);
                // Broken overhead lintel stubs moved from SunkenColonnadePiece
                if (!snapped) {
                    for (int lz = -2; lz <= 2; lz++) {
                        set(level, box, ox + sx, wy + 13, cz + lz, pal.marbleBrick());
                    }
                }
            }
            if (cz % 26 == 0) {
                DrownedColonnadeDetail.placeStatue(level, box, pal, ox - 18, wy + 2, cz + 6, Direction.EAST, false, false);
                DrownedColonnadeDetail.placeStatue(level, box, pal, ox + 18, wy + 2, cz + 6, Direction.WEST, false, (cz % 52 == 0));
            }
        }
        // Submerged reflection pool light accents in plaza strips (moved from SunkenColonnadePiece)
        for (int sx : new int[]{-18, 18}) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dx = -2; dx <= 2; dx++) {
                    set(level, box, ox + sx + dx, wy + 1, oz + 145 + dz, pal.water());
                    set(level, box, ox + sx + dx, wy, oz + 145 + dz, pal.lagoonBed());
                }
            }
            set(level, box, ox + sx, wy, oz + 145, pal.lightBlock());
        }

        // Running tiered marble fountain in plaza heart + flanking fountains
        DrownedColonnadeDetail.placeFountain(level, box, pal, ox, wy + 2, oz + 145, 7);
        DrownedColonnadeDetail.placeFountain(level, box, pal, ox - 32, wy + 2, oz + 145, 4);

        // Grand Aurelline Bathhouse on the east terrace (sunken mosaic pools + verdigris arched columns)
        int bx = ox + 68, bz = oz + 143;
        buildHallShell(level, box, pal, bx, wy + 2, bz, 18, 20, 11, true);
        for (int dz = -10; dz <= 10; dz++) {
            for (int dx = -8; dx <= 8; dx++) {
                if (Math.abs(dx) <= 6 && Math.abs(dz) <= 8) {
                    set(level, box, bx + dx, wy + 1, bz + dz, Blocks.WATER.defaultBlockState());
                    set(level, box, bx + dx, wy, bz + dz, DrownedColonnadeDetail.mosaicFloorAt(pal, bx + dx, bz + dz, bx, bz));
                }
            }
        }

        // Sheltered ruined colonnade pavilion over Wardens' Camp (-92, wy+3, +162)
        int wx = ox - 92, wz = oz + 162;
        for (int sx : new int[]{-9, 0, 9}) {
            for (int sz : new int[]{-9, 9}) {
                DrownedColonnadeDetail.placeColumn(level, box, pal, wx + sx, wy + 3, wz + sz, 8, false, true);
            }
        }
        set(level, box, wx, wy + 3, wz + 2, Blocks.CAMPFIRE.defaultBlockState());
    }

    // ------------------------------------------------------------------ District 3: The Aqueduct Terraces

    /** TODO(claude-art): restyle 3-tier aqueduct arches, waterfall breaks, and colossal stone waterwheels. */
    private static void buildAqueductTerraces(ServerLevel level, BoundingBox box, BlockPos origin, RedWorldPalette pal) {
        int ox = origin.getX(), wy = origin.getY(), oz = origin.getZ();
        int[] tierHeights = {10, 22, 34};
        int[] tierX = {ox - 215, ox - 255, ox - 295};

        for (int t = 0; t < 3; t++) {
            int ax = tierX[t];
            int deckY = wy + tierHeights[t];
            int zStart = oz - 80 + t * 12;
            int zEnd = oz + 115 - t * 12;
            if (ax + 8 < box.minX() || ax - 8 > box.maxX() || zEnd < box.minZ() || zStart > box.maxZ()) continue;

            for (int z = Math.max(box.minZ(), zStart); z <= Math.min(box.maxZ(), zEnd); z++) {
                int rel = z - zStart;
                boolean brokenGap = (rel > 45 && rel < 56) || (t == 2 && rel > 110 && rel < 120);
                int archPos = Math.floorMod(rel, 14);
                boolean pier = archPos <= 2;

                if (brokenGap) {
                    // Waterfall spilling out of the broken aqueduct channel!
                    if (rel == 46 || rel == 55 || rel == 111) {
                        for (int y = wy; y <= deckY; y++) {
                            set(level, box, ax, y, z, Blocks.WATER.defaultBlockState());
                        }
                    }
                    continue;
                }

                for (int dx = -4; dx <= 4; dx++) {
                    int x = ax + dx;
                    boolean parapet = Math.abs(dx) == 4;
                    boolean channel = Math.abs(dx) <= 1;
                    // Walkable aqueduct top + shallow water channel down center
                    set(level, box, x, deckY, z, channel ? Blocks.WATER.defaultBlockState() : pal.weatheredMarble(x, deckY, z));
                    set(level, box, x, deckY - 1, z, pal.marbleBrick());
                    if (parapet) {
                        BlockState pSt = (z % 5 == 0) ? pal.moss()
                                : ((z % 4 == 0) ? pal.verdigrisAccent() : pal.marbleWallBlock().defaultBlockState());
                        set(level, box, x, deckY + 1, z, pSt);
                        DrownedColonnadeDetail.placeCorniceEdge(level, box, pal, x, deckY - 1, z,
                                dx < 0 ? Direction.WEST : Direction.EAST);
                    }
                    // Piers and proper upward-curving arch underside between piers (moved from AqueductBridgePiece)
                    if (pier && Math.abs(dx) <= 3) {
                        for (int y = wy - 4; y < deckY - 1; y++) {
                            set(level, box, x, y, z, pal.weatheredMarble(x, y, z));
                        }
                    } else if (Math.abs(dx) <= 3) {
                        int distFromPier = Math.min(archPos - 2, 14 - archPos); // 1 near pier, 6 at arch crown
                        int spandrelDepth = Math.max(1, 5 - distFromPier);
                        for (int y = deckY - 2; y >= deckY - 1 - spandrelDepth; y--) {
                            set(level, box, x, y, z, pal.marbleBrick());
                        }
                    }
                }
            }
        }

        // Cross-bridges & stairs linking the 3 aqueduct tiers so players can climb from tier 1 -> 2 -> 3
        for (int step = 0; step < 36; step++) {
            int sx = ox - 219 - step * 2;
            int sy = wy + 10 + (step * 24) / 36;
            int sz = oz + 62;
            for (int dz = -2; dz <= 2; dz++) {
                set(level, box, sx, sy, sz + dz, pal.marbleBrick());
                set(level, box, sx - 1, sy, sz + dz, pal.marbleBrick());
            }
        }

        // Three colossal overgrown stone waterwheels turning beside the aqueduct channels!
        DrownedColonnadeDetail.placeWaterWheel(level, box, pal, ox - 235, wy + 7, oz + 28, 11, false);
        DrownedColonnadeDetail.placeWaterWheel(level, box, pal, ox - 275, wy + 14, oz - 14, 12, false);
        DrownedColonnadeDetail.placeWaterWheel(level, box, pal, ox - 205, wy + 5, oz + 74, 9, true);
    }

    // ------------------------------------------------------------------ District 4: The Hanging Gardens

    /** TODO(claude-art): restyle Hanging Gardens cliff terraces, flowering trees, greenhouse dome &amp; walkways. */
    private static void buildHangingGardens(ServerLevel level, BoundingBox box, BlockPos origin, RedWorldPalette pal) {
        int ox = origin.getX(), wy = origin.getY(), oz = origin.getZ();
        int gcx = ox + 240, gcz = oz - 145;

        // 4 ascending overgrown cliff terraces (y +12, +24, +36, +48)
        for (int z = Math.max(box.minZ(), gcz - 95); z <= Math.min(box.maxZ(), gcz + 95); z++) {
            for (int x = Math.max(box.minX(), gcx - 95); x <= Math.min(box.maxX(), gcx + 95); x++) {
                double d = Math.hypot(x - gcx, z - gcz);
                if (d > 86) continue;
                int tier = d < 26 ? 4 : (d < 46 ? 3 : (d < 66 ? 2 : 1));
                int topY = wy + tier * 12;
                for (int y = wy - 4; y <= topY; y++) {
                    BlockState st;
                    if (y == topY) {
                        int h = Math.floorMod(x * 17 ^ z * 31, 9);
                        st = h == 0 ? pal.weatheredMarble(x, y, z) : (h <= 4 ? pal.moss() : Blocks.GRASS_BLOCK.defaultBlockState());
                    } else if (y >= topY - 2 && d > tier * 20 - 6) {
                        st = pal.weatheredMarble(x, y, z);
                    } else {
                        st = ((x + y + z) & 3) == 0 ? pal.cliffRockAlt() : pal.cliffRock();
                    }
                    set(level, box, x, y, z, st);
                }
                // Lush flowers, shrubs & a few edible garden plants (sweet berries, melons) for red-gate survival
                int h = Math.floorMod(x * 73 ^ z * 199, 37);
                if (h == 0) set(level, box, x, topY + 1, z, Blocks.FLOWERING_AZALEA.defaultBlockState());
                else if (h == 1) set(level, box, x, topY + 1, z, Blocks.PINK_PETALS.defaultBlockState());
                else if (h == 2) set(level, box, x, topY + 1, z, Blocks.AZALEA.defaultBlockState());
                else if (h == 4 && d > 12 && d < 74) {
                    // Sparse sweet berry bushes on grass/moss garden terraces
                    set(level, box, x, topY, z, Blocks.GRASS_BLOCK.defaultBlockState());
                    set(level, box, x, topY + 1, z, Blocks.SWEET_BERRY_BUSH.defaultBlockState()
                            .setValue(SweetBerryBushBlock.AGE, 2 + Math.floorMod(x + z, 2)));
                } else if (h == 5 && d > 18 && d < 62 && Math.floorMod(x * 13 + z * 7, 5) == 0) {
                    // Occasional wild garden melon
                    set(level, box, x, topY + 1, z, Blocks.MELON.defaultBlockState());
                } else if (h == 3 && d > 44) {
                    // Flowering garden tree
                    for (int dy = 1; dy <= 5; dy++) set(level, box, x, topY + dy, z, pal.bark());
                    BlockState fl = ((x + z) & 1) == 0 ? pal.floweringFoliage() : pal.cherryFoliage();
                    if (fl.hasProperty(LeavesBlock.PERSISTENT)) fl = fl.setValue(LeavesBlock.PERSISTENT, true);
                    for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            if (Math.abs(dx) + Math.abs(dz) <= 3) set(level, box, x + dx, topY + 5, z + dz, fl);
                        }
                    }
                }
            }
        }

        // Ruined verdigris-ribbed stained-glass Greenhouse Dome crowning the top terrace (y = wy + 48)!
        int domeR = 20;
        int domeBaseY = wy + 48;
        for (int z = Math.max(box.minZ(), gcz - domeR); z <= Math.min(box.maxZ(), gcz + domeR); z++) {
            for (int x = Math.max(box.minX(), gcx - domeR); x <= Math.min(box.maxX(), gcx + domeR); x++) {
                int dx = x - gcx, dz = z - gcz;
                double d = Math.hypot(dx, dz);
                if (d > domeR) continue;
                int domeH = (int) Math.round(Math.sqrt(Math.max(0, domeR * domeR - d * d)));
                if (d >= domeR - 1.5) {
                    for (int dy = 1; dy <= Math.max(3, domeH); dy++) {
                        boolean rib = Math.abs(dx) <= 1 || Math.abs(dz) <= 1 || Math.abs(Math.abs(dx) - Math.abs(dz)) <= 1;
                        set(level, box, x, domeBaseY + dy, z, rib ? pal.verdigris() : pal.domeGlass());
                    }
                } else if (domeH > 3 && ((dx + dz) & 7) != 0) {
                    // Shattered dome shell with sunlit gaps
                    boolean rib = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
                    set(level, box, x, domeBaseY + domeH, z, rib ? pal.verdigris() : pal.domeGlass());
                    // Sparse glow-berry cave vines hanging inside the greenhouse dome for survival foraging
                    if (domeH >= 7 && Math.floorMod(x * 19 + z * 23, 29) == 0) {
                        int vineLen = 2 + Math.floorMod(x + z, 3);
                        for (int vy = 1; vy <= vineLen; vy++) {
                            boolean tip = (vy == vineLen);
                            BlockState vine = (tip ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState()
                                    .setValue(CaveVines.BERRIES, tip);
                            set(level, box, x, domeBaseY + domeH - vy, z, vine);
                        }
                    }
                }
            }
        }
        // Climbing garden stairways up the south face of the terraces
        for (int step = 0; step < 48; step++) {
            int sz = gcz + 84 - step;
            int sy = wy + 2 + step;
            for (int dx = -3; dx <= 3; dx++) {
                set(level, box, gcx + dx, sy, sz, pal.marbleStairsBlock().defaultBlockState()
                        .setValue(StairBlock.FACING, Direction.NORTH)
                        .setValue(StairBlock.HALF, Half.BOTTOM));
                set(level, box, gcx + dx, sy - 1, sz, pal.marbleBrick());
            }
        }
    }

    // ------------------------------------------------------------------ District 5: The Temple Tree

    /** TODO(claude-art): restyle shattered temple marble, colossal hollow trunk, tearing roots &amp; sky branches. */
    private static void buildTempleTree(ServerLevel level, BoundingBox box, DrownedColonnadePlan plan, RedWorldPalette pal) {
        int tx = plan.templeTreeCenter.getX();
        int wy = plan.origin.getY();
        int tz = plan.templeTreeCenter.getZ();

        // 1. Shattered circular marble temple platform (r = 54) torn up by radiating colossal roots!
        for (int z = Math.max(box.minZ(), tz - 72); z <= Math.min(box.maxZ(), tz + 72); z++) {
            for (int x = Math.max(box.minX(), tx - 72); x <= Math.min(box.maxX(), tx + 72); x++) {
                int dx = x - tx, dz = z - tz;
                double d = Math.hypot(dx, dz);
                if (d <= 54) {
                    int floorY = wy + 2 + (d < 22 ? 1 : 0);
                    for (int y = wy - 4; y <= floorY; y++) {
                        set(level, box, x, y, z, pal.weatheredMarble(x, y, z));
                    }
                    if (d >= 46 && d <= 49 && Math.floorMod((int) Math.round(Math.atan2(dz, dx) * 10), 2) == 0) {
                        DrownedColonnadeDetail.placeColumn(level, box, pal, x, floorY + 1, z, 12, ((x + z) & 1) == 0, true);
                    }
                }
                // 8 massive radiating surface roots tearing through the marble out to r=70!
                if (d >= 10 && d <= 70) {
                    double ang = Math.atan2(dz, dx);
                    double rootWave = Math.abs(Math.sin(ang * 4.0 + d * 0.04));
                    if (rootWave < 0.14) {
                        int rootH = (int) Math.round(Math.max(1.0, (1.0 - d / 72.0) * 14.0) + Math.sin(d * 0.22) * 2.0);
                        for (int dy = 0; dy <= rootH; dy++) {
                            set(level, box, x, wy + 2 + dy, z, dy == rootH && ((x + z) & 2) == 0 ? pal.moss() : pal.bark());
                        }
                    }
                }
            }
        }

        // 2. Colossal HOLLOW TRUNK rising to wy + 96 (climbable spiral interior staircase up to wy + 78!)
        int trunkTop = wy + 98;
        if (tx + 18 >= box.minX() && tx - 18 <= box.maxX() && tz + 18 >= box.minZ() && tz - 18 <= box.maxZ()) {
            for (int y = wy + 2; y <= trunkTop; y++) {
                int relY = y - (wy + 2);
                double outerR = relY < 20 ? 15.0 - relY * 0.22 : (relY < 75 ? 10.6 : 10.6 + (relY - 75) * 0.25);
                double innerR = Math.max(5.0, outerR - 3.6);
                double spiralAngle = relY * 0.28; // Climbs 1 block per ~0.28 rad around inside wall!

                for (int dz = -16; dz <= 16; dz++) {
                    for (int dx = -16; dx <= 16; dx++) {
                        int x = tx + dx, z = tz + dz;
                        if (!box.isInside(x, y, z)) continue;
                        double d = Math.hypot(dx, dz);
                        // Open doorway archways at base (N/S/W) so players walk right inside the hollow trunk!
                        boolean entryArch = relY >= 1 && relY <= 8 && (Math.abs(dx) <= 3 || Math.abs(dz) <= 3);
                        if (d <= outerR && d >= innerR) {
                            if (!entryArch) {
                                set(level, box, x, y, z, ((dx + y + dz) & 5) == 0 ? pal.moss() : pal.bark());
                            }
                        } else if (d < innerR) {
                            // Spiral interior climbing walkway hugging the inner bark wall!
                            double ang = Math.atan2(dz, dx);
                            double diff = Math.abs(Math.atan2(Math.sin(ang - spiralAngle), Math.cos(ang - spiralAngle)));
                            if (d >= innerR - 2.4 && diff < 0.42 && relY <= 78) {
                                set(level, box, x, y, z, Blocks.MANGROVE_PLANKS.defaultBlockState());
                                if (relY % 6 == 0 && diff < 0.15) {
                                    set(level, box, x, y + 1, z, pal.lightBlock());
                                }
                            } else {
                                set(level, box, x, y, z, Blocks.AIR.defaultBlockState());
                            }
                        }
                    }
                }
            }
        }

        // 3. Towering leafy canopy (wy + 92 .. wy + 124)
        BlockState leaf = pal.foliage().hasProperty(LeavesBlock.PERSISTENT)
                ? pal.foliage().setValue(LeavesBlock.PERSISTENT, true) : pal.foliage();
        BlockState flowerLeaf = pal.floweringFoliage().hasProperty(LeavesBlock.PERSISTENT)
                ? pal.floweringFoliage().setValue(LeavesBlock.PERSISTENT, true) : pal.floweringFoliage();
        int canopyR = 52;
        for (int z = Math.max(box.minZ(), tz - canopyR); z <= Math.min(box.maxZ(), tz + canopyR); z++) {
            for (int x = Math.max(box.minX(), tx - canopyR); x <= Math.min(box.maxX(), tx + canopyR); x++) {
                double d = Math.hypot(x - tx, z - tz);
                if (d > canopyR) continue;
                int archY = wy + 96 + (int) Math.round(Math.cos((d / canopyR) * Math.PI * 0.5) * 26.0);
                for (int y = archY - 5; y <= archY; y++) {
                    if (((x * 7 + y * 13 + z * 19) & 3) == 0 && y < archY - 1) continue;
                    set(level, box, x, y, z, ((x + y + z) & 4) == 0 ? flowerLeaf : leaf);
                }
                // Hanging vine curtains draping from outer canopy rim (moved from ColossalTempleTreePiece)
                if (d >= canopyR - 5 && d <= canopyR - 2 && Math.floorMod(x * 17 + z * 31, 13) == 0) {
                    int vLen = 7 + Math.floorMod(x + z, 7);
                    for (int vy = 1; vy <= vLen; vy++) {
                        set(level, box, x, archY - 5 - vy, z, Blocks.VINE.defaultBlockState());
                    }
                }
            }
        }

        // 4. Walkable sweeping canopy branch directly from hollow trunk top (tx, wy+78, tz) -> Sky Fragment 0 (162, 78, 52)!
        BlockPos branchStart = new BlockPos(tx - 6, wy + 78, tz - 4);
        BlockPos branchEnd = plan.skyFragments.get(0).center().offset(12, 0, 8);
        buildWalkableBranch(level, box, pal, branchStart, branchEnd, 3);
    }

    private static void buildWalkableBranch(ServerLevel level, BoundingBox box, RedWorldPalette pal,
                                            BlockPos from, BlockPos to, int halfW) {
        int minX = Math.min(from.getX(), to.getX()) - halfW - 2;
        int maxX = Math.max(from.getX(), to.getX()) + halfW + 2;
        int minZ = Math.min(from.getZ(), to.getZ()) - halfW - 2;
        int maxZ = Math.max(from.getZ(), to.getZ()) + halfW + 2;
        if (maxX < box.minX() || minX > box.maxX() || maxZ < box.minZ() || minZ > box.maxZ()) return;

        int steps = Math.max(1, (int) Math.ceil(Math.hypot(to.getX() - from.getX(), to.getZ() - from.getZ())));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            int bx = (int) Math.round(from.getX() + (to.getX() - from.getX()) * t);
            int bz = (int) Math.round(from.getZ() + (to.getZ() - from.getZ()) * t);
            int by = (int) Math.round(from.getY() + (to.getY() - from.getY()) * t + Math.sin(t * Math.PI) * 5.0);
            for (int dz = -halfW; dz <= halfW; dz++) {
                for (int dx = -halfW; dx <= halfW; dx++) {
                    if (dx * dx + dz * dz <= halfW * halfW + 1) {
                        set(level, box, bx + dx, by, bz + dz, pal.bark());
                        set(level, box, bx + dx, by - 1, bz + dz, pal.bark());
                        set(level, box, bx + dx, by + 1, bz + dz, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ District 6: The Archive of Weights

    /** TODO(claude-art): restyle Archive of Weights arched shelves, reading court mosaic &amp; giant scale-pans. */
    private static void buildArchiveOfWeights(ServerLevel level, BoundingBox box, BlockPos origin, RedWorldPalette pal) {
        int ax = origin.getX() - 245, wy = origin.getY(), az = origin.getZ() - 215;

        // Grand raised stone library platform + mosaic reading court
        for (int z = Math.max(box.minZ(), az - 52); z <= Math.min(box.maxZ(), az + 52); z++) {
            for (int x = Math.max(box.minX(), ax - 52); x <= Math.min(box.maxX(), ax + 52); x++) {
                double d = Math.hypot(x - ax, z - az);
                if (d > 50) continue;
                int floorY = wy + 4;
                for (int y = wy - 4; y <= floorY; y++) {
                    set(level, box, x, y, z, pal.weatheredMarble(x, y, z));
                }
                if (d <= 22) {
                    set(level, box, x, floorY, z, DrownedColonnadeDetail.mosaicFloorAt(pal, x, z, ax, az));
                }
            }
        }

        // Main arched Archive wings with collapsed bookshelves & reading tables
        buildHallShell(level, box, pal, ax, wy + 4, az, 36, 36, 15, true);
        // Bookshelf aisles in east/west galleries
        for (int sz = az - 24; sz <= az + 24; sz += 8) {
            for (int sx : new int[]{ax - 24, ax - 16, ax + 16, ax + 24}) {
                for (int dy = 1; dy <= 5; dy++) {
                    if (dy == 5 && ((sx + sz) & 3) == 0) continue; // Collapsed shelf tops
                    set(level, box, sx, wy + 4 + dy, sz, Blocks.BOOKSHELF.defaultBlockState());
                    set(level, box, sx, wy + 4 + dy, sz + 1, Blocks.CHISELED_BOOKSHELF.defaultBlockState());
                }
            }
        }

        // Giant suspended Aurelline balance scale-pans in the central Reading Court!
        DrownedColonnadeDetail.placeBalanceScale(level, box, pal, ax, wy + 5, az);
        DrownedColonnadeDetail.placeStatue(level, box, pal, ax - 12, wy + 5, az - 14, Direction.SOUTH, true, false);
        DrownedColonnadeDetail.placeStatue(level, box, pal, ax + 12, wy + 5, az - 14, Direction.SOUTH, true, false);
    }

    // ------------------------------------------------------------------ District 7: The High Court (84+ blocks tall!)

    /** TODO(claude-art): restyle High Court cliff massif, processional stair, waterfalls, banners &amp; throne hall. */
    private static void buildHighCourt(ServerLevel level, BoundingBox box, DrownedColonnadePlan plan, RedWorldPalette pal) {
        int ox = plan.origin.getX(), wy = plan.origin.getY(), oz = plan.origin.getZ();
        int cliffCenterZ = oz - 325;

        // 1. Towering terraced cliff massif climbing from wy up to wy + 82!
        for (int z = Math.max(box.minZ(), oz - 420); z <= Math.min(box.maxZ(), oz - 200); z++) {
            for (int x = Math.max(box.minX(), ox - 125); x <= Math.min(box.maxX(), ox + 125); x++) {
                int dx = x - ox;
                int dz = z - cliffCenterZ;
                double ellip = Math.hypot(dx / 118.0, dz / 118.0);
                if (ellip > 1.0) continue;

                // Stepped monumental terraces climbing northward toward the High Hall summit
                int northClimb = Math.max(0, (oz - 208) - z); // 0 at foot (-208), 110+ at summit (-318)
                int targetH = Math.min(81, (northClimb * 81) / 112);
                // Taper flanks organically into craggy calcite cliffs
                double flankFade = Math.max(0.0, 1.0 - Math.max(0.0, (Math.abs(dx) - 42.0) / 76.0));
                int topY = wy + (int) Math.round(targetH * flankFade);
                if (Math.abs(dx) <= 32 && z <= oz - 314 && z >= oz - 364) {
                    topY = wy + 81; // Flat summit plateau for The Last Magistrate's High Hall!
                }

                for (int y = wy - 4; y <= topY; y++) {
                    BlockState st;
                    if (y == topY) {
                        st = Math.abs(dx) <= 36 ? pal.weatheredMarble(x, y, z) : (y % 7 == 0 ? pal.moss() : pal.cliffRock());
                    } else if (y >= topY - 2 && Math.abs(dx) <= 40) {
                        st = pal.marbleBrick();
                    } else {
                        st = ((x + y + z) & 4) == 0 ? pal.cliffRockAlt() : pal.cliffRock();
                    }
                    set(level, box, x, y, z, st);
                }
            }
        }

        // 2. Monumental Processional Staircase climbing straight from z = -208 (wy+2) -> z = -316 (wy+82)!
        for (int step = 0; step <= 108; step++) {
            int sz = (oz - 208) - step;
            if (sz < box.minZ() || sz > box.maxZ()) continue;
            int sy = wy + 2 + (step * 80) / 108;
            for (int dx = -8; dx <= 8; dx++) {
                int x = ox + dx;
                boolean rail = Math.abs(dx) == 8;
                set(level, box, x, sy, sz, rail ? pal.marbleTrim() : pal.marbleStairsBlock().defaultBlockState()
                        .setValue(StairBlock.FACING, Direction.NORTH)
                        .setValue(StairBlock.HALF, Half.BOTTOM));
                set(level, box, x, sy - 1, sz, pal.marbleBrick());
                for (int clear = 1; clear <= 7; clear++) {
                    set(level, box, x, sy + clear, sz, Blocks.AIR.defaultBlockState());
                }
                if (rail && step % 12 == 0) {
                    DrownedColonnadeDetail.placeColumn(level, box, pal, x, sy + 1, sz, 7, false, true);
                    set(level, box, x, sy + 4, sz + 1, pal.bannerTattered());
                }
            }
            // Flanking cliff waterfalls pouring down both sides of the grand stairs!
            if (step == 35 || step == 72) {
                for (int sx : new int[]{-16, 16}) {
                    for (int y = wy; y <= sy + 2; y++) {
                        set(level, box, ox + sx, y, sz, Blocks.WATER.defaultBlockState());
                        set(level, box, ox + sx + (sx < 0 ? -1 : 1), y, sz, Blocks.WATER.defaultBlockState());
                    }
                }
            }
        }

        // 3. The Last Magistrate's High Hall Arena & Throne (bossHallPos = (ox, wy+82, oz-338))
        int hx = plan.bossHallPos.getX();
        int hy = plan.bossHallPos.getY();
        int hz = plan.bossHallPos.getZ();
        for (int z = Math.max(box.minZ(), hz - 22); z <= Math.min(box.maxZ(), hz + 22); z++) {
            for (int x = Math.max(box.minX(), hx - 22); x <= Math.min(box.maxX(), hx + 22); x++) {
                int dx = x - hx, dz = z - hz;
                double d = Math.hypot(dx, dz);
                if (d > 21) continue;
                set(level, box, x, hy - 1, z, d <= 14 ? DrownedColonnadeDetail.mosaicFloorAt(pal, x, z, hx, hz) : pal.weatheredMarble(x, hy - 1, z));
                for (int dy = 0; dy <= 16; dy++) {
                    set(level, box, x, hy + dy, z, Blocks.AIR.defaultBlockState());
                }
                if (d >= 18.5 && dz < 14) {
                    boolean pillar = (Math.floorMod((int) Math.round(Math.atan2(dz, dx) * 8), 2) == 0);
                    int wallH = pillar ? 14 : 6;
                    for (int dy = 0; dy <= wallH; dy++) {
                        set(level, box, x, hy + dy, z, pillar ? pal.marblePillar() : pal.weatheredMarble(x, hy + dy, z));
                    }
                    if (pillar) set(level, box, x, hy + 15, z, pal.verdigris());
                }
            }
        }
        // Magistrate's Throne dais + waterfall curtain behind throne!
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -11; dz <= -7; dz++) {
                set(level, box, hx + dx, hy, hz + dz, pal.marbleTrim());
            }
        }
        for (int dy = 1; dy <= 7; dy++) {
            set(level, box, hx - 2, hy + dy, hz - 10, pal.verdigris());
            set(level, box, hx + 2, hy + dy, hz - 10, pal.verdigris());
            set(level, box, hx, hy + dy, hz - 11, pal.goldInlay());
        }
        // Carved open cliff-facade arches along the south-facing terrace risers (moved from TerracedCliffCityPiece)
        int[] terraceZ = {oz - 236, oz - 270};
        int[] terraceY = {wy + 14, wy + 38};
        for (int ti = 0; ti < terraceZ.length; ti++) {
            int tz = terraceZ[ti];
            int ty = terraceY[ti];
            if (tz < box.minZ() || tz > box.maxZ()) continue;
            for (int dx = -36; dx <= 36; dx++) {
                if (Math.abs(dx) <= 10) continue; // Keep processional stair flanks solid
                int m = Math.floorMod(Math.abs(dx), 8);
                if (m >= 2 && m <= 5) {
                    for (int dy = 1; dy <= 6; dy++) {
                        if (dy == 6 && (m == 2 || m == 5)) continue;
                        set(level, box, ox + dx, ty + dy, tz, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        // Framed marble waterfall arch + catch basin behind throne (moved from TerracedCliffCityPiece;
        // pairs with LastMagistrateEntity's 30% HP waterfall push!)
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = 0; dy <= 13; dy++) {
                boolean archFrame = Math.abs(dx) >= 5 || dy >= 12;
                if (archFrame) {
                    set(level, box, hx + dx, hy + dy, hz - 15, pal.marbleBrick());
                } else if (dy == 11 || (Math.abs(dx) <= 4 && dy >= 1)) {
                    set(level, box, hx + dx, hy + dy, hz - 15, Blocks.WATER.defaultBlockState());
                }
            }
        }
        // Catch basin behind throne so waterfall doesn't flood the hall prematurely
        for (int dx = -5; dx <= 5; dx++) {
            set(level, box, hx + dx, hy - 1, hz - 14, pal.lagoonBed());
            set(level, box, hx + dx, hy - 1, hz - 15, Blocks.WATER.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------ District 8: The Sky Wards

    /** TODO(claude-art): restyle floating Sky Ward city shards, broken sky-bridges &amp; hanging roots. */
    private static void buildSkyWards(ServerLevel level, BoundingBox box, DrownedColonnadePlan plan, RedWorldPalette pal) {
        int wy = plan.origin.getY();
        for (DrownedColonnadePlan.SkyFragment sf : plan.skyFragments) {
            BlockPos c = sf.center();
            int rad = sf.radius();
            if (c.getX() + rad + 2 < box.minX() || c.getX() - rad - 2 > box.maxX()
                    || c.getZ() + rad + 2 < box.minZ() || c.getZ() - rad - 2 > box.maxZ()) continue;

            for (int z = Math.max(box.minZ(), c.getZ() - rad); z <= Math.min(box.maxZ(), c.getZ() + rad); z++) {
                for (int x = Math.max(box.minX(), c.getX() - rad); x <= Math.min(box.maxX(), c.getX() + rad); x++) {
                    int dx = x - c.getX(), dz = z - c.getZ();
                    double d = Math.hypot(dx, dz);
                    if (d > rad) continue;
                    // Upside-down jagged marble/calcite floating cone
                    int depth = (int) Math.round((1.0 - d / rad) * (rad * 0.85) + Math.sin(dx * 0.5) * 1.5);
                    for (int dy = 0; dy >= -depth; dy--) {
                        BlockState st = dy == 0
                                ? (d <= rad - 4 ? DrownedColonnadeDetail.mosaicFloorAt(pal, x, z, c.getX(), c.getZ()) : pal.weatheredMarble(x, c.getY(), z))
                                : (dy >= -2 ? pal.marbleBrick() : pal.cliffRock());
                        set(level, box, x, c.getY() + dy, z, st);
                    }
                    // Perimeter columns & verdigris balustrades
                    if (d >= rad - 2.2 && ((x + z) & 3) == 0) {
                        DrownedColonnadeDetail.placeColumn(level, box, pal, x, c.getY() + 1, z, 7, ((x ^ z) & 1) == 0, true);
                    }
                    // Trailing underside vines (moved from FloatingFragmentsPiece)
                    if (d >= rad - 2.5 && d <= rad - 0.8 && Math.floorMod(x * 13 + z * 19, 11) == 0) {
                        int vLen = 5 + Math.floorMod(x + z, 5);
                        for (int vy = 1; vy <= vLen; vy++) {
                            set(level, box, x, c.getY() - depth - vy, z, Blocks.VINE.defaultBlockState());
                        }
                    }
                }
            }
            // Ruined broken-apex marble arch atop the fragment (moved from FloatingFragmentsPiece)
            int span = Math.max(4, rad / 2);
            for (int dy = 1; dy <= 6; dy++) {
                set(level, box, c.getX() - span, c.getY() + dy, c.getZ(), pal.marblePillar());
                set(level, box, c.getX() + span, c.getY() + dy, c.getZ(), pal.marblePillar());
            }
            for (int dx = -span; dx <= span; dx++) {
                if (Math.abs(dx) <= 1) continue; // Broken apex gap
                set(level, box, c.getX() + dx, c.getY() + 7, c.getZ(), pal.marbleTrim());
            }
            set(level, box, c.getX() - span, c.getY() + 8, c.getZ(), pal.verdigris());
            set(level, box, c.getX() + span, c.getY() + 8, c.getZ(), pal.verdigris());

            DrownedColonnadeDetail.placeFountain(level, box, pal, c.getX(), c.getY() + 1, c.getZ(), 4);

            // Slender waterfall spilling off sky fragment rim down toward the lagoon (moved from FloatingFragmentsPiece)
            if (sf.index() == 0 || sf.index() == 3) {
                int wx = c.getX();
                int wz = c.getZ() + rad;
                set(level, box, wx, c.getY(), wz - 1, Blocks.WATER.defaultBlockState());
                for (int y = c.getY() - 1; y > wy; y--) {
                    set(level, box, wx, y, wz, Blocks.WATER.defaultBlockState());
                }
            }
        }

        // Broken stone sky-bridges linking reachable Sky Fragments 0 -> 1 -> 2 -> 3
        for (int i = 0; i < 3; i++) {
            BlockPos a = plan.skyFragments.get(i).center();
            BlockPos b = plan.skyFragments.get(i + 1).center();
            buildSkyBridge(level, box, pal, a, b);
        }
    }

    private static void buildSkyBridge(ServerLevel level, BoundingBox box, RedWorldPalette pal, BlockPos from, BlockPos to) {
        int minX = Math.min(from.getX(), to.getX()) - 4;
        int maxX = Math.max(from.getX(), to.getX()) + 4;
        int minZ = Math.min(from.getZ(), to.getZ()) - 4;
        int maxZ = Math.max(from.getZ(), to.getZ()) + 4;
        if (maxX < box.minX() || minX > box.maxX() || maxZ < box.minZ() || minZ > box.maxZ()) return;

        int steps = Math.max(1, (int) Math.ceil(Math.hypot(to.getX() - from.getX(), to.getZ() - from.getZ())));
        for (int i = 14; i <= steps - 14; i++) {
            // Small jumpable gap in the middle for dramatic sky traversal
            if (i >= steps / 2 - 1 && i <= steps / 2 + 1) continue;
            double t = i / (double) steps;
            int x = (int) Math.round(from.getX() + (to.getX() - from.getX()) * t);
            int y = (int) Math.round(from.getY() + (to.getY() - from.getY()) * t);
            int z = (int) Math.round(from.getZ() + (to.getZ() - from.getZ()) * t);
            for (int dz = -2; dz <= 2; dz++) {
                for (int dx = -2; dx <= 2; dx++) {
                    if (Math.abs(dx) + Math.abs(dz) <= 2) {
                        set(level, box, x + dx, y, z + dz, pal.weatheredMarble(x + dx, y, z + dz));
                        if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                            set(level, box, x + dx, y + 1, z + dz, pal.verdigrisSlabBlock().defaultBlockState()
                                    .setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ Shared Hall & Interactive Landmarks

    private static void buildHallShell(ServerLevel level, BoundingBox box, RedWorldPalette pal,
                                       int cx, int baseY, int cz, int halfW, int halfD, int height, boolean ruined) {
        if (cx + halfW + 2 < box.minX() || cx - halfW - 2 > box.maxX()
                || cz + halfD + 2 < box.minZ() || cz - halfD - 2 > box.maxZ()) return;
        for (int z = Math.max(box.minZ(), cz - halfD); z <= Math.min(box.maxZ(), cz + halfD); z++) {
            for (int x = Math.max(box.minX(), cx - halfW); x <= Math.min(box.maxX(), cx + halfW); x++) {
                int dx = x - cx, dz = z - cz;
                boolean wallX = Math.abs(dx) == halfW;
                boolean wallZ = Math.abs(dz) == halfD;
                if (!wallX && !wallZ) continue;
                // Wide arched doorways on all 4 cardinal centers
                boolean doorway = (wallZ && Math.abs(dx) <= 3) || (wallX && Math.abs(dz) <= 3);
                int localH = ruined ? height - Math.floorMod(x * 11 + z * 7, 5) : height;
                for (int dy = 1; dy <= localH; dy++) {
                    if (doorway && dy <= 5) continue;
                    boolean col = (Math.abs(dx) % 6 == 0) || (Math.abs(dz) % 6 == 0);
                    set(level, box, x, baseY + dy, z, col ? pal.marblePillar() : pal.weatheredMarble(x, baseY + dy, z));
                }
                if (localH >= height - 1) {
                    Direction out = wallZ ? (dz < 0 ? Direction.NORTH : Direction.SOUTH) : (dx < 0 ? Direction.WEST : Direction.EAST);
                    DrownedColonnadeDetail.placeCorniceEdge(level, box, pal, x, baseY + localH, z, out);
                }
            }
        }
    }

    private static void buildInteractiveLandmarks(ServerLevel level, BoundingBox box, DrownedColonnadePlan plan,
                                                  GateRank rank, RedWorldPalette pal, RandomSource rng) {
        // 8 Rubble-sealed Hidden Rooms (breakable gravel doorway + high-tier chest inside!)
        for (DrownedColonnadePlan.HiddenRoomSpot hr : plan.hiddenRooms) {
            BlockPos hp = hr.pos();
            if (hp.getX() + 6 >= box.minX() && hp.getX() - 6 <= box.maxX()
                    && hp.getZ() + 6 >= box.minZ() && hp.getZ() - 6 <= box.maxZ()) {
                DrownedColonnadeDetail.placeRubbleHiddenRoom(level, box, pal, hp.getX(), hp.getY(), hp.getZ(), hr.dirSignZ());
                if (box.isInside(hp.above())) {
                    RedGateLoot.placeCache(level, hp.above(), rank, true, rng);
                }
            }
        }

        // 24 Mural Tablets
        for (DrownedColonnadePlan.MuralSpot m : plan.murals) {
            if (!box.isInside(m.pos())) continue;
            set(level, box, m.pos().getX(), m.pos().getY() - 1, m.pos().getZ(), pal.marbleTrim());
            level.setBlock(m.pos(), ModBlocks.MURAL_TABLET.get().defaultBlockState()
                    .setValue(MuralTabletBlock.INDEX, Math.floorMod(m.index(), MuralTabletBlock.MURAL_COUNT)), Block.UPDATE_CLIENTS);
        }

        // 25 Loot Caches
        for (DrownedColonnadePlan.CacheSpot c : plan.caches) {
            if (!box.isInside(c.pos())) continue;
            set(level, box, c.pos().getX(), c.pos().getY() - 1, c.pos().getZ(), pal.marbleTrim());
            RedGateLoot.placeCache(level, c.pos(), rank, c.highTier(), rng);
        }
    }

    private static boolean intersectsCircle(BoundingBox box, BlockPos center, int r) {
        int nearestX = Math.max(box.minX(), Math.min(center.getX(), box.maxX()));
        int nearestZ = Math.max(box.minZ(), Math.min(center.getZ(), box.maxZ()));
        long dx = nearestX - center.getX();
        long dz = nearestZ - center.getZ();
        return dx * dx + dz * dz <= (long) r * r;
    }
}
