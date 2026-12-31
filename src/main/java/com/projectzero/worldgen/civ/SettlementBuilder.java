package com.projectzero.worldgen.civ;

import com.projectzero.ProjectZero;
import com.projectzero.association.building.AssociationBuilder;
import com.projectzero.association.building.AssociationTier;
import com.projectzero.association.npc.AssociationStaffEntity;
import com.projectzero.awakening.CrystalFormation;
import com.projectzero.npc.schedule.NpcPlaces;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import com.projectzero.waypoints.WaypointSavedData;
import com.projectzero.worldgen.civ.building.BuildingKit;
import com.projectzero.worldgen.civ.building.BuildingRecipes;
import com.projectzero.worldgen.civ.building.BuildingType;
import com.projectzero.worldgen.town.FrontierTownBuilder;
import com.projectzero.worldgen.town.TownJob;
import com.projectzero.worldgen.town.TownSavedData;
import com.projectzero.worldgen.town.TownService;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Live builder and worldgen finalizer for v2 terrain-integrated settlements (DESIGN-DOCUMENT.md §16a).
 *
 * <p>Places organic roads/farms/props and every building lot from a cached {@link SettlementPlan},
 * integrates the Hunter's Association building on the Market Square, registers every waypoint stone,
 * assigns every NPC (25–40 in Tier 1) their own bed in a real home + district workplace + distributed
 * leisure perch, and saves a full v2 {@link TownSavedData.TownRecord}.
 */
public final class SettlementBuilder {
    private SettlementBuilder() {}

    public record BuildTiming(TownSavedData.TownRecord record, SettlementPlan plan, long totalMs) {}

    /** Plans and builds a complete settlement live on {@code level} (used for spawn town &amp; {@code /pz town build}). */
    public static BuildTiming buildLive(ServerLevel level, BlockPos anchor, int tierNumber,
                                        String townName, boolean isSpawnTown, long seed) {
        return com.projectzero.worldgen.QuietBuild.run(() -> build(level, anchor, tierNumber, townName, isSpawnTown, seed));
    }

    private static BuildTiming build(ServerLevel level, BlockPos anchor, int tierNumber,
                                     String townName, boolean isSpawnTown, long seed) {
        long startNs = System.nanoTime();
        CivilizationTier tier = CivilizationTierRegistry.tier(com.projectzero.worldgen.continent.Continent.orFirst(level), tierNumber);
        SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(
                level.getChunkSource().getGenerator(), level, level.getChunkSource().randomState());
        SettlementPlan plan = SettlementPlanner.plan(sampler, anchor.getX(), anchor.getZ(), seed, tier);

        loadSite(level, plan);

        // 0. The land here already has its trees: clear natural trees and foliage from the town footprint
        //    (nothing of the town stands yet, so whole trees go wherever they stand, our own elder trees included)
        int cleared = SettlementVegetationGuard.clear(level, plan, null, p -> true,
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS, true).removed();
        cleared += SettlementVegetationGuard.clearRoots(level, plan, null, p -> true,
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        ProjectZero.LOGGER.debug("Cleared {} natural tree/foliage blocks from '{}'", cleared, townName);

        // 0b. An ancient gate that generated here before the town was planned would end up inside a house
        //     (owner playtest 2026-12-13): take its rift and carved stones away first.
        int gates = clearAncientGates(level, plan);
        if (gates > 0) ProjectZero.LOGGER.info("Removed {} ancient gate(s) from the site of '{}'", gates, townName);

        // 0c. Rock features that generated here before the town was planned (the spawn area's chunks exist before the
        //     server starts) stand up through streets and yards: tsingy needles, spires, boulders (owner playtest
        //     2026-12-18, Alderbrook). Anything natural above the generator's own terrain surface was put there by a
        //     feature, so it goes. Worldgen towns don't need this: those features now skip town areas (TownZones).
        int rock = clearFeatureRock(level, plan, sampler);
        if (rock > 0) ProjectZero.LOGGER.info("Cleared {} feature rock blocks from the site of '{}'", rock, townName);

        // 0d. A lava pool that was here first would lie open between the houses and set them alight (owner playtest
        //     2026-12-25). Worldgen towns don't need this: TownSafeLakeFeature keeps lava lakes out of town areas.
        int pools = LavaPools.fill(level, plan, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        if (pools > 0) ProjectZero.LOGGER.info("Filled {} lava pool(s) on the site of '{}'", pools, townName);

        // 1. Place roads, bridges, market square, terraced farms, orchards, pens, hedges, lamps & benches
        SettlementTerrainBuilder.placeTerrainOverlay(level, plan, null);

        // 2. Place every building lot and gather beds, waypoints & workplaces
        BiomeCivPalette pal = plan.palette();
        Map<SettlementPlan.BuildingLot, BuildingKit.LotMarkers> lotMarkers = new java.util.LinkedHashMap<>();
        for (SettlementPlan.BuildingLot lot : plan.lots) {
            BuildingKit.LotMarkers m = BuildingRecipes.build(level, lot, pal, null);
            lotMarkers.put(lot, m);
        }

        // 3. Grading, terraces and building over the land can still leave natural pieces behind: a crown whose trunk
        //    the grading cut, leaves that lost their tree (cut leaves never decay on their own), a capless mushroom
        //    stem. A second pass, now with the town standing, takes whatever is left floating (owner playtest
        //    2026-12-19: floating trees, cut mushrooms, leaves in the square).
        int after = SettlementVegetationGuard.clear(level, plan, null, p -> true,
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS, false).removed();
        if (after > 0) ProjectZero.LOGGER.debug("Cleared {} leftover vegetation blocks after building '{}'", after, townName);

        TownSavedData.TownRecord record = finalizeEntitiesAndRecord(
                level, plan, tier, townName, isSpawnTown, seed, lotMarkers);
        long totalMs = (System.nanoTime() - startNs) / 1_000_000L;
        ProjectZero.LOGGER.info("Built tier {} '{}' at {} in {} ms (plan={} ms, buildings={})",
                tier.tier(), townName, plan.squareCenter.toShortString(),
                totalMs, plan.planTimeMs, plan.lots.size());
        return new BuildTiming(record, plan, totalMs);
    }

    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> SITE_TICKET =
            net.minecraft.server.level.TicketType.create("pz_town_site",
                    java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong), 200);

    /**
     * Asks for every chunk of the site at once and waits for them. Reading blocks chunk by chunk made each one
     * generate alone while the other cores sat idle, most of the first town's building time (2026-12-23).
     */
    private static void loadSite(ServerLevel level, SettlementPlan plan) {
        long t0 = System.nanoTime();
        var full = plan.fullBounds();
        int x0 = full.minX() >> 4, x1 = full.maxX() >> 4, z0 = full.minZ() >> 4, z1 = full.maxZ() >> 4;
        for (int cz = z0; cz <= z1; cz++) {
            for (int cx = x0; cx <= x1; cx++) {
                var c = new net.minecraft.world.level.ChunkPos(cx, cz);
                level.getChunkSource().addRegionTicket(SITE_TICKET, c, 0, c);
            }
        }
        for (int cz = z0; cz <= z1; cz++) {
            for (int cx = x0; cx <= x1; cx++) level.getChunk(cx, cz);
        }
        ProjectZero.LOGGER.info("Town site of {} chunks ready in {} ms", (x1 - x0 + 1) * (z1 - z0 + 1),
                (System.nanoTime() - t0) / 1_000_000L);
    }

    /** How far above the ground feature rock is looked for (tsingy needles reach about 35 blocks). */
    private static final int FEATURE_ROCK_SCAN = 48;

    /**
     * Removes natural rock that stands above the generator's terrain surface inside the town's area (its tiles and
     * lot margins, as {@link SettlementVegetationGuard} protects them). The noise surface never includes features, so
     * a block above it can only come from one. Vines and dripstone points on that rock go with it.
     */
    private static int clearFeatureRock(ServerLevel level, SettlementPlan plan, SettlementPlanner.TerrainSampler sampler) {
        var full = plan.fullBounds();
        java.util.List<int[]> margins = SettlementVegetationGuard.lotMargins(plan);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        int top = level.getMaxBuildHeight() - 1;
        int removed = 0;
        for (int wz = full.minZ(); wz <= full.maxZ(); wz++) {
            for (int wx = full.minX(); wx <= full.maxX(); wx++) {
                if (!SettlementVegetationGuard.isProtected(plan, margins, wx, wz)) continue;
                int ground = plan.heightAt(wx, wz);
                int y1 = Math.min(top, ground + FEATURE_ROCK_SCAN);
                int natural = Integer.MIN_VALUE;
                for (int y = ground + 1; y <= y1; y++) {
                    m.set(wx, y, wz);
                    if (!isFeatureRock(level.getBlockState(m))) continue;
                    if (natural == Integer.MIN_VALUE) natural = sampler.surfaceY(wx, wz);
                    if (y <= natural) continue;
                    level.setBlock(m, air, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                    removed++;
                }
            }
        }
        return removed;
    }

    private static boolean isFeatureRock(net.minecraft.world.level.block.state.BlockState st) {
        return st.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
                || st.is(net.minecraft.tags.BlockTags.TERRACOTTA)
                || st.is(com.projectzero.registry.ModNature.LIMESTONE.get())
                || st.is(net.minecraft.world.level.block.Blocks.POINTED_DRIPSTONE)
                || st.is(net.minecraft.world.level.block.Blocks.CALCITE)
                || st.is(net.minecraft.world.level.block.Blocks.SANDSTONE)
                || st.is(net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE)
                || st.is(net.minecraft.world.level.block.Blocks.VINE);
    }

    /** Removes every gate rift (and an ancient gate's carved ring stones) standing on the town's footprint. */
    private static int clearAncientGates(ServerLevel level, SettlementPlan plan) {
        var full = plan.fullBounds();
        var portal = ModBlocks.GATE_PORTAL.get();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int found = 0;
        for (int wz = full.minZ(); wz <= full.maxZ(); wz++) {
            for (int wx = full.minX(); wx <= full.maxX(); wx++) {
                int g = plan.heightAt(wx, wz);
                for (int y = g - 3; y <= g + 16; y++) {
                    m.set(wx, y, wz);
                    if (seen.contains(m.asLong()) || !level.getBlockState(m).is(portal)) continue;
                    // Flood the rift, then clear its ring stones around it.
                    java.util.ArrayDeque<BlockPos> q = new java.util.ArrayDeque<>();
                    q.add(m.immutable());
                    seen.add(m.asLong());
                    int minX = wx, maxX = wx, minY = y, maxY = y, minZ = wz, maxZ = wz;
                    while (!q.isEmpty()) {
                        BlockPos p = q.poll();
                        level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                                net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                        minX = Math.min(minX, p.getX()); maxX = Math.max(maxX, p.getX());
                        minY = Math.min(minY, p.getY()); maxY = Math.max(maxY, p.getY());
                        minZ = Math.min(minZ, p.getZ()); maxZ = Math.max(maxZ, p.getZ());
                        for (Direction d : Direction.values()) {
                            BlockPos n = p.relative(d);
                            if (seen.add(n.asLong()) && level.getBlockState(n).is(portal)) q.add(n);
                        }
                    }
                    for (BlockPos p : BlockPos.betweenClosed(minX - 14, minY - 5, minZ - 14, maxX + 14, maxY + 4, maxZ + 14)) {
                        if (level.getBlockState(p).getBlock() instanceof com.projectzero.gates.AncientGateStoneBlock) {
                            level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                                    net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                        }
                    }
                    found++;
                }
            }
        }
        return found;
    }

    /** Finalizes a worldgen-built v2 settlement once its chunks are loaded on the server thread. */
    public static TownSavedData.TownRecord finalizeWorldgen(ServerLevel level, BlockPos anchor, int tierNumber,
                                                            String townName, long seed) {
        CivilizationTier tier = CivilizationTierRegistry.tier(com.projectzero.worldgen.continent.Continent.orFirst(level), tierNumber);
        SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(
                level.getChunkSource().getGenerator(), level, level.getChunkSource().randomState());
        SettlementPlan plan = SettlementPlanner.plan(sampler, anchor.getX(), anchor.getZ(), seed, tier);

        // Recompute marker coordinates without rewriting blocks by inspecting expected positions
        Map<SettlementPlan.BuildingLot, BuildingKit.LotMarkers> lotMarkers = collectMarkersFromPlan(plan);
        return finalizeEntitiesAndRecord(level, plan, tier, townName, false, seed, lotMarkers);
    }

    private static TownSavedData.TownRecord finalizeEntitiesAndRecord(
            ServerLevel level, SettlementPlan plan, CivilizationTier tier,
            String townName, boolean isSpawnTown, long seed,
            Map<SettlementPlan.BuildingLot, BuildingKit.LotMarkers> lotMarkers) {
        RandomSource rng = RandomSource.create(seed ^ 0x70A055L);
        BlockPos sq = plan.squareCenter;

        // 1. Central Awakening Stone formation (scales with tier!)
        CrystalFormation.Size crystalSize = tier.tier() >= 3 ? CrystalFormation.Size.COLOSSAL
                : (tier.tier() == 2 ? CrystalFormation.Size.LARGE : CrystalFormation.Size.SMALL);
        // On a pedestal, in a fountain, in a garden bed or among the stalls (SettlementPlan.crystalSetting).
        BlockPos crystalBase = plan.crystalBase();
        BlockPos stoneCheck = crystalBase.above();
        if (!level.getBlockState(stoneCheck).is(ModBlocks.AWAKENING_CRYSTAL.get())
                && !level.getBlockState(stoneCheck).is(ModBlocks.AWAKENING_CRYSTAL_DEEP.get())) {
            CrystalFormation.place(level, crystalBase, crystalSize, rng);
        }

        // 2. Build Hunter's Association on its planned square lot, facing the Market Square!
        SettlementPlan.BuildingLot assocLot = plan.firstLotOf(BuildingType.ASSOCIATION_OFFICE);
        BlockPos assocAnchor;
        Direction assocFacing;
        if (assocLot != null) {
            assocFacing = assocLot.facing();
            // Place anchor right at the front-center edge of the Association lot facing the square
            assocAnchor = assocLot.toWorld(assocLot.width() / 2, 0, -1);
        } else {
            assocFacing = Direction.SOUTH;
            assocAnchor = sq.offset(0, 0, -16);
        }
        AssociationTier assocTier = AssociationTier.forCivTier(tier.tier());
        AssociationBuilder.BuildResult assocResult =
                AssociationBuilder.build(level, assocAnchor, assocFacing, assocTier, assocLot != null ? assocLot.depth() : 17);

        // 3. Collect all beds, sheds, Ysolde spots, tavern spots, and register EVERY waypoint stone!
        WaypointSavedData wpData = WaypointSavedData.get(level);
        List<BlockPos> shedSpawns = new ArrayList<>();
        List<BlockPos> shedWaypoints = new ArrayList<>();
        List<BlockPos> residentialBeds = new ArrayList<>();
        List<BlockPos> innBeds = new ArrayList<>();
        List<TownSavedData.TransportHub> transportHubs = new ArrayList<>();
        Map<TownJob, List<BlockPos>> jobWorkplaces = new EnumMap<>(TownJob.class);
        for (TownJob j : TownJob.values()) jobWorkplaces.put(j, new ArrayList<>());

        BlockPos mentorPorch = sq.offset(-20, 1, 16);
        BlockPos mentorIndoor = sq.offset(-20, 1, 20);
        BlockPos mentorYard = sq.offset(-14, 1, 14);
        BlockPos tavernCommon = sq.offset(18, 1, 10);
        BlockPos tavernBar = sq.offset(16, 1, 8);

        int shedNum = 0;
        int houseNum = 0;
        for (SettlementPlan.BuildingLot lot : plan.lots) {
            BuildingKit.LotMarkers m = lotMarkers.get(lot);
            if (m == null) continue;

            if (lot.type() == BuildingType.SHABBY_SHED) {
                shedNum++;
                BlockPos spawnPos = lot.toWorld(lot.width() / 2, 1, lot.depth() / 2);
                shedSpawns.add(spawnPos.immutable());
                BlockPos wpPos = m.waypoints.isEmpty() ? lot.toWorld(1, 1, 1) : m.waypoints.get(0);
                shedWaypoints.add(wpPos.immutable());
                if (level.getBlockState(wpPos).is(ModBlocks.WAYPOINT_STONE.get()) && wpData.get(wpPos) == null) {
                    wpData.add(wpPos, townName + " Shed " + shedNum, FrontierTownBuilder.TOWN_WAYPOINT_OWNER);
                }
                continue;
            }

            if (lot.type() == BuildingType.YSOLDE_COTTAGE) {
                mentorPorch = m.porchSpot != null ? m.porchSpot : lot.toWorld(lot.width() / 2, 1, 0);
                mentorIndoor = lot.toWorld(lot.width() / 2, 1, lot.depth() / 2);
                mentorYard = lot.toWorld(lot.width() / 2, 1, -3);
            } else if (lot.type() == BuildingType.INN_TAVERN) {
                tavernCommon = m.commonRoomSpot != null ? m.commonRoomSpot : lot.toWorld(lot.width() / 3, 1, lot.depth() / 2);
                tavernBar = m.workSpot != null ? m.workSpot : lot.toWorld(2, 1, 5);
                innBeds.addAll(m.beds);
                jobWorkplaces.get(TownJob.TAVERNKEEP).add(tavernBar);
            } else {
                residentialBeds.addAll(m.beds);
                mapLotWorkplace(lot, m, jobWorkplaces);
                String hubKind = transportHubKind(lot.type());
                if (hubKind != null) {
                    transportHubs.add(new TownSavedData.TransportHub(hubKind, lot.toWorld(lot.width() / 2, 1, lot.depth() / 2)));
                }
            }

            // Register every residential/inn/keep waypoint stone without force-loading outer chunks
            for (BlockPos wp : m.waypoints) {
                houseNum++;
                boolean hasWpBlock = !level.isLoaded(wp)
                        || level.getBlockState(wp).is(ModBlocks.WAYPOINT_STONE.get());
                if (hasWpBlock && wpData.get(wp) == null) {
                    wpData.add(wp, townName + " " + friendlyLabel(lot.type()) + " " + houseNum,
                            FrontierTownBuilder.TOWN_WAYPOINT_OWNER);
                }
            }
        }

        // Also add outdoor workplaces (well, cart yard, farms)
        jobWorkplaces.get(TownJob.WELL_KEEPER).add(plan.wellPos.above().offset(2, 0, 0));
        jobWorkplaces.get(TownJob.CARTER).add(plan.cartYardCenter.above());
        for (SettlementPlan.FarmPatch fp : plan.farms) {
            if (fp.kind() == SettlementPlan.TILE_FARM) {
                int fy = plan.heightAt(fp.centerX(), fp.centerZ()) + 1;
                jobWorkplaces.get(TownJob.FARMER).add(new BlockPos(fp.centerX(), fy, fp.centerZ()));
            }
        }

        // Build unique bed pool so EVERY NPC gets their own individual bed!
        List<BlockPos> availableBeds = new ArrayList<>();
        // Reserve inn bed 0 for the Tavernkeep; remaining inn beds + all residential beds go in pool
        BlockPos tavernKeepBed = innBeds.isEmpty() ? tavernCommon.above(5) : innBeds.get(0);
        for (int i = 1; i < innBeds.size(); i++) availableBeds.add(innBeds.get(i));
        availableBeds.addAll(residentialBeds);
        if (availableBeds.isEmpty()) availableBeds.add(sq.above());

        int bedCursor = 0;
        TownSavedData data = TownSavedData.get(level);
        String id = data.makeUniqueId(townName);
        List<BlockPos> leisurePool = plan.leisureSpots.isEmpty() ? List.of(tavernCommon, sq.above()) : plan.leisureSpots;

        // 4. Wire Association Staff + Night Clerk (each gets their own bed — never stacked on one shared bed!)
        bedCursor = wireAssociationStaff(level, data, id, assocAnchor, assocResult,
                tavernCommon, leisurePool, availableBeds, bedCursor);

        // 5. Spawn Tavernkeep behind the Inn bar with their own upstairs bed
        BlockPos tavernSpawn = level.isLoaded(tavernBar) ? tavernBar : sq.above();
        spawnTownsfolk(level, data, id, TownJob.TAVERNKEEP, tavernSpawn, tavernKeepBed, tavernBar,
                tavernCommon, tavernCommon, 2, tier.tier(), false, rng);

        // 5b. Spawn Train Station staff: a Ticket Master at every ticket window (two at the old Tier 2 station)
        //     + a Station Guard at the gate (§16f). From Tier 3 the staff wear the modern uniform
        //     (TownsfolkEntity.MODERN_UNIFORM, picked by TownsfolkRenderer).
        SettlementPlan.BuildingLot trainLot = com.projectzero.transport.TrainNetwork.findTrainLot(plan);
        if (trainLot != null) {
            com.projectzero.transport.TrainStationLayout.LotGeom geom =
                    com.projectzero.transport.TrainStationLayout.LotGeom.fromLot(trainLot);
            int uniform = tier.modern() ? TownsfolkEntity.MODERN_UNIFORM : 0;
            int seller = 0;
            for (BlockPos tmWork : com.projectzero.transport.TrainStationLayout.ticketMasterPositions(geom)) {
                BlockPos tmBed = availableBeds.get(bedCursor++ % availableBeds.size());
                BlockPos tmSpawn = level.isLoaded(tmWork) ? tmWork : sq.above();
                spawnTownsfolk(level, data, id, TownJob.TICKET_MASTER, tmSpawn, tmBed, tmWork,
                        tavernCommon, tavernCommon, uniform + seller++, tier.tier(), false, rng);
            }
            BlockPos sgWork = com.projectzero.transport.TrainStationLayout.stationGuardPos(geom);
            BlockPos sgBed = availableBeds.get(bedCursor++ % availableBeds.size());
            BlockPos sgSpawn = level.isLoaded(sgWork) ? sgWork : sq.above();
            spawnTownsfolk(level, data, id, TownJob.STATION_GUARD, sgSpawn, sgBed, sgWork,
                    tavernCommon, tavernCommon, uniform + 1, tier.tier(), false, rng);
        }

        // 6. Spawn town population matching CivilizationTier JSON (25..40 total people in Tier 1!)
        // Already spawned: ~7 Association staff + 1 Night Clerk + 1 Tavernkeep + 1 Ysolde (Tier 1) = 10
        // Cap live townsfolk entity count on Tiers 2–4 so capitals stay smooth at runtime while feeling lively.
        int targetTotalPop = tier.targetPopulation(rng);
        int maxActiveCiv = switch (tier.tier()) {
            case 1 -> 40;
            case 2 -> 48;
            case 3 -> 64;
            default -> 80;
        };
        int civToSpawn = Math.min(maxActiveCiv, Math.max(15, targetTotalPop - 10));

        // Guarantee at least one NPC for each active town profession first!
        TownJob[] coreJobs = {
                TownJob.SMITH_HELPER, TownJob.BAKER, TownJob.CARPENTER, TownJob.TANNER,
                TownJob.STABLEHAND, TownJob.PRIEST, TownJob.GUARD, TownJob.GUARD,
                TownJob.WELL_KEEPER, TownJob.CARTER, TownJob.FARMER, TownJob.FARMER,
                TownJob.SHOPKEEP, TownJob.SHOPKEEP, TownJob.SHOPKEEP,
                // Bigger towns only: without the building the slot goes to any trade that has room.
                TownJob.ALCHEMIST, TownJob.HEALER, TownJob.CLERK, TownJob.SCHOLAR, TownJob.FISHMONGER,
                TownJob.ARTISAN,
                // A city keeps a real watch, by day and by night.
                tier.tier() >= 3 ? TownJob.GUARD : null, tier.tier() >= 3 ? TownJob.GUARD : null,
                tier.tier() >= 3 ? TownJob.GUARD : null, tier.tier() >= 3 ? TownJob.GUARD : null
        };
        int guards = 0;

        // Each workplace takes at most WORKERS_PER_PLACE people, so a town with one smithy doesn't send five smiths
        // (and everyone whose job had no building) to the same block (owner playtest 2026-12-13: role NPCs clumping).
        Map<BlockPos, Integer> workUse = new java.util.HashMap<>();
        for (int i = 0; i < civToSpawn; i++) {
            TownJob job = i < coreJobs.length ? coreJobs[i] : null;
            if (job == null || leastUsed(jobWorkplaces.get(job), workUse) == null) {
                TownJob fallback = job;
                job = pickJobWithRoom(jobWorkplaces, workUse, rng);
                if (job == null) job = fallback != null ? fallback : TownJob.FARMER;
            }
            BlockPos work = leastUsed(jobWorkplaces.get(job), workUse);
            if (work == null) {
                List<BlockPos> works = jobWorkplaces.get(job);
                work = (works != null && !works.isEmpty())
                        ? works.get(i % works.size())
                        : sq.offset(rng.nextInt(16) - 8, 1, rng.nextInt(16) - 8);
            }
            workUse.merge(work, 1, Integer::sum);
            BlockPos bed = availableBeds.get(bedCursor % availableBeds.size());
            bedCursor++;
            BlockPos leisure = leisurePool.get(i % leisurePool.size());
            BlockPos meal = (i % 2 == 0) ? tavernCommon : bed;
            BlockPos spawnAt = level.isLoaded(work)
                    ? work
                    : sq.offset(rng.nextInt(12) - 6, 1, rng.nextInt(12) - 6);
            // every second guard walks the night; city guards wear the modern police uniform
            boolean night = job == TownJob.GUARD && guards++ % 2 == 1;
            int look = i % 3 + (job == TownJob.GUARD && tier.tier() >= 3 ? TownsfolkEntity.MODERN_UNIFORM : 0);
            spawnTownsfolk(level, data, id, job, spawnAt, bed, work, meal, leisure, look, tier.tier(), night, rng);
        }

        // 7. Save rich v2 TownRecord (keeping full backward compatibility with v1 fields!)
        TownSavedData.TownRecord record = new TownSavedData.TownRecord(
                id,
                townName,
                sq.immutable(),
                plan.plannedRadius,
                shedSpawns,
                mentorPorch.immutable(),
                assocAnchor.immutable(),
                isSpawnTown,
                tier.tier(),
                true,
                mentorIndoor.immutable(),
                mentorYard.immutable(),
                tavernCommon.immutable(),
                shedWaypoints,
                transportHubs
        );
        data.registerTown(record);
        com.projectzero.transport.TrainNetwork.registerStationFromPlan(level, record, plan);
        com.projectzero.transport.FlightService.registerAirport(level, record, plan);
        com.projectzero.transport.AirshipService.registerDock(level, record, plan);
        com.projectzero.transport.CableCarService.registerStation(level, record, plan);
        com.projectzero.worldgen.path.Footpaths.registerHamlet(level, record, plan);
        TownService.onTownFinalized(level, record);
        return record;
    }

    private static int wireAssociationStaff(ServerLevel level, TownSavedData data, String townId,
                                            BlockPos assocAnchor, AssociationBuilder.BuildResult built,
                                            BlockPos tavernCommon, List<BlockPos> leisurePool,
                                            List<BlockPos> bedPool, int bedCursor) {
        AABB box = new AABB(assocAnchor).inflate(36.0);
        int idx = 0;
        for (AssociationStaffEntity staff : level.getEntitiesOfClass(AssociationStaffEntity.class, box)) {
            BlockPos desk = staff.homePos() != null ? staff.homePos() : staff.blockPosition();
            BlockPos bed = bedPool.get(bedCursor % bedPool.size());
            bedCursor++;
            BlockPos leisure = idx % 2 == 0 ? tavernCommon : leisurePool.get(idx % leisurePool.size());
            NpcPlaces places = new NpcPlaces(townId, bed, desk, tavernCommon, leisure, null, staff.getYRot());
            staff.assignSchedulePlaces(places);
            data.saveNpcPlaces(staff.getUUID(), places);
            idx++;
        }
        // Night Clerk with their own bed
        for (AssociationBuilder.StaffPost post : built.staffPosts()) {
            if (!"receptionist".equals(post.roleKey())) continue;
            var clerk = ModEntities.ASSOCIATION_RECEPTIONIST.get().create(level);
            if (clerk == null) break;
            float yaw = post.facing().toYRot();
            BlockPos bed = bedPool.get(bedCursor % bedPool.size());
            bedCursor++;
            clerk.setNightClerk(true);
            clerk.setHomePost(post.pos(), yaw);
            clerk.setVariant(1);
            NpcPlaces nightPlaces = new NpcPlaces(townId, bed, post.pos(), tavernCommon, tavernCommon, null, yaw);
            clerk.assignSchedulePlaces(nightPlaces);
            clerk.moveTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5, yaw, 0.0F);
            clerk.finalizeSpawn(level, level.getCurrentDifficultyAt(post.pos()), MobSpawnType.STRUCTURE, null);
            data.saveNpcPlaces(clerk.getUUID(), nightPlaces);
            level.addFreshEntity(clerk);
            break;
        }
        return bedCursor;
    }

    private static void spawnTownsfolk(ServerLevel level, TownSavedData data, String townId, TownJob job,
                                       BlockPos spawnAt, BlockPos bed, BlockPos work, BlockPos meal, BlockPos leisure,
                                       int variant, int townTier, boolean nightWatch, RandomSource rng) {
        TownsfolkEntity npc = ModEntities.TOWNSFOLK.get().create(level);
        if (npc == null) return;
        // Markers can sit in a wall, counter or under a roof slope: spawn on the nearest free floor instead.
        if (level.isLoaded(spawnAt)) {
            BlockPos free = com.projectzero.npc.schedule.NpcFooting.nearestStandable(level, spawnAt, 6);
            if (free != null) spawnAt = free;
        }
        float yaw = (float) (rng.nextDouble() * 360.0);
        npc.moveTo(spawnAt.getX() + 0.5, spawnAt.getY(), spawnAt.getZ() + 0.5, yaw, 0.0F);
        npc.setVariant(variant);
        npc.setTown(townTier, nightWatch);
        NpcPlaces places = new NpcPlaces(townId, bed, work, meal, leisure, null, yaw);
        npc.assignJobAndPlaces(job, places);
        data.saveNpcPlaces(npc.getUUID(), places);
        level.addFreshEntity(npc);
    }

    private static final int WORKERS_PER_PLACE = 2;

    /** The workplace in {@code works} with the fewest people so far, if any still has room. */
    private static @org.jetbrains.annotations.Nullable BlockPos leastUsed(@org.jetbrains.annotations.Nullable List<BlockPos> works,
                                                                       Map<BlockPos, Integer> use) {
        if (works == null) return null;
        BlockPos best = null;
        int bestUse = WORKERS_PER_PLACE;
        for (BlockPos w : works) {
            int u = use.getOrDefault(w, 0);
            if (u < bestUse) {
                best = w;
                bestUse = u;
            }
        }
        return best;
    }

    /** A random civilian job that still has a free place to work, or null when every workplace is full. */
    private static @org.jetbrains.annotations.Nullable TownJob pickJobWithRoom(Map<TownJob, List<BlockPos>> workplaces,
                                                                            Map<BlockPos, Integer> use, RandomSource rng) {
        List<TownJob> open = new ArrayList<>();
        for (TownJob j : TownJob.ALL_CIVILIAN_JOBS) {
            if (leastUsed(workplaces.get(j), use) != null) open.add(j);
        }
        return open.isEmpty() ? null : open.get(rng.nextInt(open.size()));
    }

    private static void mapLotWorkplace(SettlementPlan.BuildingLot lot, BuildingKit.LotMarkers m,
                                        Map<TownJob, List<BlockPos>> workplaces) {
        BlockPos spot = m.workSpot != null ? m.workSpot : lot.frontDoorOutside();
        switch (lot.type()) {
            case SMITHY -> workplaces.get(TownJob.SMITH_HELPER).add(spot);
            case BAKERY -> workplaces.get(TownJob.BAKER).add(spot);
            case CARPENTER -> workplaces.get(TownJob.CARPENTER).add(spot);
            case TANNERY -> workplaces.get(TownJob.TANNER).add(spot);
            case STABLES -> workplaces.get(TownJob.STABLEHAND).add(spot);
            case SHRINE, TEMPLE, CATHEDRAL -> workplaces.get(TownJob.PRIEST).add(spot);
            case WATCHTOWER, GATE_TOWER, KEEP, GUILD_HALL -> workplaces.get(TownJob.GUARD).add(spot);
            // the artisan shares the shop houses with the shopkeeps
            case SHOP_HOUSE, SHOP_ROW -> {
                workplaces.get(TownJob.SHOPKEEP).add(spot);
                workplaces.get(TownJob.ARTISAN).add(spot);
            }
            case MARKET_STALL, DEPARTMENT_STORE, AUCTION_HOUSE ->
                    workplaces.get(TownJob.SHOPKEEP).add(spot);
            case ALCHEMIST_SHOP -> workplaces.get(TownJob.ALCHEMIST).add(spot);
            case CLINIC -> workplaces.get(TownJob.HEALER).add(spot);
            case CIVIC_HALL, CITY_HALL, OFFICE_BLOCK -> workplaces.get(TownJob.CLERK).add(spot);
            case RESEARCH_INSTITUTE -> workplaces.get(TownJob.SCHOLAR).add(spot);
            case FISH_MARKET -> workplaces.get(TownJob.FISHMONGER).add(spot);
            case GRANARY, WAREHOUSE, QUAY, TRAIN_HALT, TRAIN_STATION, SUBWAY_ENTRANCE, AIRPORT, AIRSHIP_DOCK, FERRY_DOCK, CABLE_STATION ->
                    workplaces.get(TownJob.CARTER).add(spot);
            case FARMHOUSE_BARN, WATERMILL, THRESHWICK, RUSHWATER -> workplaces.get(TownJob.FARMER).add(spot);
            default -> {}
        }
    }

    private static String transportHubKind(BuildingType type) {
        return switch (type) {
            case TRAIN_HALT -> "train_halt";
            case TRAIN_STATION -> "train_station";
            case SUBWAY_ENTRANCE -> "subway";
            case AIRPORT -> "airport";
            case AIRSHIP_DOCK -> "airship";
            case FERRY_DOCK -> "ferry";
            case CABLE_STATION -> "cable_car";
            default -> null;
        };
    }

    /** Reconstructs marker positions deterministically for worldgen-built chunks without modifying blocks. */
    private static Map<SettlementPlan.BuildingLot, BuildingKit.LotMarkers> collectMarkersFromPlan(SettlementPlan plan) {
        Map<SettlementPlan.BuildingLot, BuildingKit.LotMarkers> out = new java.util.LinkedHashMap<>();
        for (SettlementPlan.BuildingLot lot : plan.lots) {
            BuildingKit.LotMarkers m = new BuildingKit.LotMarkers();
            int w = lot.width(), d = lot.depth();
            if (com.projectzero.worldgen.civ.building.OldTownHouses.is(lot.type())) {
                com.projectzero.worldgen.civ.building.OldTownHouses.mark(lot, plan.palette(), m);
                out.put(lot, m);
                continue;
            }
            switch (lot.type()) {
                case SHABBY_SHED -> m.waypoints.add(lot.toWorld(1, 1, 1));
                case YSOLDE_COTTAGE -> {
                    m.porchSpot = lot.toWorld(w / 2, 1, 0);
                    m.waypoints.add(lot.toWorld(w - 2, 1, 2));
                }
                case INN_TAVERN -> {
                    int hallW = w - 5;
                    m.workSpot = lot.toWorld(2, 1, 5);
                    m.commonRoomSpot = lot.toWorld(hallW / 2, 1, d / 2 + 1);
                    m.beds.add(lot.toWorld(2, 6, 3));
                    m.beds.add(lot.toWorld(hallW - 3, 6, 3));
                    m.beds.add(lot.toWorld(2, 6, d - 4));
                    m.beds.add(lot.toWorld(hallW - 3, 6, d - 4));
                    m.waypoints.add(lot.toWorld(hallW - 2, 1, 2));
                }
                case TOWNHOUSE -> {
                    m.beds.add(lot.toWorld(2, 6, d - 3));
                    m.beds.add(lot.toWorld(w - 3, 6, d - 3));
                    m.waypoints.add(lot.toWorld(w - 2, 1, 2));
                    m.workSpot = lot.frontDoorOutside();
                }
                case SHOP_HOUSE -> {
                    m.beds.add(lot.toWorld(2, 6, 3));
                    m.beds.add(lot.toWorld(w - 3, 6, d - 3));
                    m.waypoints.add(lot.toWorld(1, 1, d - 2));
                    m.workSpot = lot.toWorld(w / 2, 1, 3);
                }
                case TWO_STOREY_HOUSE -> {
                    m.beds.add(lot.toWorld(2, 6, d - 3));
                    m.beds.add(lot.toWorld(w - 3, 6, d - 3));
                    if (d >= 10) m.beds.add(lot.toWorld(w - 3, 6, 3));
                    m.waypoints.add(lot.toWorld(1, 1, 2));
                    m.workSpot = lot.frontDoorOutside();
                }
                case COTTAGE -> {
                    m.beds.add(lot.toWorld(1, 1, d - 3));
                    if (w >= 8) m.beds.add(lot.toWorld(w - 3, 1, d - 3));
                    m.waypoints.add(lot.toWorld(w - 2, 1, 2));
                    m.workSpot = lot.frontDoorOutside();
                }
                case FARMHOUSE_BARN -> {
                    int houseW = w - 6;
                    m.beds.add(lot.toWorld(1, 1, d - 3));
                    m.beds.add(lot.toWorld(houseW - 2, 1, d - 3));
                    m.waypoints.add(lot.toWorld(houseW - 2, 1, 2));
                    m.workSpot = lot.toWorld(houseW + 2, 1, -1);
                }
                case KEEP -> {
                    int x0 = 4, z0 = 4, x1 = w - 5, z1 = d - 5;
                    m.beds.add(lot.toWorld(x0 + 2, 7, z1 - 3));
                    m.beds.add(lot.toWorld(x1 - 2, 7, z1 - 3));
                    m.beds.add(lot.toWorld(x0 + 2, 7, z0 + 3));
                    m.beds.add(lot.toWorld(x1 - 2, 7, z0 + 3));
                    m.waypoints.add(lot.toWorld(x0 + 2, 1, z0 + 2));
                    m.workSpot = lot.toWorld(w / 2, 1, z0 + 4);
                }
                case GUILD_HALL -> {
                    m.workSpot = lot.frontDoorOutside();
                }
                case TEMPLE -> {
                    m.beds.add(lot.toWorld(3, 1, d - 3));
                    m.workSpot = lot.toWorld(w / 2, 1, d - 6);
                }
                case CIVIC_HALL -> {
                    m.waypoints.add(lot.toWorld(3, 1, 5));
                    m.workSpot = lot.toWorld(w / 2, 1, d - 6);
                }
                case TENEMENT -> {
                    for (int s = 1; s <= 3; s++) {
                        m.beds.add(lot.toWorld(2, s * 4 + 1, d - 3));
                        m.beds.add(lot.toWorld(w - 3, s * 4 + 1, d - 3));
                    }
                    m.waypoints.add(lot.toWorld(1, 1, d - 2));
                    m.workSpot = lot.toWorld(w / 2, 1, 3);
                }
                case FISH_MARKET -> {
                    m.workSpot = lot.toWorld(w / 2, 1, 2);
                }
                // Mid-century city blocks (ModernBuildings): every storey but the ground floor has two beds.
                case APARTMENT_BLOCK -> {
                    int floors = com.projectzero.worldgen.civ.building.ModernBuildings.bedStoreys(lot);
                    for (int s = 1; s <= floors; s++) {
                        m.beds.add(lot.toWorld(1, s * 4 + 1, 2));
                        m.beds.add(lot.toWorld(w - 2, s * 4 + 1, 2));
                    }
                    m.waypoints.add(lot.toWorld(w - 2, 1, d - 3));
                    m.commonRoomSpot = lot.toWorld(w / 2, 1, d / 2);
                }
                case SHOP_ROW -> {
                    int unit = w / 3;
                    for (int u = 0; u < 3; u++) m.beds.add(lot.toWorld(u * unit + 1, 5, 2));
                    m.workSpot = lot.toWorld(w / 2, 1, 3);
                }
                case CLINIC -> {
                    for (int s = 1; s <= 2; s++) for (int x = 2; x <= w - 3; x += 3) m.beds.add(lot.toWorld(x, s * 4 + 1, 2));
                    m.workSpot = lot.toWorld(w / 2, 1, 4);
                }
                case OFFICE_BLOCK -> m.workSpot = lot.toWorld(w / 2, 1, d / 2 + 1);
                case DEPARTMENT_STORE -> m.workSpot = lot.toWorld(w / 2, 1, d / 2);
                // Tier 2 market town (MarketTownBuildings), Tier 3 landmarks, Tier 4 capital.
                case ROW_HOUSE -> {
                    m.beds.add(lot.toWorld(1, 6, d - 3));
                    m.beds.add(lot.toWorld(1, 11, d - 3));
                    m.commonRoomSpot = lot.toWorld(w / 2, 1, d / 2);
                    m.workSpot = lot.frontDoorOutside();
                }
                case ALCHEMIST_SHOP -> {
                    m.beds.add(lot.toWorld(1, 6, d - 3));
                    m.workSpot = lot.toWorld(3, 1, 6);
                }
                case CLOCK_TOWER -> m.workSpot = lot.toWorld(w / 2, 1, d / 2);
                case CITY_HALL -> m.workSpot = lot.toWorld(w / 2, 2, d - 3);
                case AUCTION_HOUSE -> m.workSpot = lot.toWorld(w / 2, 2, d - 4);
                case ARENA -> m.workSpot = lot.toWorld(w / 2, 1, Math.max(1, d / 2 - Math.max(8, Math.min(w, d) / 2 - 10) - 1));
                case SKYSCRAPER -> {
                    m.workSpot = lot.toWorld(w / 2, 1, d / 2 + 1);
                    m.waypoints.add(lot.toWorld(w - 3, 1, d - 3));
                }
                case GRAND_HQ -> {
                    m.workSpot = lot.toWorld(w / 2, 1, d - 6);
                    m.waypoints.add(lot.toWorld(2, 1, d - 3));
                    m.waypoints.add(lot.toWorld(w - 3, 1, d - 3));
                }
                case CATHEDRAL -> m.workSpot = lot.toWorld(w / 2, 2, d - 6);
                case RESEARCH_INSTITUTE -> m.workSpot = lot.toWorld(w / 2, 1, d / 2 + 1);
                case KOI_GARDEN -> {
                    m.workSpot = lot.toWorld(w / 2, 2, d - 4);
                    m.commonRoomSpot = lot.toWorld(w / 2 - 1, 2, d - 5);
                    m.porchSpot = lot.toWorld(w / 2 + 1, 2, d - 5);
                }
                case LOTUS_PARK -> {
                    m.commonRoomSpot = lot.toWorld(w / 2 - 1, 2, 8);
                    m.porchSpot = lot.toWorld(w / 2 + 1, 2, 8);
                    m.workSpot = lot.toWorld(w / 2, 1, 8);
                }
                default -> {
                    if (lot.type().bedSlots() > 0) m.beds.add(lot.toWorld(1, 1, d - 3));
                    m.workSpot = lot.frontDoorOutside();
                }
            }
            out.put(lot, m);
        }
        return out;
    }

    private static String friendlyLabel(BuildingType type) {
        return switch (type) {
            case INN_TAVERN -> "Inn";
            case TOWNHOUSE -> "Townhouse";
            case SHOP_HOUSE -> "Shop";
            case TWO_STOREY_HOUSE -> "House";
            case FARMHOUSE_BARN -> "Farmhouse";
            case YSOLDE_COTTAGE -> "Ysolde's Cottage";
            case KEEP -> "Keep";
            case GUILD_HALL -> "Guild Hall";
            case TEMPLE -> "Temple";
            case GATE_TOWER -> "Gate";
            case WAREHOUSE -> "Warehouse";
            case QUAY -> "Quay";
            case CIVIC_HALL -> "Civic Hall";
            case TENEMENT -> "Tenement";
            case APARTMENT_BLOCK -> "Apartments";
            case OFFICE_BLOCK -> "Offices";
            case DEPARTMENT_STORE -> "Department Store";
            case SHOP_ROW -> "Shops";
            case CLINIC -> "Clinic";
            case FISH_MARKET -> "Fish Market";
            case TRAIN_HALT -> "Train Halt";
            case TRAIN_STATION -> "Train Station";
            case SUBWAY_ENTRANCE -> "Subway";
            case AIRPORT -> "Airport";
            case AIRSHIP_DOCK -> "Airship Dock";
            case FERRY_DOCK -> "Harbour";
            case CABLE_STATION -> "Cable Car";
            case CLOCK_TOWER -> "Clock Tower";
            case KOI_GARDEN -> "Koi Garden";
            case ROW_HOUSE -> "Row House";
            case ALCHEMIST_SHOP -> "Alchemist";
            case CITY_HALL -> "City Hall";
            case AUCTION_HOUSE -> "Auction House";
            case ARENA -> "Arena";
            case SKYSCRAPER -> "Tower";
            case GRAND_HQ -> "Association Grand HQ";
            case CATHEDRAL -> "Cathedral";
            case RESEARCH_INSTITUTE -> "Mana Research Institute";
            case LANTERNSTAIR -> "Lanternstair House";
            case BROADEAVE -> "Broadeave Lodge";
            case CROOKRIDGE -> "Crookridge House";
            case THREESKIRT -> "Threeskirt Hall";
            case MOSSWAIN -> "Mosswain Lodge";
            case THRESHWICK -> "Threshwick Mill";
            case RUSHWATER -> "Rushwater House";
            case UNDERWAY -> "Underway House";
            case RIMEHEARTH -> "Rimehearth Lodge";
            case TWINSPIRE -> "Twinspire Perch";
            case GILDENMOOR -> "Gildenmoor Manor";
            case WHITLOW -> "Whitlow House";
            default -> "Cottage";
        };
    }
}
